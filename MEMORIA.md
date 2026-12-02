# Memoria del proyecto

- 2026-12-02: Создано интерактивное демо Android-приложения «А что если..?» (`com.ejemplo.whatif`) на чистом Android SDK без AndroidX/Compose (`minSdk 24`, `compileSdk 36`, точка входа `ActividadPrincipal`).
- 2026-12-02: Визуальный стиль Gemini Chat Dark (`#0E0F12`) с кастомным 4-цветным градиентом Синий `#4285F4` → Фиолетовый `#9B51E0` (вместо зелёного) → Красный `#EA4335` → Жёлтый `#FBBC05` (`GeminiAuroraView`, `GeminiSparkleView`, `GeminiSwipeHintView`, `GeminiCapsuleDrawable`).
- 2026-12-02: 2D-навигация в `StoryDeckLayout`: горизонтальные свайпы (Tinder) переключают 5 историй (`DemoStoriesRepository`) и стартовый экран с пословным появлением «А что если..?»; вертикальные свайпы открывают ветки других игроков и позволяют добавлять свой ход через нижнюю капсулу ввода. 5 WebP-обложек (`art_story_1..5.webp`) лежат в `app/src/main/res/drawable-nodpi/`.
- 2026-12-02: Доработка плавности и UX: убраны аллокации шейдеров/путей на кадрах и цветовой стык в `GeminiAuroraView` и `GeminiSwipeHintView`, добавлена совместная работа `StoryDeckLayout` со `ScrollView` (`story_scroll`, `branch_scroll`), поддержка отступов клавиатуры IME для Android 11–16 и возврат свайпом к стартовому экрану.
- 2026-12-02: Репозиторий `https://github.com/yusibov2026-hue/What-if` и workflow `.github/workflows/release-apk.yml` для автоматической сборки и публикации debug-signed APK в GitHub Releases (`v1.0-demo`).
- 2026-12-02: В `settings.gradle.kts` задано `rootProject.name = "What-if"` (Gradle запрещает `?` в имени проекта).
