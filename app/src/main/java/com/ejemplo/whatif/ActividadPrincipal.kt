package com.ejemplo.whatif

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.WindowInsets
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.app.Activity
import com.ejemplo.whatif.model.DemoStoriesRepository
import com.ejemplo.whatif.model.Story
import com.ejemplo.whatif.model.UserBranch
import com.ejemplo.whatif.ui.GeminiAuroraView
import com.ejemplo.whatif.ui.GeminiCapsuleDrawable
import com.ejemplo.whatif.ui.GeminiSparkleView
import com.ejemplo.whatif.ui.GeminiSwipeHintView
import com.ejemplo.whatif.ui.StoryDeckLayout

class ActividadPrincipal : Activity() {

    private data class StoryPlayState(
        var selectedChoiceIndex: Int? = null,
        var customMove: String? = null,
        var customConsequence: String? = null,
        var customBadge: String? = null
    )

    private lateinit var deckLayout: StoryDeckLayout
    private lateinit var stories: List<Story>
    private val playStates = mutableMapOf<Int, StoryPlayState>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val smoothInterpolator = PathInterpolator(0.22f, 1f, 0.36f, 1f)

    private var isWelcome = true
    private var currentStoryIndex = 0
    private var currentBranchIndex = 0 // 0 = основная история, 1..N = ветки игроков
    private var forceReturnToMainOnNextVertical = false

    private var statusBarInsetPx = 0
    private var navBarInsetPx = 0
    private var imeInsetPx = 0
    private var activeThinkingRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContentView(R.layout.actividad_principal)

        stories = DemoStoriesRepository.createDemoStories()
        deckLayout = findViewById(R.id.deck_layout)

        applyInsetsListener()
        setupDeckListener()

