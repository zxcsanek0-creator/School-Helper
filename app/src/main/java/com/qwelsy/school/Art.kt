package com.qwelsy.school

import android.content.Context
import android.graphics.*
import android.text.StaticLayout
import android.text.TextPaint

// Декорації віджета: світіння та сезонний малюнок
fun art(c: Context, wDp: Int, hDp: Int, kind: Int): Bitmap {
    val k = 2f
    val w = wDp * k
    val h = hDp * k
    val b = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
    val g = Canvas(b)
    g.clipPath(Path().apply { addRoundRect(0f, 0f, w, h, 28 * k, 28 * k, Path.Direction.CW) })
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    fun glow(x: Float, y: Float, r: Float, color: Int) {
        p.shader = RadialGradient(x, y, r, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
        g.drawCircle(x, y, r, p)
        p.shader = null
    }
    glow(w * .15f, 0f, h * .9f, 0x668B5CF6)
    glow(w, h, h * .8f, 0x55C4B5FD)
    if (kind == 3) {
        glow(w - 24 * k, 20 * k, 46 * k, 0xAAFCD34D.toInt())
        p.color = 0xCCFDE68A.toInt(); p.strokeWidth = 2 * k
        g.drawCircle(w - 24 * k, 20 * k, 9 * k, p)
        for (i in 0..7) {
            g.save(); g.rotate(i * 45f, w - 24 * k, 20 * k)
            g.drawLine(w - 11 * k, 20 * k, w - 5 * k, 20 * k, p); g.restore()
        }
    }
    if (kind > 0) for (i in 0 until 26) {
        val x = (i * .618f % 1f) * w
        // частинки біля верхнього та нижнього краю, щоб не перекривати текст
        val y = if (i % 2 == 0) (i * .37f % 1f) * h * .18f else h - (i * .53f % 1f) * h * .16f
        val r = (2 + i % 3) * k
        p.strokeWidth = k
        p.color = when (kind) { 1 -> 0xAAE0E7FF; 2 -> 0xAAF0ABFC; 3 -> 0x99FCD34D; else -> 0xAAFB923C }.toInt()
        g.save(); g.rotate(i * 47f, x, y)
        if (kind == 1) for (a in 0..2) { g.drawLine(x - r * 1.5f, y, x + r * 1.5f, y, p); g.rotate(60f, x, y) }
        else if (kind == 3) g.drawCircle(x, y, r * .6f, p)
        else g.drawOval(x - r * 1.6f, y - r * .8f, x + r * 1.6f, y + r * .8f, p)
        g.restore()
    }
    return b
}

// Текст власним шрифтом: віджет показує його як зображення
fun textImage(c: Context, text: String, tf: Typeface, sp: Float, color: Int, maxDp: Int, style: Int): Bitmap {
    val m = c.resources.displayMetrics
    val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
    p.typeface = Typeface.create(tf, style); p.textSize = sp * m.density; p.color = color
    val max = maxDp * m.density
    // переносимо по словах; якщо не вміщається у два рядки — зменшуємо шрифт, нічого не обрізаємо
    val limit = max.toInt().coerceAtLeast(1)
    fun layout(t: String) = StaticLayout.Builder.obtain(t, 0, t.length, p, limit).build()
    fun fits(t: String) = t.split(" ").all { p.measureText(it) <= limit } && layout(t).lineCount <= 2
    val parts = text.split("\n")
    val smallest = p.textSize * .6f
    while (p.textSize > smallest && !parts.all { fits(it) }) p.textSize *= .95f
    val lines = parts.flatMap { part ->
        val l = layout(part)
        (0 until l.lineCount).map { part.substring(l.getLineStart(it), l.getLineEnd(it)).trim() }
    }
    val line = p.fontMetricsInt.run { bottom - top }
    val width = lines.maxOf { p.measureText(it) }.toInt() + 2
    val b = Bitmap.createBitmap(m, width, line * lines.size, Bitmap.Config.ARGB_8888)
    lines.forEachIndexed { i, s -> Canvas(b).drawText(s, (width - p.measureText(s)) / 2, (i * line - p.fontMetricsInt.top).toFloat(), p) }
    return b
}
