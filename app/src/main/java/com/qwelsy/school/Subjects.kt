package com.qwelsy.school

// назва | як ще можуть написати
private val BASE = """Українська мова|украинский язык
Українська література|украинская литература
Зарубіжна література|зарубежная литература
Англійська мова|английский язык
Математика|
Алгебра|
Геометрія|
Фізика|
Хімія|
Біологія|
Географія|
Історія України|история Украины
Всесвітня історія|всемирная история
Інформатика|
Фізична культура|физкультура физическая
Мистецтво|искусство
Громадянська освіта|гражданское образование
Правознавство|правоведение
Основи здоров’я|основы здоровья
Захист України|защита
Технології|трудовое обучение труды
Астрономія|
Німецька мова|немецкий язык
Природознавство|природоведение""".lines().associate { it.substringBefore('|') to it.substringAfter('|') }

fun norm(s: String) = s.trim().lowercase().replace('і', 'и').replace('ї', 'и').replace('є', 'е').replace('ы', 'и').replace('ё', 'е')

fun suggest(query: String, known: Set<String>): List<String> {
    val words = norm(query).split(" ").filter { it.isNotBlank() }.map { it.take(4) }
    return (known.sorted() + BASE.keys).distinctBy { norm(it) }.filter { name ->
        val all = norm(name + " " + BASE[name].orEmpty()).split(" ")
        words.all { w -> all.any { it.startsWith(w) } }
    }.take(4)
}
