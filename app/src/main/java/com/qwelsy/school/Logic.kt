package com.qwelsy.school

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Lang { var i = 0 }
fun tr(uk: String, ru: String, en: String) = listOf(uk, ru, en)[Lang.i]
val DAYS get() = listOf(tr("Понеділок", "Понедельник", "Monday"), tr("Вівторок", "Вторник", "Tuesday"), tr("Середа", "Среда", "Wednesday"), tr("Четвер", "Четверг", "Thursday"), tr("П’ятниця", "Пятница", "Friday"))
fun minutes(n: Int): String {
    val one = n % 10 == 1 && n % 100 != 11
    val few = n % 10 in 2..4 && n % 100 !in 12..14
    return "$n " + tr(if (one) "хвилина" else if (few) "хвилини" else "хвилин", if (one) "минута" else if (few) "минуты" else "минут", if (n == 1) "minute" else "minutes")
}
fun hm(m: Int) = if (m < 0) "--:--" else "%02d:%02d".format(m / 60, m % 60)
fun dateText(t: LocalDateTime): String = t.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale(listOf("uk", "ru", "en")[Lang.i])))
fun season(pref: Int, month: Int) = when (pref) { 0 -> if (month in 3..5) 2 else if (month in 6..8) 3 else if (month in 9..11) 4 else 1; 5 -> 0; else -> pref }

enum class State { BEFORE_SCHOOL, LESSON, BREAK, SCHOOL_FINISHED, WEEKEND, NOT_CONFIGURED }
data class Plan(val names: List<List<String>>, val bells: List<Pair<Int, Int>>) {
    fun lessons(d: Int) = (0..6).filter { names[d][it].isNotBlank() && bells[it].first >= 0 && bells[it].second > bells[it].first }
}
data class Info(val state: State, val head: String, val name: String, val time: String = "",
    val from: Int? = null, val to: Int? = null, val next: String = "")

fun info(p: Plan, now: LocalDateTime): Info {
    if ((0..4).all { p.lessons(it).isEmpty() })
        return Info(State.NOT_CONFIGURED, "QSchool", if (p.names.any { day -> day.any { it.isNotBlank() } }) tr("Введіть час дзвінків", "Введите время звонков", "Enter the bell times") else tr("Розклад ще не налаштовано", "Расписание ещё не настроено", "No timetable yet"))
    val d = now.dayOfWeek.value - 1
    val m = now.hour * 60 + now.minute
    val nd = (1..7).map { (d + it) % 7 }.first { it < 5 && p.lessons(it).isNotEmpty() }
    val f = p.lessons(nd).first()
    val later = "${DAYS[nd]}: ${p.names[nd][f]}, ${hm(p.bells[f].first)}"
    if (d > 4) return Info(State.WEEKEND, tr("Відпочинок", "Отдых", "Time off"), tr("Вихідний день", "Выходной день", "Weekend"), next = later)
    val list = p.lessons(d)
    val i = list.firstOrNull { m < p.bells[it].second }
        ?: return Info(State.SCHOOL_FINISHED, tr("Завершено уроків: ${list.size}", "Завершено уроков: ${list.size}", "Lessons done: ${list.size}"), tr("Уроки на сьогодні завершено", "Уроки на сегодня закончены", "School is over for today"), next = later)
    val (a, b) = p.bells[i]
    val name = p.names[d][i]
    if (m >= a) {
        val n = list.firstOrNull { it > i }
        val next = if (n == null) tr("Це останній урок", "Это последний урок", "This is the last lesson") else tr("Перерва ${p.bells[n].first - b} хв: ${p.names[d][n]}", "Перемена ${p.bells[n].first - b} мин: ${p.names[d][n]}", "Break ${p.bells[n].first - b} min: ${p.names[d][n]}")
        return Info(State.LESSON, tr("Зараз урок · ${i + 1}", "Сейчас урок · ${i + 1}", "Lesson ${i + 1} now"), name, "${hm(a)} — ${hm(b)}", a, b, next)
    }
    val prev = list.lastOrNull { it < i }
        ?: return Info(State.BEFORE_SCHOOL, tr("До початку уроків", "До начала уроков", "Before school"), name, tr("Початок о ${hm(a)}", "Начало в ${hm(a)}", "Starts at ${hm(a)}"), to = a)
    val end = p.bells[prev].second
    return Info(State.BREAK, tr("Зараз перерва ${minutes(a - end)}", "Сейчас перемена ${minutes(a - end)}", "Break now ${minutes(a - end)}"), tr("Далі: $name", "Далее: $name", "Next: $name"), tr("Початок о ${hm(a)}", "Начало в ${hm(a)}", "Starts at ${hm(a)}"), end, a)
}
