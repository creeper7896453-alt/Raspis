package com.gorilla.lessons

import java.time.Duration
import java.time.LocalDateTime

// ---------- Модель ----------
data class Lesson(
    val num: Int,
    val name: String,
    val room: String,
    val dow: Int,          // 0 = воскресенье ... 6 = суббота (как getDay() в JS)
    val offset: Int,       // через сколько дней от сегодня
    val start: LocalDateTime,
    val end: LocalDateTime,
)

data class Theme(val e: String, val c1: Long, val c2: Long, val s: String?)

// ---------- Время уроков (одинаково пн-пт) ----------
private val TIMES = listOf(
    "8:30" to "9:10",   // 1 урок (в расписании пустой)
    "9:25" to "10:05",
    "10:20" to "11:00",
    "11:15" to "11:55",
    "12:15" to "12:55",
    "13:15" to "13:55",
    "14:15" to "14:55",
)

// ---------- Расписание: (номер урока, предмет, кабинет) ----------
private val SCHEDULE: Map<Int, List<Triple<Int, String, String>>> = mapOf(
    1 to listOf( // Понедельник
        Triple(2, "Разговоры о важном", "4013"),
        Triple(3, "Физическая культура", "сп.з."),
        Triple(4, "Английский язык | Технология", "л.4040 | 4013"),
        Triple(5, "Математика", "4039"),
        Triple(6, "Литература", "4043"),
        Triple(7, "Русский язык", "4043"),
    ),
    2 to listOf( // Вторник
        Triple(2, "Математика", "4039"),
        Triple(3, "Биология", "4006"),
        Triple(4, "Изобразительное искусство", "4016"),
        Triple(5, "Английский язык | Технология", "л.4040 | 4013"),
        Triple(6, "Русский язык", "4043"),
        Triple(7, "История", "2086"),
    ),
    3 to listOf( // Среда
        Triple(2, "Математика", "4039"),
        Triple(3, "Русский язык", "4043"),
        Triple(4, "Литература", "4043"),
        Triple(5, "Практикум по истории", "2086"),
        Triple(6, "Технология | Английский язык", "4013 | л.4042"),
        Triple(7, "История", "2086"),
    ),
    4 to listOf( // Четверг
        Triple(2, "География", "4018"),
        Triple(3, "Русский язык", "4043"),
        Triple(4, "Математика", "4039"),
        Triple(5, "Практикум по математике", "4039"),
        Triple(6, "Технология | Английский язык", "4013 | л.4042"),
        Triple(7, "Музыка", "4016"),
    ),
    5 to listOf( // Пятница
        Triple(2, "Физическая культура", "сп.з."),
        Triple(3, "История", "2086"),
        Triple(4, "Математика", "4039"),
        Triple(5, "Русский язык", "4043"),
        Triple(6, "Литература", "4043"),
        Triple(7, "Черчение", "4033"),
    ),
)

// ---------- Темы предметов ----------
private val THEMES: Map<String, Theme> = mapOf(
    "Разговоры о важном"            to Theme("💬", 0xFF0575E6, 0xFF021B79, "Разговоры"),
    "Физическая культура"           to Theme("⚽", 0xFF00B09B, 0xFF2E8B2E, "Физкультура"),
    "Английский язык | Технология"  to Theme("🇬🇧", 0xFF1D2671, 0xFFC33764, "Англ | Техн"),
    "Технология | Английский язык"  to Theme("🛠️", 0xFF485563, 0xFF1D2671, "Техн | Англ"),
    "Математика"                    to Theme("➗", 0xFFF12711, 0xFFB3123C, "Математика"),
    "Практикум по математике"       to Theme("📐", 0xFFEE0979, 0xFFFF6A00, "Практикум"),
    "Литература"                    to Theme("📖", 0xFF614385, 0xFF516395, "Литература"),
    "Русский язык"                  to Theme("✍️", 0xFF2193B0, 0xFF1B4F8F, "Русский"),
    "Биология"                      to Theme("🧬", 0xFF2E8B2E, 0xFF0F5C3A, "Биология"),
    "Изобразительное искусство"     to Theme("🎨", 0xFFFF7E5F, 0xFFE0356B, "ИЗО"),
    "История"                       to Theme("🏛️", 0xFFB7791F, 0xFF6B3E0A, "История"),
    "Практикум по истории"          to Theme("📜", 0xFF8D6E3F, 0xFF4E3412, "Практикум"),
    "География"                     to Theme("🌍", 0xFF11998E, 0xFF0B5D6B, "География"),
    "Музыка"                        to Theme("🎵", 0xFFDA22FF, 0xFF6A11CB, "Музыка"),
    "Черчение"                      to Theme("📏", 0xFF3A7BD5, 0xFF1E3C9C, "Черчение"),
)
val DEFAULT_THEME = Theme("📚", 0xFF232526, 0xFF414345, null)

fun theme(name: String) = THEMES[name] ?: DEFAULT_THEME
fun shortName(name: String) = theme(name).s ?: name

// "4013" -> "каб. 4013", "сп.з." -> "сп.з."
fun roomLabel(room: String) = if (room.firstOrNull()?.isDigit() == true) "каб. $room" else room

private val DAY_NAMES = listOf("воскресенье", "понедельник", "вторник", "среду", "четверг", "пятницу", "субботу")

// ---------- Логика ----------
private fun at(day: LocalDateTime, hhmm: String): LocalDateTime {
    val (h, m) = hhmm.split(":").map { it.toInt() }
    return day.withHour(h).withMinute(m).withSecond(0).withNano(0)
}

fun fmt(d: LocalDateTime) = "%d:%02d".format(d.hour, d.minute)

fun humanMins(from: LocalDateTime, to: LocalDateTime): String {
    val ms = Duration.between(from, to).toMillis()
    val m = maxOf(1L, Math.ceil(ms / 60000.0).toLong()).toInt()
    if (m < 60) return "$m мин"
    val h = m / 60
    val r = m % 60
    return if (r == 0) "$h ч" else "$h ч $r мин"
}

fun buildLessons(now: LocalDateTime): List<Lesson> {
    val out = mutableListOf<Lesson>()
    for (offset in 0 until 8) {
        val day = now.plusDays(offset.toLong())
        val dow = day.dayOfWeek.value % 7 // Пн=1 ... Вс=7 -> 0
        val lessons = SCHEDULE[dow] ?: continue
        val times = TIMES
        for ((num, name, room) in lessons) {
            val t = times[num - 1]
            out += Lesson(num, name, room, dow, offset, at(day, t.first), at(day, t.second))
        }
    }
    return out
}

fun dayLabel(l: Lesson) = when (l.offset) {
    0 -> "Сегодня"
    1 -> "Завтра"
    else -> "В " + DAY_NAMES[l.dow]
}

fun whenLabel(l: Lesson, now: LocalDateTime) =
    if (l.offset == 0) "через ${humanMins(now, l.start)}" else dayLabel(l)

/** Когда в следующий раз перерисовать виджет: макс. 5 мин, но точно на границах уроков. */
fun nextRefresh(now: LocalDateTime): LocalDateTime {
    val all = buildLessons(now)
    var r = now.plusMinutes(5)
    all.firstOrNull { it.start <= now && now < it.end }?.let { if (it.end < r) r = it.end }
    all.firstOrNull { it.start > now }?.let { if (it.start < r) r = it.start }
    return r
}
