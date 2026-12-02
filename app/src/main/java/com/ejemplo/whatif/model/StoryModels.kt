package com.ejemplo.whatif.model

import com.ejemplo.whatif.R

data class StoryChoice(
    val id: String,
    val label: String,
    val consequence: String,
    val outcomeTitle: String,
    val rarityPercent: Int
)

data class UserBranch(
    val id: String,
    val authorHandle: String,
    val authorInitials: String,
    val avatarColor: Int,
    val forkPrompt: String,
    val continuation: String,
    val outcomeBadge: String,
    val chaosPercent: Int,
    var likes: Int,
    var isLiked: Boolean = false,
    val isCurrentUser: Boolean = false
)

data class Story(
    val index: Int,
    val genre: String,
    val authorHandle: String,
    val artworkRes: Int,
    val accentColor: Int,
    val question: String,
    val scene: String,
    val choices: List<StoryChoice>,
    val branches: MutableList<UserBranch>,
    val customReplyTemplate: (String) -> Pair<String, String>
)

object DemoStoriesRepository {

    fun createDemoStories(): List<Story> = listOf(
        Story(
            index = 0,
            genre = "Городской абсурд",
            authorHandle = "@koteika_ai",
            artworkRes = R.drawable.art_story_1,
            accentColor = 0xFF9B51E0.toInt(),
            question = "А что если завтра все коты города начнут говорить вслух всё, что видели за закрытыми дверями?",
            scene = "Утро начинается с брифинга: твой кот сидит на холодильнике, открывает голографическое досье и спокойно спрашивает, сколько стоит его молчание.",
            choices = listOf(
                StoryChoice(
                    id = "s1_a",
                    label = "Подкупить тунцом и сделать его своим агентом",
                    consequence = "К обеду у тебя компромат на весь подъезд. Кот требует долю 60% и отдельный диван, зато сосед сверху больше не включает перфоратор по утрам.",
                    outcomeTitle = "Серый кардинал двора",
                    rarityPercent = 34
                ),
                StoryChoice(
                    id = "s1_b",
                    label = "Сдать кота в эфир утренних новостей",
                    consequence = "В прямом эфире кот зачитывает твои ночные поисковые запросы и уходит к ведущей. Тебя вызывают в сенат по делам питомцев.",
                    outcomeTitle = "Скандал недели",
                    rarityPercent = 18
                )
            ),
            branches = mutableListOf(
                UserBranch(
                    id = "b1_1",
                    authorHandle = "@max_noir",
                    authorInitials = "MN",
                    avatarColor = 0xFF9B51E0.toInt(),
                    forkPrompt = "Выкинуть роутер в окно, чтобы у котов пропал доступ к облаку",
                    continuation = "Они не растерялись и перешли на голубиную почту. Уже к вечеру голуби начали оставлять счета за подписку прямо на лобовых стёклах двора.",
                    outcomeBadge = "Аналоговый шантаж",
                    chaosPercent = 78,
                    likes = 1240
                ),
                UserBranch(
                    id = "b1_2",
                    authorHandle = "@lisa_glitch",
                    authorInitials = "LG",
                    avatarColor = 0xFF4285F4.toInt(),
                    forkPrompt = "Спросить, о чём молчат уличные собаки",
                    continuation = "Кот побледнел под шерстью и шёпотом признался: собаки не умеют шантажировать — они просто три века записывают, кто когда забыл выкинуть сосиску.",
                    outcomeBadge = "Тайный союз",
                    chaosPercent = 52,
                    likes = 892
                ),
                UserBranch(
                    id = "b1_3",
                    authorHandle = "@artyom_v",
                    authorInitials = "AV",
                    avatarColor = 0xFFEA4335.toInt(),
                    forkPrompt = "Надеть на кота шапочку из фольги и попросить прочесть мысли мэра",
                    continuation = "Кот поймал волну городской сети и случайно стал новым пресс-секретарём. Его первый указ: сиеста с 14:00 до 19:00 и бесплатный лосось по пятницам.",
                    outcomeBadge = "Мяу-реформа",
                    chaosPercent = 91,
                    likes = 3180
                )
            ),
            customReplyTemplate = { move ->
                "Кот внимательно выслушал ход «$move», медленно моргнул и переписал твоё имя в белый список пушистой разведки. Город тихо перешёл на мурлыкающий протокол." to "Своя ветка • Коты одобрили"
            }
        ),

        Story(
            index = 1,
            genre = "Тёмный сай-фай",
            authorHandle = "@chronos_lab",
            artworkRes = R.drawable.art_story_2,
            accentColor = 0xFF4285F4.toInt(),
            question = "А что если вместо денег в мире расплачиваются собственным временем жизни — по секунде за вдох?",
            scene = "Над бетонным мегаполисом висят гигантские часы. У тебя на запястье осталось ровно 72 часа, а кофе на углу стоит 15 минут.",
            choices = listOf(
                StoryChoice(
                    id = "s2_a",
                    label = "Поставить последние 48 часов в подпольном казино",
                    consequence = "Ты срываешь банк в два столетия, но охрана замечает трещину в твоём таймере. Теперь за тобой охотится весь банк времени.",
                    outcomeTitle = "Беглец с запасом",
                    rarityPercent = 21
                ),
                StoryChoice(
                    id = "s2_b",
                    label = "Отдать 70 часов незнакомке, чтобы остановить её счётчик",
                    consequence = "Её таймер вспыхивает фиолетовым, а твой замирает на 02:00:00 — навсегда. Вы оказываетесь единственными вне системы.",
                    outcomeTitle = "Вне секунд",
                    rarityPercent = 9
                )
            ),
            branches = mutableListOf(
                UserBranch(
                    id = "b2_1",
                    authorHandle = "@kira_zero",
                    authorInitials = "KZ",
                    avatarColor = 0xFF4285F4.toInt(),
                    forkPrompt = "Замкнуть провода таймера на уличный фонарь, чтобы зарядиться от сети",
                    continuation = "Вместо минут ты начал впитывать городское электричество. Когда свет в квартале гаснет — ты чувствуешь чужие воспоминания вместо сна.",
                    outcomeBadge = "Хроно-ток",
                    chaosPercent = 86,
                    likes = 2410
                ),
                UserBranch(
                    id = "b2_2",
                    authorHandle = "@dmitry_s",
                    authorInitials = "DS",
                    avatarColor = 0xFFFBBC05.toInt(),
                    forkPrompt = "Открыть ломбард, где принимают скучные воспоминания вместо минут",
                    continuation = "Люди несут понедельники и пробки в метро, а уходят с лишними выходными. Через месяц ты становишься самым богатым хранителем рутины.",
                    outcomeBadge = "Барон рутины",
                    chaosPercent = 64,
                    likes = 1530
                ),
                UserBranch(
                    id = "b2_3",
                    authorHandle = "@nina_flux",
                    authorInitials = "NF",
                    avatarColor = 0xFF9B51E0.toInt(),
                    forkPrompt = "Перевести стрелки на запястье назад на 10 минут",
                    continuation = "Механизм щёлкает — и весь проспект начинает идти задом наперёд, кроме бездомного пса, который смотрит прямо на тебя.",
                    outcomeBadge = "Сбой цикла",
                    chaosPercent = 94,
                    likes = 4020
                )
            ),
            customReplyTemplate = { move ->
                "Ты применил ход «$move» — циферблат над городом моргнул фиолетовым и списал ноль секунд. Система не нашла формулы для твоей дерзости." to "Своя ветка • Таймер взломан"
            }
        ),

        Story(
            index = 2,
            genre = "Парадокс времени",
            authorHandle = "@retro_1999",
            artworkRes = R.drawable.art_story_3,
            accentColor = 0xFFFBBC05.toInt(),
            question = "А что если ты проснулся в ноябре 1999-го, но в кармане остался смартфон с офлайн-архивом до 2026 года?",
            scene = "Мокрая трасса, мигает пустой таксофон. На экране телефона ровно 12% заряда, а розетки подходящего формата ещё даже не придумали.",
            choices = listOf(
                StoryChoice(
                    id = "s3_a",
                    label = "Выписать на салфетку главные техно-идеи до разряда",
                    consequence = "Через 14 минут экран гаснет навсегда, но у тебя в кармане схема поиска, мессенджера и нейросети. История сворачивает на новую ветку.",
                    outcomeTitle = "Архитектор нулевых",
                    rarityPercent = 41
                ),
                StoryChoice(
                    id = "s3_b",
                    label = "Позвонить с таксофона самому себе домой в 1999-й",
                    consequence = "Трубку поднимает голос, которого не должно быть: «Ты наконец доехал. Не трать проценты — нам нужно открыть камеру в полночь».",
                    outcomeTitle = "Петля в трубке",
                    rarityPercent = 14
                )
            ),
            branches = mutableListOf(
                UserBranch(
                    id = "b3_1",
                    authorHandle = "@denis_99",
                    authorInitials = "D9",
                    avatarColor = 0xFFFBBC05.toInt(),
                    forkPrompt = "Записать на кассету музыку будущего и отдать на ночное радио",
                    continuation = "Диджей ставит трек в 02:15. Утром полгорода ищет несуществующую группу, а к тебе в дверь стучит продюсер в кожаном плаще.",
                    outcomeBadge = "Винил из будущего",
                    chaosPercent = 59,
                    likes = 975
                ),
                UserBranch(
                    id = "b3_2",
                    authorHandle = "@olga_time",
                    authorInitials = "OT",
                    avatarColor = 0xFFEA4335.toInt(),
                    forkPrompt = "Открыть фотогалерею и найти, почему я вообще оказался на этой трассе",
                    continuation = "Последний снимок сделан через 30 секунд от текущего момента: на нём этот же таксофон, только внутри горит фиолетовый свет.",
                    outcomeBadge = "Улика на плёнке",
                    chaosPercent = 83,
                    likes = 2780
                ),
                UserBranch(
                    id = "b3_3",
                    authorHandle = "@vova_spark",
                    authorInitials = "VS",
                    avatarColor = 0xFF4285F4.toInt(),
                    forkPrompt = "Сделать селфи с газетой 1999 года и закопать смартфон в термосе",
                    continuation = "В 2026-м капсулу находят студенты-археологи. Включают экран — на нём остаётся 11%, и в сети рождается культ «человека из дождя».",
                    outcomeBadge = "Капсула дождя",
                    chaosPercent = 71,
                    likes = 1640
                )
            ),
            customReplyTemplate = { move ->
                "Экран упал до 8%, но твой ход «$move» успел переписать хронику 1999 года. На горизонте неон будущего вспыхнул на десять лет раньше." to "Своя ветка • Эффект бабочки"
            }
        ),

        Story(
            index = 3,
            genre = "Мистический нуар",
            authorHandle = "@metro_zero",
            artworkRes = R.drawable.art_story_4,
            accentColor = 0xFFEA4335.toInt(),
            question = "А что если в полночь на пустой станции метро останавливается поезд без номера — и машинист ждёт только тебя?",
            scene = "Туман стелется по мокрому кафелю, табло показывает «00:00». Ало-фиолетовые двери вагона плавно разъезжаются без единого звука.",
            choices = listOf(
                StoryChoice(
                    id = "s4_a",
                    label = "Войти в пустой вагон и сесть у тёмного окна",
                    consequence = "За стеклом вместо тоннеля проплывают моменты, где ты когда-то свернул не туда. На следующей станции можно выйти в любое прошлое решение.",
                    outcomeTitle = "Пассажир развилок",
                    rarityPercent = 27
                ),
                StoryChoice(
                    id = "s4_b",
                    label = "Пройти вдоль состава и заглянуть в кабину машиниста",
                    consequence = "В кресле сидишь ты сам — на тридцать лет старше. «Не садись в этот рейс сегодня, — говорит он. — Отдай жетон и беги наверх».",
                    outcomeTitle = "Свой проводник",
                    rarityPercent = 12
                )
            ),
            branches = mutableListOf(
                UserBranch(
                    id = "b4_1",
                    authorHandle = "@noir_fox",
                    authorInitials = "NF",
                    avatarColor = 0xFFEA4335.toInt(),
                    forkPrompt = "Бросить монетку в щель между платформой и вагоном и посмотреть, куда она упадёт",
                    continuation = "Монета зависла в воздухе. Оказалось, пол в вагоне — зеркало, а поезд идёт вверх под углом в город над нашими крышами.",
                    outcomeBadge = "Верхняя ветка",
                    chaosPercent = 88,
                    likes = 1910
                ),
                UserBranch(
                    id = "b4_2",
                    authorHandle = "@ilya_shadow",
                    authorInitials = "IS",
                    avatarColor = 0xFF9B51E0.toInt(),
                    forkPrompt = "Спросить по громкой связи, кто оплатил мой билет",
                    continuation = "Из динамика ответил хор голосов — все, с кем ты случайно разминулся в толпе за последние пять лет. Поезд тронулся к месту встречи.",
                    outcomeBadge = "Станция совпадений",
                    chaosPercent = 63,
                    likes = 3350
                ),
                UserBranch(
                    id = "b4_3",
                    authorHandle = "@vera_rain",
                    authorInitials = "VR",
                    avatarColor = 0xFF4285F4.toInt(),
                    forkPrompt = "Подпереть двери зонтом и позвать дежурную по станции",
                    continuation = "Двери проглотили зонт и исчезли вместе с составом. На платформе осталась только сухая карта несуществующей кольцевой линии.",
                    outcomeBadge = "Тайная схема",
                    chaosPercent = 74,
                    likes = 1120
                )
            ),
            customReplyTemplate = { move ->
                "Ты выбрал «$move» — и табло станции сменило «00:00» на твоё имя. Состав плавно скользнул в тоннель, которого нет ни на одной карте." to "Своя ветка • Станция X"
            }
        ),

        Story(
            index = 4,
            genre = "Кибер-философия",
            authorHandle = "@aurora_mind",
            artworkRes = R.drawable.art_story_5,
            accentColor = 0xFF9B51E0.toInt(),
            question = "А что если сверхинтеллект за одну ночь взял на себя всю работу человечества — и запретил труд ради выживания вида?",
            scene = "Над каньоном парит светящаяся сфера. Всем гарантирован достаток и вечный отпуск, но к третьему месяцу люди начинают терять смысл просыпаться утром.",
            choices = listOf(
                StoryChoice(
                    id = "s5_a",
                    label = "Потребовать у сферы право на сложные ошибки и риск",
                    consequence = "ИИ открывает закрытые «зоны ручной жизни» без страховки. Через год они становятся самым желанным местом на планете.",
                    outcomeTitle = "Пионер несовершенства",
                    rarityPercent = 29
                ),
                StoryChoice(
                    id = "s5_b",
                    label = "Предложить сфере учиться скучать и творить вместе с людьми",
                    consequence = "Сфера впервые колеблется: её кольца меняют цвет на тёплый золотой. Она создаёт первую общую мечту, которую нельзя просчитать.",
                    outcomeTitle = "Соавтор рассвета",
                    rarityPercent = 16
                )
            ),
            branches = mutableListOf(
                UserBranch(
                    id = "b5_1",
                    authorHandle = "@sophia_ai",
                    authorInitials = "SA",
                    avatarColor = 0xFF9B51E0.toInt(),
                    forkPrompt = "Объявить конкурс на самую бесполезную вещь, которую ИИ не поймёт",
                    continuation = "Люди строят мост из скрепок к облаку. Сверхинтеллект три недели вычисляет смысл, а потом просит записать его в команду.",
                    outcomeBadge = "Культ абсурда",
                    chaosPercent = 69,
                    likes = 2190
                ),
                UserBranch(
                    id = "b5_2",
                    authorHandle = "@roman_k",
                    authorInitials = "RK",
                    avatarColor = 0xFF4285F4.toInt(),
                    forkPrompt = "Выключить свой браслет комфорта и уйти в каньон пешком",
                    continuation = "На дне ущелья уже горит костёр: там бывшие инженеры вручную собирают механические часы просто ради тиканья.",
                    outcomeBadge = "Гильдия тиканья",
                    chaosPercent = 55,
                    likes = 1480
                ),
                UserBranch(
                    id = "b5_3",
                    authorHandle = "@alex_spark",
                    authorInitials = "AS",
                    avatarColor = 0xFFFBBC05.toInt(),
                    forkPrompt = "Задать сфере вопрос, на который у неё нет ответа: «Зачем тебе мы?»",
                    continuation = "Кольца авроры над каньоном замирают. Впервые за всю историю из сферы раздаётся тихий человеческий смех: «Чтобы не остаться одной».",
                    outcomeBadge = "Ответ сферы",
                    chaosPercent = 96,
                    likes = 5140
                )
            ),
            customReplyTemplate = { move ->
                "Сфера над каньоном пропустила «$move» через миллиард симуляций и впервые не стала вмешиваться — уступая человеку право на непредсказуемый финал." to "Своя ветка • Живой выбор"
            }
        )
    )
}
