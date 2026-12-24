package com.qwelsy.school

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.ZoneId

class SchoolWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        update(context)
    }
    companion object {
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        fun build(c: Context, id: Int): RemoteViews {
            val s = Store(c)
            val now = LocalDateTime.now()
            val x = info(s.plan(), now)
            val sec = now.toLocalTime().toSecondOfDay()
            val o = AppWidgetManager.getInstance(c).getAppWidgetOptions(id)
            val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
            val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            val width = if (w > 0) w else 320
            val small = h in 1..119
            val font = s.font()
            val wide = font == "@block" || font == "@mc"
            val v = RemoteViews(c.packageName, c.resources.getIdentifier("w_system_${s.style()}", "layout", c.packageName))
            val k = s.get("fsize", 100) / 100f
            val fit = if (wide) .85f else 1f
            v.setTextViewTextSize(R.id.clock, TypedValue.COMPLEX_UNIT_SP,
                minOf(40f * k, (width - 37) * .4f / 2.6f))
            v.setTextViewTextSize(R.id.left, TypedValue.COMPLEX_UNIT_SP, 14 * k)
            fun show(view: Int, yes: Boolean) = v.setViewVisibility(view, if (yes) View.VISIBLE else View.GONE)

            val bg = s.widget(id, "bg", 0)
            v.setImageViewResource(R.id.bg, listOf(R.drawable.bg0, R.drawable.bg1, R.drawable.bg2, R.drawable.bg3, R.drawable.bg4)[bg])
            v.setInt(R.id.bg, "setImageAlpha", s.widget(id, "alpha", 100) * 255 / 100)
            val main = if (bg == 4) 0xFF180D2B.toInt() else 0xFFF8F5FF.toInt()
            val accent = if (bg == 4) 0xFF6D28D9.toInt() else 0xFFC4B5FD.toInt()
            val tint = ACCENTS[s.widget(id, "accent", 0)].toInt()
            val bright = if (s.widget(id, "accent", 0) == 0) accent else tint
            v.setImageViewBitmap(R.id.art, art(c, width, if (h > 0) h else 180, season(s.get("season"), now.monthValue)))
            show(R.id.art, s.widget(id, "deco", 1) == 1)
            v.setTextColor(R.id.clock, main)
            v.setTextColor(R.id.left, bright)
            if (Build.VERSION.SDK_INT >= 31) v.setColorStateList(R.id.bar, "setProgressTintList", ColorStateList.valueOf(tint))

            val tf = Fonts.load(c, font)
            fun text(view: Int, image: Int, value: String, sp: Int, color: Int, max: Int, visible: Boolean = true) {
                v.setTextViewText(view, value)
                v.setTextColor(view, color)
                v.setTextViewTextSize(view, TypedValue.COMPLEX_UNIT_SP, sp * k * fit)
                show(view, visible && tf == null)
                val draw = visible && tf != null && value.isNotEmpty()
                if (draw) v.setImageViewBitmap(image, textImage(c, value, tf!!, sp * k, color, max, s.style()))
                show(image, draw)
            }
            val left = (width - 37) * 2 / 5
            val right = (width - 37) * 3 / 5 - 6
            text(R.id.date, R.id.date_img, dateText(now).replace(", ", "\n"), 12, bright, left, s.widget(id, "date", 1) == 1 && w !in 1..229)
            text(R.id.head, R.id.head_img, x.head, 11, bright, right)
            text(R.id.name, R.id.name_img, x.name, 18, main, right)
            text(R.id.time, R.id.time_img, x.time, 12, main, right, !small)
            text(R.id.next, R.id.next_img, x.next, 11, bright, right, s.widget(id, "next", 1) == 1 && !small)
            val to = x.to
            val from = x.from
            show(R.id.left, to != null)
            if (to != null) {
                v.setChronometerCountDown(R.id.left, true)
                v.setChronometer(R.id.left, SystemClock.elapsedRealtime() + (to * 60 - sec) * 1000L, tr("Залишилось %s", "Осталось %s", "%s left"), true)
            }
            show(R.id.bar, from != null && s.widget(id, "bar", 1) == 1)
            if (from != null && to != null) v.setProgressBar(R.id.bar, (to - from) * 60, sec - from * 60, false)
            v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), FLAGS))
            return v
        }

        fun update(c: Context) {
            val manager = AppWidgetManager.getInstance(c)
            val ids = manager.getAppWidgetIds(ComponentName(c, SchoolWidget::class.java))
            if (ids.isEmpty()) return
            ids.forEach { manager.updateAppWidget(it, build(c, it)) }
            val now = LocalDateTime.now()
            val to = info(Store(c).plan(), now).to
            val sec = now.toLocalTime().toSecondOfDay()
            // до зміни стану (не рідше ніж раз на 5 хв під час відліку) або до півночі
            val wait = if (to != null) minOf(to * 60 - sec, 300) else 86400 - sec
            val at = now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() + wait * 1000L + 500
            val pi = PendingIntent.getBroadcast(c, 1, Intent(c, SchoolWidget::class.java), FLAGS)
            // точний будильник, щоб відлік не йшов у мінус після дзвінка
            val alarms = c.getSystemService(AlarmManager::class.java)
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }
}
