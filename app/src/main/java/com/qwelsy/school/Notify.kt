package com.qwelsy.school

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDateTime
import java.time.ZoneId

private data class Event(val at: Long, val until: Long, val start: Boolean, val name: String, val next: String = "")

/** Нагадування за 5 хвилин до початку та кінця уроку. Завжди запланований лише наступний будильник. */
class Reminder : BroadcastReceiver() {
    override fun onReceive(c: Context, intent: Intent) {
        val store = Store(c)
        val at = intent.getLongExtra("at", 0)
        val left = (intent.getLongExtra("until", 0) - System.currentTimeMillis() + 59_999) / 60_000
        if (store.get("notify") == 1 && at > 0 && left > 0) show(c, intent.getBooleanExtra("start", true), intent.getStringExtra("name") ?: "", intent.getStringExtra("next") ?: "", left)
        schedule(c, at)
    }

    private fun show(c: Context, start: Boolean, name: String, next: String, left: Long) {
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("lessons", tr("Уроки", "Уроки", "Lessons"), NotificationManager.IMPORTANCE_HIGH))
        val title = if (start) tr("Через $left хв урок", "Через $left мин урок", "Lesson starts in $left min")
            else tr("Через $left хв урок закінчиться", "Через $left мин урок кончится", "Lesson ends in $left min")
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(1, Notification.Builder(c, "lessons").setSmallIcon(R.drawable.nav_bell)
            .setContentTitle(title).setContentText(if (next.isEmpty()) name else "$name. $next")
            .setStyle(Notification.BigTextStyle().bigText(if (next.isEmpty()) name else "$name\n$next")).setContentIntent(open).setAutoCancel(true).build())
    }

    companion object {
        private fun events(plan: Plan): List<Event> {
            val today = LocalDateTime.now().toLocalDate()
            return (0..7).flatMap { shift ->
                val date = today.plusDays(shift.toLong())
                val d = date.dayOfWeek.value - 1
                if (d > 4) return@flatMap emptyList<Event>()
                fun millis(min: Int) = date.atStartOfDay().plusMinutes(min.toLong()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                var prevEnd = 0
                val lessons = plan.lessons(d)
                lessons.flatMap { i ->
                    val (a, b) = plan.bells[i]
                    val name = plan.names[d][i]
                    val list = mutableListOf(Event(millis(maxOf(a - 5, prevEnd)), millis(a), true, name))
                    val n = lessons.firstOrNull { it > i }
                    val next = if (n == null) tr("Це останній урок", "Это последний урок", "This is the last lesson")
                        else tr("Наступний урок о ${hm(plan.bells[n].first)}: ${plan.names[d][n]}", "Следующий урок в ${hm(plan.bells[n].first)}: ${plan.names[d][n]}", "Next lesson at ${hm(plan.bells[n].first)}: ${plan.names[d][n]}")
                    if (b - a > 5) list += Event(millis(b - 5), millis(b), false, name, next)
                    prevEnd = b
                    list
                }
            }.sortedBy { it.at }
        }

        fun schedule(c: Context, after: Long = 0) {
            val alarms = c.getSystemService(AlarmManager::class.java)
            val base = Intent(c, Reminder::class.java)
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            alarms.cancel(PendingIntent.getBroadcast(c, 2, base, flags))
            val store = Store(c)
            if (store.get("notify") != 1) return
            val min = maxOf(after, System.currentTimeMillis())
            val e = events(store.plan()).firstOrNull { it.at > min } ?: return
            val pi = PendingIntent.getBroadcast(c, 2, Intent(base).putExtra("at", e.at).putExtra("until", e.until)
                .putExtra("start", e.start).putExtra("name", e.name).putExtra("next", e.next), flags)
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, e.at, pi)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, e.at, pi)
        }
    }
}

@Composable
fun Background(store: Store) {
    val c = LocalContext.current
    var on by remember { mutableStateOf(store.get("notify") == 1) }
    var denied by remember { mutableStateOf(false) }
    fun enable(value: Boolean) { on = value; store.set("notify", if (value) 1 else 0); Reminder.schedule(c) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> denied = !ok; enable(ok) }
    fun details() = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))
    fun open(intent: Intent) {
        runCatching { c.startActivity(intent) }.onFailure { runCatching { c.startActivity(details()) } }
    }
    Glass {
        Text(tr("Сповіщення за 5 хвилин", "Уведомления за 5 минут", "Notify 5 minutes before"))
        Switch(on, { value ->
            if (value && Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            else enable(value)
        })
        if (denied) TextButton({ open(details()) }) { Text(tr("Дозвольте сповіщення в налаштуваннях", "Разрешите уведомления в настройках", "Allow notifications in settings")) }
        Text(tr("Щоб віджет і сповіщення не запізнювались:", "Чтобы виджет и уведомления не опаздывали:", "To keep the widget and alerts on time:"))
        Button({ open(Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))) }) {
            Text(tr("Увімкнути автозапуск", "Включить автозапуск", "Enable autostart"))
        }
        Button({ open(Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"))
            .putExtra("package_name", c.packageName).putExtra("package_label", "QSchool")) }) {
            Text(tr("Батарея: без обмежень", "Батарея: без ограничений", "Battery: no restrictions"))
        }
    }
}

@Composable
fun Faq() {
    var opened by remember { mutableIntStateOf(-1) }
    val items = listOf(
        tr("Для чого цей застосунок?", "Для чего это приложение?", "What is this app for?") to
            tr("QSchool показує розклад уроків, час до дзвінка, віджет і нагадування. Працює без інтернету.",
                "QSchool показывает расписание уроков, время до звонка, виджет и напоминания. Работает без интернета.",
                "QSchool shows your timetable, time until the bell, a widget and reminders. It works offline."),
        tr("Як користуватися?", "Как пользоваться?", "How do I use it?") to
            tr("1. У «Розклад» додайте предмети.\n2. У «Дзвінки» введіть час уроків.\n3. Додайте віджет на головний екран телефону.\n4. В «Опції» увімкніть сповіщення та автозапуск.",
                "1. В «Расписание» добавьте предметы.\n2. В «Звонки» введите время уроков.\n3. Добавьте виджет на главный экран телефона.\n4. В «Опции» включите уведомления и автозапуск.",
                "1. Add subjects in the timetable tab.\n2. Enter lesson times in the bells tab.\n3. Add the widget to your home screen.\n4. Turn on notifications and autostart in options."),
        tr("Знайшли баг? Куди писати?", "Нашли баг? Куда писать?", "Found a bug? Where to write?") to
            tr("Напишіть у Telegram @cujay. Додайте скріншот і опишіть, що сталося.",
                "Напишите в Telegram @cujay. Приложите скриншот и опишите, что случилось.",
                "Message @cujay on Telegram. Attach a screenshot and describe what happened.")
    )
    Text(tr("Часті запитання", "Частые вопросы", "FAQ"))
    items.forEachIndexed { i, (question, answer) ->
        Glass(onClick = { opened = if (opened == i) -1 else i }) {
            Text(question)
            if (opened == i) Text(answer)
        }
    }
}