        renderCurrentInto(deckLayout.getFrontContainer(), animateWelcome = true)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        activeThinkingRunnable = null
        super.onDestroy()
    }

    private fun setupEdgeToEdge() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    private fun applyInsetsListener() {
        val density = resources.displayMetrics.density
        statusBarInsetPx = (28f * density).toInt()
        navBarInsetPx = (16f * density).toInt()

        deckLayout.setOnApplyWindowInsetsListener { _, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                val ime = insets.getInsets(WindowInsets.Type.ime())
                statusBarInsetPx = bars.top
                navBarInsetPx = bars.bottom
                imeInsetPx = ime.bottom
            } else {
                @Suppress("DEPRECATION")
                statusBarInsetPx = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                val bottom = insets.systemWindowInsetBottom
                val imeThresholdPx = (80f * density).toInt()
                if (bottom > imeThresholdPx) {
                    imeInsetPx = bottom
                } else {
                    navBarInsetPx = bottom
                    imeInsetPx = 0
                }
            }
            deckLayout.setTopBadgeInset(statusBarInsetPx)
            applyInsetsToVisibleCard(deckLayout.getFrontContainer())
            insets
        }
    }

    private fun setupDeckListener() {
        deckLayout.listener = object : StoryDeckLayout.DeckListener {
            override fun canSwipeHorizontal(direction: Int): Boolean {
                return if (isWelcome) direction > 0 else true
            }

            override fun canSwipeVertical(dragDown: Boolean): Boolean {
                return !isWelcome
            }

            override fun prepareHorizontalPreview(container: FrameLayout, direction: Int) {
                if (!isWelcome && direction < 0 && currentStoryIndex == 0) {
                    bindWelcomeCard(container, animateWords = false)
                } else {
                    val targetStoryIdx = nextHorizontalStoryIndex(direction)
                    bindStoryCard(container, stories[targetStoryIdx], branchIndex = 0)
                }
            }

            override fun getHorizontalBadgeLabel(direction: Int): String {
                return when {
                    isWelcome -> getString(R.string.badge_start)
                    direction < 0 && currentStoryIndex == 0 -> getString(R.string.badge_back_welcome)
                    direction > 0 -> getString(R.string.badge_next_story)
                    else -> getString(R.string.badge_prev_story)
                }
            }

            override fun onHorizontalSwipeCommitted(direction: Int) {
                cancelPendingAiThinking()
                hideKeyboard()
                if (!isWelcome && direction < 0 && currentStoryIndex == 0) {
                    isWelcome = true
                    currentBranchIndex = 0
                    forceReturnToMainOnNextVertical = false
                } else {
                    val targetStoryIdx = nextHorizontalStoryIndex(direction)
                    isWelcome = false
                    currentStoryIndex = targetStoryIdx
                    currentBranchIndex = 0
                    forceReturnToMainOnNextVertical = false
                }
            }

            override fun onHorizontalSwipeBlocked(direction: Int) {
                if (isWelcome) {
                    deckLayout.getFrontContainer()
                        .findViewById<GeminiSwipeHintView?>(R.id.welcome_swipe_hint)
                        ?.pulseNudge()
                }
            }

            override fun prepareVerticalPreview(container: FrameLayout, dragDown: Boolean) {
                val targetBranchIdx = nextVerticalBranchIndex(dragDown)
                if (targetBranchIdx == 0) {
                    bindStoryCard(container, stories[currentStoryIndex], branchIndex = 0)
                } else {
                    bindBranchCard(container, stories[currentStoryIndex], targetBranchIdx)
                }
            }

            override fun getVerticalBadgeLabel(dragDown: Boolean): String {
                val targetBranchIdx = nextVerticalBranchIndex(dragDown)
                return when {
                    currentBranchIndex == 0 -> getString(R.string.badge_branches)
                    targetBranchIdx == 0 -> getString(R.string.badge_back_story)
                    dragDown -> getString(R.string.badge_prev_branch)
                    else -> getString(R.string.badge_next_branch)
                }
            }

            override fun onVerticalSwipeCommitted(dragDown: Boolean) {
                cancelPendingAiThinking()
                hideKeyboard()
                currentBranchIndex = nextVerticalBranchIndex(dragDown)
                forceReturnToMainOnNextVertical = false
            }
        }
    }

    private fun nextHorizontalStoryIndex(direction: Int): Int {
        if (isWelcome) return 0
        return if (direction > 0) {
            (currentStoryIndex + 1) % stories.size
        } else {
            (currentStoryIndex - 1).coerceAtLeast(0)
        }
    }

    private fun nextVerticalBranchIndex(dragDown: Boolean): Int {
        if (forceReturnToMainOnNextVertical) return 0
        val branchCount = stories[currentStoryIndex].branches.size.coerceAtLeast(1)
        return if (currentBranchIndex == 0) {
            1
        } else if (dragDown) {
            // Свайп вниз возвращает на шаг ближе к основной истории
            currentBranchIndex - 1
        } else {
            // Свайп вверх погружает глубже в следующую ветку
            if (currentBranchIndex >= branchCount) 1 else currentBranchIndex + 1
        }
    }

    private fun renderCurrentInto(container: FrameLayout, animateWelcome: Boolean) {
        if (isWelcome) {
            bindWelcomeCard(container, animateWelcome)
        } else if (currentBranchIndex == 0) {
            bindStoryCard(container, stories[currentStoryIndex], branchIndex = 0)
        } else {
            bindBranchCard(container, stories[currentStoryIndex], currentBranchIndex)
        }
    }

    private fun bindWelcomeCard(container: FrameLayout, animateWords: Boolean) {
        container.removeAllViews()
        val view = LayoutInflater.from(this).inflate(R.layout.card_welcome, container, false)
        container.addView(view)

        view.findViewById<GeminiAuroraView>(R.id.welcome_aurora).welcomeMode = true

        val word1 = view.findViewById<TextView>(R.id.word_1)
        val word2 = view.findViewById<TextView>(R.id.word_2)
        val word3 = view.findViewById<TextView>(R.id.word_3)
        val subtitle = view.findViewById<TextView>(R.id.welcome_subtitle)
        val genres = view.findViewById<View>(R.id.welcome_genres_row)
        val swipeHint = view.findViewById<GeminiSwipeHintView>(R.id.welcome_swipe_hint)

        swipeHint.titleText = getString(R.string.welcome_swipe_title)
        swipeHint.subText = getString(R.string.welcome_swipe_sub)
        swipeHint.setOnClickListener {
            deckLayout.animateAdvanceHorizontal(1)
        }

        // Лёгкий градиент на ключевом слове «если..?»
        word3.post {
            if (word3.width > 0) {
                word3.paint.shader = LinearGradient(
                    0f, 0f, word3.width.toFloat(), 0f,
                    intArrayOf(
                        0xFF8AB4F8.toInt(),
                        0xFFC58AF9.toInt(),
                        0xFFF28B82.toInt(),
                        0xFFFDD663.toInt()
                    ),
                    floatArrayOf(0f, 0.36f, 0.7f, 1f),
                    Shader.TileMode.CLAMP
                )
                word3.invalidate()
            }
        }

        val density = resources.displayMetrics.density
        val startOffsetY = 22f * density

        if (animateWords) {
            val targets = listOf(
                word1 to 200L,
                word2 to 540L,
                word3 to 880L,
                subtitle to 1200L,
                genres to 1400L
            )
            targets.forEach { (target, delay) ->
                target.alpha = 0f
                target.translationY = startOffsetY
                target.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(delay)
                    .setDuration(520L)
                    .setInterpolator(smoothInterpolator)
                    .start()
            }
        } else {
            listOf(word1, word2, word3, subtitle, genres).forEach {
                it.alpha = 1f
                it.translationY = 0f
            }
        }

        applyInsetsToVisibleCard(container)
    }

    private fun bindStoryCard(container: FrameLayout, story: Story, branchIndex: Int) {
        container.removeAllViews()
        val view = LayoutInflater.from(this).inflate(R.layout.card_story, container, false)
        container.addView(view)

        val density = resources.displayMetrics.density
        val screenH = resources.displayMetrics.heightPixels

        val heroBox = view.findViewById<FrameLayout>(R.id.story_hero_box)
        heroBox.layoutParams = (heroBox.layoutParams as LinearLayout.LayoutParams).apply {
            height = (screenH * 0.33f).toInt().coerceIn((200f * density).toInt(), (290f * density).toInt())
        }

        view.findViewById<ImageView>(R.id.story_art).setImageResource(story.artworkRes)
        view.findViewById<GeminiAuroraView>(R.id.story_aurora).welcomeMode = false

        view.findViewById<TextView>(R.id.story_genre_pill).text = story.genre
        view.findViewById<TextView>(R.id.story_author).text = story.authorHandle
        view.findViewById<TextView>(R.id.story_counter).text = "${story.index + 1} / ${stories.size}"

        populateDots(
            view.findViewById(R.id.story_dots_row),
            count = stories.size,
            activeIndex = story.index,
            activeColor = story.accentColor
        )

        val eyebrow = view.findViewById<TextView>(R.id.story_eyebrow)
        applyGeminiTextGradient(eyebrow)

        view.findViewById<TextView>(R.id.story_question).text = story.question
        view.findViewById<TextView>(R.id.story_scene).text = story.scene

        val choicesContainer = view.findViewById<LinearLayout>(R.id.choices_container)
        val choiceA = view.findViewById<TextView>(R.id.choice_a_btn)
        val choiceB = view.findViewById<TextView>(R.id.choice_b_btn)
        val aiBox = view.findViewById<LinearLayout>(R.id.ai_response_box)
        val thinkingRow = view.findViewById<LinearLayout>(R.id.ai_thinking_row)
        val thinkingSparkle = view.findViewById<GeminiSparkleView>(R.id.ai_thinking_sparkle)
        val resultBox = view.findViewById<LinearLayout>(R.id.ai_result_box)
        val consequenceView = view.findViewById<TextView>(R.id.ai_consequence)
        val rarityBadge = view.findViewById<TextView>(R.id.ai_rarity_badge)
        val retryBtn = view.findViewById<TextView>(R.id.btn_retry_choice)

        choiceA.text = story.choices[0].label
        choiceB.text = story.choices[1].label

        val inputCapsule = view.findViewById<LinearLayout>(R.id.gemini_input_capsule)
        inputCapsule.background = GeminiCapsuleDrawable(24f * density, 1.3f * density, 0xFF191B23.toInt())
        val inputEdit = view.findViewById<EditText>(R.id.input_custom_move)
        val sendBtn = view.findViewById<TextView>(R.id.btn_send_move)
        val peekTab = view.findViewById<LinearLayout>(R.id.branch_peek_tab)
        val peekText = view.findViewById<TextView>(R.id.branch_peek_text)

        fun updatePeekLabel() {
            peekText.text = getString(R.string.branches_peek_fmt, story.branches.size)
        }
        updatePeekLabel()

        val state = playStates.getOrPut(story.index) { StoryPlayState() }

        fun showResultImmediate(consequence: String, badge: String, selectedBtn: TextView?, otherBtn: TextView?) {
            choicesContainer.visibility = View.GONE
            aiBox.visibility = View.VISIBLE
            thinkingRow.visibility = View.GONE
            thinkingSparkle.setThinking(false)
            resultBox.alpha = 1f
            resultBox.translationY = 0f
            resultBox.visibility = View.VISIBLE
            consequenceView.text = consequence
            rarityBadge.text = badge
            selectedBtn?.setBackgroundResource(R.drawable.bg_choice_pill_selected)
            otherBtn?.setBackgroundResource(R.drawable.bg_choice_pill)
        }

        fun triggerAiReveal(consequence: String, badge: String, selectedBtn: TextView?) {
            cancelPendingAiThinking()
            choicesContainer.visibility = View.GONE
            choiceA.setBackgroundResource(R.drawable.bg_choice_pill)
            choiceB.setBackgroundResource(R.drawable.bg_choice_pill)
            selectedBtn?.setBackgroundResource(R.drawable.bg_choice_pill_selected)

            aiBox.visibility = View.VISIBLE
            aiBox.alpha = 0f
            aiBox.animate().alpha(1f).setDuration(200L).start()

            thinkingRow.visibility = View.VISIBLE
            thinkingSparkle.setThinking(true)
            resultBox.visibility = View.GONE

            val revealRunnable = Runnable {
                thinkingSparkle.setThinking(false)
                thinkingRow.visibility = View.GONE
                consequenceView.text = consequence
                rarityBadge.text = badge
                resultBox.alpha = 0f
                resultBox.translationY = 10f * density
                resultBox.visibility = View.VISIBLE
                resultBox.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(260L)
                    .setInterpolator(smoothInterpolator)
                    .start()
            }
            activeThinkingRunnable = revealRunnable
            mainHandler.postDelayed(revealRunnable, 520L)
        }

        // Восстановление предыдущего выбора, если уже играли эту историю
        when {
            state.selectedChoiceIndex != null -> {
                val idx = state.selectedChoiceIndex!!.coerceIn(0, 1)
                val ch = story.choices[idx]
                showResultImmediate(
                    ch.consequence,
                    "✦ ${ch.outcomeTitle} • ${ch.rarityPercent}% игроков",
                    if (idx == 0) choiceA else choiceB,
                    if (idx == 0) choiceB else choiceA
                )
            }
            state.customConsequence != null -> {
                showResultImmediate(
                    state.customConsequence!!,
                    "✦ ${state.customBadge ?: "Своя ветка"}",
                    null,
                    null
                )
            }
        }

        choiceA.setOnClickListener {
            state.selectedChoiceIndex = 0
            state.customMove = null
            state.customConsequence = null
            val ch = story.choices[0]
            triggerAiReveal(ch.consequence, "✦ ${ch.outcomeTitle} • ${ch.rarityPercent}% игроков", choiceA)
        }

        choiceB.setOnClickListener {
            state.selectedChoiceIndex = 1
            state.customMove = null
            state.customConsequence = null
            val ch = story.choices[1]
            triggerAiReveal(ch.consequence, "✦ ${ch.outcomeTitle} • ${ch.rarityPercent}% игроков", choiceB)
        }

        retryBtn.setOnClickListener {
            cancelPendingAiThinking()
            state.selectedChoiceIndex = null
            state.customMove = null
            state.customConsequence = null
            state.customBadge = null
            aiBox.visibility = View.GONE
            choiceA.setBackgroundResource(R.drawable.bg_choice_pill)
            choiceB.setBackgroundResource(R.drawable.bg_choice_pill)
            choicesContainer.alpha = 0f
            choicesContainer.visibility = View.VISIBLE
            choicesContainer.animate().alpha(1f).setDuration(220L).start()
        }

        fun submitCustomMove() {
            val raw = inputEdit.text?.toString()?.trim().orEmpty()
            if (raw.isEmpty()) return
            hideKeyboard(inputEdit)
            inputEdit.setText("")

            val (consequence, badge) = story.customReplyTemplate(raw)
            state.selectedChoiceIndex = null
            state.customMove = raw
            state.customConsequence = consequence
            state.customBadge = badge

            // Добавляем ветку пользователя в общий список веток истории (кроме дублей подряд)
            story.branches.add(
                0,
                UserBranch(
                    id = "user_${System.currentTimeMillis()}",
                    authorHandle = "@ты",
                    authorInitials = "ТЫ",
                    avatarColor = story.accentColor,
                    forkPrompt = raw,
                    continuation = consequence,
                    outcomeBadge = badge,
                    chaosPercent = 88,
                    likes = 1,
                    isLiked = true,
                    isCurrentUser = true
                )
            )
            updatePeekLabel()
            triggerAiReveal(consequence, "✦ $badge", null)
        }

        sendBtn.setOnClickListener { submitCustomMove() }
        inputEdit.setOnEditorActionListener { _, actionId, event ->
            val isSend = actionId == EditorInfo.IME_ACTION_SEND ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            if (isSend) {
                submitCustomMove()
                true
            } else {
                false
            }
        }

        peekTab.setOnClickListener {
            if (branchIndex == 0) {
                deckLayout.animateVerticalTransition(dragDown = true)
            }
        }

        applyInsetsToVisibleCard(container)
    }

    private fun bindBranchCard(container: FrameLayout, story: Story, branchIndex: Int) {
        container.removeAllViews()
        val view = LayoutInflater.from(this).inflate(R.layout.card_branch, container, false)
        container.addView(view)

        val branches = story.branches
        val safeIdx = (branchIndex - 1).coerceIn(0, (branches.size - 1).coerceAtLeast(0))
        val branch = branches[safeIdx]

        val density = resources.displayMetrics.density
        val screenH = resources.displayMetrics.heightPixels

        val heroBox = view.findViewById<FrameLayout>(R.id.branch_hero_box)
        heroBox.layoutParams = (heroBox.layoutParams as LinearLayout.LayoutParams).apply {
            height = (screenH * 0.24f).toInt().coerceIn((155f * density).toInt(), (215f * density).toInt())
        }

        view.findViewById<ImageView>(R.id.branch_art).setImageResource(story.artworkRes)
        view.findViewById<GeminiAuroraView>(R.id.branch_aurora).welcomeMode = false

        val backBtn = view.findViewById<TextView>(R.id.btn_back_to_story)
        backBtn.setOnClickListener {
            if (deckLayout.isTransitioning()) return@setOnClickListener
            forceReturnToMainOnNextVertical = true
            if (!deckLayout.animateVerticalTransition(dragDown = true)) {
                forceReturnToMainOnNextVertical = false
            }
        }

        view.findViewById<TextView>(R.id.branch_counter).text =
            getString(R.string.branch_counter_fmt, safeIdx + 1, branches.size)

        val avatarView = view.findViewById<TextView>(R.id.branch_avatar)
        avatarView.text = branch.authorInitials
        avatarView.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(branch.avatarColor)
            setStroke((1.2f * density).toInt(), 0x55FFFFFF)
        }

        view.findViewById<TextView>(R.id.branch_author).text = branch.authorHandle
        view.findViewById<TextView>(R.id.branch_tag).text = if (branch.isCurrentUser) {
            getString(R.string.branch_tag_yours)
        } else {
            getString(R.string.branch_tag_community)
        }

        populateDots(
            view.findViewById(R.id.branch_dots_row),
            count = branches.size,
            activeIndex = safeIdx,
            activeColor = branch.avatarColor
        )

        view.findViewById<View>(R.id.branch_quote_bar).setBackgroundColor(branch.avatarColor)
        view.findViewById<TextView>(R.id.branch_fork_prompt).text = branch.forkPrompt
        view.findViewById<TextView>(R.id.branch_continuation).text = branch.continuation
        view.findViewById<TextView>(R.id.branch_outcome_badge).text = "✦ ${branch.outcomeBadge}"
        view.findViewById<TextView>(R.id.branch_chaos_badge).text =
            getString(R.string.branch_chaos_fmt, branch.chaosPercent)

        val likeBtn = view.findViewById<TextView>(R.id.btn_branch_like)
        fun refreshLikeUi() {
            val heart = if (branch.isLiked) "♥" else "♡"
            likeBtn.text = "$heart ${formatLikes(branch.likes)}"
            likeBtn.setTextColor(if (branch.isLiked) 0xFFEA4335.toInt() else 0xFFF2F4F8.toInt())
        }
        refreshLikeUi()

        likeBtn.setOnClickListener {
            branch.isLiked = !branch.isLiked
            branch.likes += if (branch.isLiked) 1 else -1
            refreshLikeUi()
            likeBtn.animate()
                .scaleX(1.16f)
                .scaleY(1.16f)
                .setDuration(110L)
                .withEndAction {
                    likeBtn.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150L)
                        .setInterpolator(OvershootInterpolator())
                        .start()
                }
                .start()
        }

        view.findViewById<TextView>(R.id.btn_next_branch).setOnClickListener {
            forceReturnToMainOnNextVertical = false
            deckLayout.animateVerticalTransition(dragDown = false)
        }

        applyInsetsToVisibleCard(container)
    }

    private fun applyInsetsToVisibleCard(container: FrameLayout) {
        val density = resources.displayMetrics.density
        val screenH = resources.displayMetrics.heightPixels
        val pad14 = (14f * density).toInt()
        val pad16 = (16f * density).toInt()
        val pad20 = (20f * density).toInt()

        val keyboardOpen = imeInsetPx > navBarInsetPx
        val effectiveBottom = maxOf(navBarInsetPx, imeInsetPx)

        container.findViewById<View?>(R.id.welcome_content)?.setPadding(
            pad20,
            statusBarInsetPx + pad16,
            pad20,
            (44f * density).toInt()
        )
        container.findViewById<View?>(R.id.welcome_swipe_hint)?.let { hint ->
            val lp = hint.layoutParams as FrameLayout.LayoutParams
            lp.bottomMargin = navBarInsetPx + pad20
            hint.layoutParams = lp
        }

        container.findViewById<View?>(R.id.story_hud)?.setPadding(
            pad16,
            statusBarInsetPx + (10f * density).toInt(),
            pad16,
            0
        )
        container.findViewById<FrameLayout?>(R.id.story_hero_box)?.let { heroBox ->
            val targetHeight = if (keyboardOpen) {
                (112f * density).toInt()
            } else {
                (screenH * 0.33f).toInt().coerceIn((200f * density).toInt(), (290f * density).toInt())
            }
            val lp = heroBox.layoutParams as LinearLayout.LayoutParams
            if (lp.height != targetHeight) {
                lp.height = targetHeight
                heroBox.layoutParams = lp
            }
        }
        container.findViewById<View?>(R.id.branch_peek_tab)?.visibility =
            if (keyboardOpen) View.GONE else View.VISIBLE
        container.findViewById<View?>(R.id.story_bottom_area)?.setPadding(
            pad16,
            (6f * density).toInt(),
            pad16,
            effectiveBottom + if (keyboardOpen) (8f * density).toInt() else 0
        )

        container.findViewById<View?>(R.id.branch_hud)?.setPadding(
            pad16,
            statusBarInsetPx + (10f * density).toInt(),
            pad16,
            0
        )
        container.findViewById<View?>(R.id.branch_bottom_area)?.setPadding(
            pad20,
            (10f * density).toInt(),
            pad20,
            navBarInsetPx + pad14
        )
    }

    private fun populateDots(container: LinearLayout, count: Int, activeIndex: Int, activeColor: Int) {
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val heightPx = (6f * density).toInt()
        val inactiveWidth = (6f * density).toInt()
        val activeWidth = (16f * density).toInt()
        val gap = (4f * density).toInt()

        for (i in 0 until count) {
            val isActive = i == activeIndex
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    if (isActive) activeWidth else inactiveWidth,
                    heightPx
                ).apply {
                    if (i > 0) marginStart = gap
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = heightPx * 0.5f
                    setColor(if (isActive) activeColor else 0x55FFFFFF)
                }
            }
            container.addView(dot)
        }
    }

    private fun applyGeminiTextGradient(tv: TextView) {
        tv.post {
            val w = tv.paint.measureText(tv.text.toString()).coerceAtLeast(80f)
            tv.paint.shader = LinearGradient(
                0f, 0f, w, 0f,
                intArrayOf(
                    0xFF4285F4.toInt(),
                    0xFF9B51E0.toInt(),
                    0xFFEA4335.toInt(),
                    0xFFFBBC05.toInt()
                ),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
            tv.invalidate()
        }
    }

    private fun formatLikes(likes: Int): String {
        return if (likes >= 1000) {
            val tenths = (likes / 100)
            val whole = tenths / 10
            val rem = tenths % 10
            if (rem == 0) "${whole}K" else "${whole}.${rem}K"
        } else {
            likes.toString()
        }
    }

    private fun cancelPendingAiThinking() {
        activeThinkingRunnable?.let { mainHandler.removeCallbacks(it) }
        activeThinkingRunnable = null
    }

    private fun hideKeyboard(target: View? = currentFocus) {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        val token = target?.windowToken ?: window?.decorView?.windowToken ?: return
        imm.hideSoftInputFromWindow(token, 0)
    }
}
