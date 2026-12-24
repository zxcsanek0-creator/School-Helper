package com.qwelsy.school

import android.content.Context

val ACCENTS = listOf(0xFF8B5CF6, 0xFF3B82F6, 0xFFEC4899, 0xFF14B8A6)
val ACCENT_NAMES get() = listOf(tr("Фіолетовий", "Фиолетовый", "Purple"), tr("Синій", "Синий", "Blue"), tr("Рожевий", "Розовый", "Pink"), tr("Бірюзовий", "Бирюзовый", "Teal"))
val COLORS = ACCENTS + listOf(0xFFF59E0B, 0xFFEF4444, 0xFF22C55E)

class Store(c: Context) {
    private val p = c.getSharedPreferences("school", Context.MODE_PRIVATE)
    init { Lang.i = p.getInt("lang", 0) }
    fun subject(d: Int, i: Int) = p.getString("s$d$i", "")!!
    fun color(name: String) = p.getLong("c:$name", COLORS[0])
    fun setSubject(d: Int, i: Int, name: String, color: Long) {
        p.edit().putString("s$d$i", name.trim()).putLong("c:${name.trim()}", color).apply()
    }
    fun subjects() = (0..4).flatMap { d -> (0..6).map { subject(d, it) } }.filter { it.isNotBlank() }.distinct()
    fun start(i: Int) = p.getInt("a$i", 510 + i * 55)
    fun end(i: Int) = p.getInt("b$i", 555 + i * 55)
    fun setBell(i: Int, a: Int, b: Int): Boolean {
        if (b <= a || (i > 0 && a < end(i - 1)) || (i < 6 && b > start(i + 1))) return false
        p.edit().putInt("a$i", a).putInt("b$i", b).apply()
        return true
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
