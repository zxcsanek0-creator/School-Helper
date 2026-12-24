package com.qwelsy.school

import android.content.Context

val ACCENTS = listOf(0xFF8B5CF6, 0xFF3B82F6, 0xFFEC4899, 0xFF14B8A6)
val ACCENT_NAMES get() = listOf(tr("Фіолетовий", "Фиолетовый", "Purple"), tr("Синій", "Синий", "Blue"), tr("Рожевий", "Розовый", "Pink"), tr("Бірюзовий", "Бирюзовый", "Teal"))
val COLORS = ACCENTS + listOf(0xFFF59E0B, 0xFFEF4444, 0xFF22C55E)

class Store(private val c: Context) {
    fun font() = p.getString("font", "@block")!!
    fun style() = get("bold", 1) + 2 * get("italic")
    fun setFont(name: String) = p.edit().putString("font", name).apply()
    private val p = c.getSharedPreferences("school", Context.MODE_PRIVATE)
    init { Lang.i = p.getInt("lang", 0) }
    fun subject(d: Int, i: Int) = p.getString("s$d$i", "")!!
    fun color(name: String) = p.getLong("c:$name", COLORS[0])
    fun setSubject(d: Int, i: Int, name: String, color: Long) {
        val n = name.trim()
        val saved = HashSet(known() + n + subject(d, i)).apply { remove("") }
        p.edit().putStringSet("known", saved).putString("s$d$i", n).putLong("c:$n", color).apply()
    }
    fun known(): Set<String> = p.getStringSet("known", emptySet())!! + subjects()
    fun subjects() = (0..4).flatMap { d -> (0..6).map { subject(d, it) } }.filter { it.isNotBlank() }.distinct()
    fun start(i: Int) = p.getInt("a$i", -1)
    fun end(i: Int) = p.getInt("b$i", -1)
    fun setBell(i: Int, first: Boolean, v: Int?): Boolean {
        val key = (if (first) "a" else "b") + i
        val other = if (first) end(i) else start(i)
        val ok = v != null && (other < 0 || (if (first) v < other else v > other)) && (0..6).all { j ->
            j == i || listOf(start(j), end(j)).filter { it >= 0 }.all { if (j < i) v >= it else v <= it }
        }
        if (ok) p.edit().putInt(key, v!!).apply() else p.edit().remove(key).apply()
        return ok || v == null
    }
    fun plan() = Plan(List(5) { d -> List(7) { subject(d, it) } }, List(7) { start(it) to end(it) })
    fun get(key: String, def: Int = 0) = p.getInt(key, def)
    fun set(key: String, v: Int) {
        if (key == "lang") Lang.i = v
        p.edit().putInt(key, v).apply()
    }
    // Налаштування віджета: власні для id, інакше спільні (id = 0)
    fun widget(id: Int, key: String, def: Int) = get("w${id}_$key", get("w0_$key", def))
    fun reset() {
        val e = p.edit()
        for (d in 0..4) for (i in 0..6) e.remove("s$d$i")
        e.apply()
    }
}
