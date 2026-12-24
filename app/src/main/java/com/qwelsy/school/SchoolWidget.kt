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
            val small = h in 1..119
            val v = RemoteViews(c.packageName, R.layout.widget)
            fun show(view: Int, yes: Boolean) = v.setViewVisibility(view, if (yes) View.VISIBLE else View.GONE)

            val bg = s.widget(id, "bg", 0)
            v.setImageViewResource(R.id.bg, listOf(R.drawable.bg0, R.drawable.bg1, R.drawable.bg2, R.drawable.bg3, R.drawable.bg4)[bg])
            v.setInt(R.id.bg, "setImageAlpha", s.widget(id, "alpha", 100) * 255 / 100)
            val main = if (bg == 4) 0xFF180D2B.toInt() else 0xFFF8F5FF.toInt()
            val accent = ACCENTS[s.widget(id, "accent", 0)].toInt()
            listOf(R.id.clock, R.id.name, R.id.time, R.id.left).forEach { v.setTextColor(it, main) }
            listOf(R.id.head, R.id.date, R.id.next, R.id.deco).forEach { v.setTextColor(it, accent) }
            if (Build.VERSION.SDK_INT >= 31) v.setColorStateList(R.id.bar, "setProgressTintList", ColorStateList.valueOf(accent))

            v.setTextViewText(R.id.date, dateText(now).replace(", ", "\n"))
            val deco = listOf("", "❄  ❅  ❄", "✿  ❀  ✿", "✦  ✧  ✦", "🍂  🍁  🍂")
            v.setTextViewText(R.id.deco, deco[season(s.get("season"), now.monthValue)])
            v.setTextViewText(R.id.head, x.head)
            v.setTextViewText(R.id.name, x.name)
            v.setTextViewText(R.id.time, x.time)
            v.setTextViewText(R.id.next, x.next)
            show(R.id.date, s.widget(id, "date", 1) == 1 && w !in 1..229)
            show(R.id.deco, s.widget(id, "deco", 1) == 1 && (h == 0 || h >= 140))
            show(R.id.time, !small)
            show(R.id.next, s.widget(id, "next", 1) == 1 && !small)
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
            c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC, at, pi)
        }
    }
}
