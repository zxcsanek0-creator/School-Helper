package com.qwelsy.school

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun Settings(store: Store, changed: () -> Unit) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    var fontError by remember { mutableStateOf(false) }
    var fontRev by remember { mutableIntStateOf(0) }
    fun font(name: String) { store.setFont(name); fontRev++; changed(); SchoolWidget.update(context) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = Fonts.add(context, uri)
            fontError = name == null
            if (name != null) font(name)
        }
    }
    Glass {
        val fonts = fontRev.let { Fonts.list(context) }
        val current = fontRev.let { store.font() }
        val ids = listOf("", "@block", "@mc", "@sans") + fonts
        Choice(tr("Шрифт", "Шрифт", "Font"), listOf(tr("Системний", "Системный", "System"), "TS Block", "Minecraft", "Liberation Sans") +
            fonts.map { it.substringBeforeLast('.') }, ids.indexOf(current)) { font(ids[it]) }
        listOf(Triple("bold", tr("Жирний", "Жирный", "Bold"), 1), Triple("italic", tr("Нахил", "Наклон", "Italic"), 0)).forEach { (key, title, def) ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Switch(fontRev.let { store.get(key, def) } == 1, { store.set(key, if (it) 1 else 0); fontRev++; changed(); SchoolWidget.update(context) })
                Text(title)
            }
        }
        var size by remember { mutableIntStateOf(store.get("fsize", 100)) }
        Text(tr("Розмір букв", "Размер букв", "Text size") + ": $size%")
        Slider(size.toFloat(), { size = it.toInt() }, valueRange = 80f..130f,
            onValueChangeFinished = { store.set("fsize", size); changed(); SchoolWidget.update(context) })
        Button({ picker.launch(arrayOf("*/*")) }) { Text(tr("Додати свій шрифт (TTF, OTF)", "Добавить свой шрифт (TTF, OTF)", "Add your font (TTF, OTF)")) }
        if (current in fonts) TextButton({ Fonts.delete(context, current); font("") }) { Text(tr("Видалити цей шрифт", "Удалить этот шрифт", "Delete this font")) }
        if (fontError) Text(tr("Не вдалося прочитати шрифт", "Не удалось прочитать шрифт", "Could not read the font"), color = MaterialTheme.colorScheme.error)
    }
    var rev by remember { mutableIntStateOf(0) }
    fun set(k: String, v: Int) { store.set(k, v); rev++; changed(); SchoolWidget.update(context) }
    var nav by remember { mutableIntStateOf(store.get("nav", 90)) }
    Glass {
        Text(tr("Розмір меню", "Размер меню", "Menu size") + ": $nav%")
        Slider(nav.toFloat(), { nav = it.toInt(); store.set("nav", nav); changed() }, valueRange = 70f..120f)
        key(rev) {
            Choice("Мова / Язык / Language", listOf("Українська", "Русский", "English"), store.get("lang")) { set("lang", it) }
            Choice(tr("Тема", "Тема", "Theme"), listOf(tr("Темна", "Тёмная", "Dark"), tr("Світла", "Светлая", "Light"), tr("Системна", "Системная", "System")), store.get("theme")) { set("theme", it) }
            Choice(tr("Акцент", "Акцент", "Accent"), ACCENT_NAMES, store.get("accent")) { set("accent", it) }
            Choice(tr("Сезон", "Сезон", "Season"), listOf(tr("Автоматично", "Автоматически", "Automatic"), tr("Зима", "Зима", "Winter"), tr("Весна", "Весна", "Spring"), tr("Літо", "Лето", "Summer"), tr("Осінь", "Осень", "Autumn"), tr("Без ефектів", "Без эффектов", "No effects")), store.get("season")) { set("season", it) }
            Text(tr("Анімації", "Анимации", "Animations"))
            Switch(store.get("anim", 1) == 1, { set("anim", if (it) 1 else 0) })
        }
    }
    Background(store)
    Faq()
    val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, SchoolWidget::class.java))
    Button({ context.startActivity(Intent(context, WidgetActivity::class.java)) }) { Text(tr("Спільне оформлення віджетів", "Общее оформление виджетов", "Style for all widgets")) }
    ids.forEachIndexed { n, id ->
        OutlinedButton({ context.startActivity(Intent(context, WidgetActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)) }) { Text(tr("Віджет ${n + 1}", "Виджет ${n + 1}", "Widget ${n + 1}")) }
    }
    OutlinedButton({ confirm = true }) { Text(tr("Скинути розклад уроків", "Сбросить расписание уроков", "Reset timetable")) }
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    if (BuildConfig.REPO.isNotEmpty()) Button({
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,
            android.net.Uri.parse("https://github.com/${BuildConfig.REPO}/releases/latest"))) }
    }) { Text(tr("Завантажити оновлення", "Скачать обновление", "Download update")) }
    Glass { Text("QSchool $version. " + tr("Працює без інтернету, не збирає даних.", "Работает без интернета, не собирает данные.", "Works offline and collects no data.")) }
    Glass {
        Text(tr("Знайшли баг або хочете запропонувати оновлення? Напишіть у Telegram @cujay", "Нашли баг или хотите предложить обновление? Пишите в Telegram @cujay", "Found a bug or have an idea for an update? Message @cujay on Telegram"))
        Button({
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/cujay"))) }
        }) { Text(tr("Написати в Telegram", "Написать в Telegram", "Message on Telegram")) }
    }
    Text("Fonts: TS Block © Steve Ferrera (non-commercial); Minecraft Rus + Eng by Romse_One, CC BY-SA 3.0 (Ukrainian letters added); Liberation Sans, OFL.", fontSize = 11.sp)
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text(tr("Видалити всі предмети з розкладу?", "Удалить все предметы из расписания?", "Remove all subjects from the timetable?")) },
        confirmButton = { TextButton({ store.reset(); confirm = false; SchoolWidget.update(context) }) { Text(tr("Видалити", "Удалить", "Delete")) } },
        dismissButton = { TextButton({ confirm = false }) { Text(tr("Скасувати", "Отмена", "Cancel")) } })
}

class WidgetActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        val store = Store(this)
        setContent {
            QTheme(store, 0) {
                Surface(Modifier.fillMaxSize()) { WidgetScreen(store, id) { finish() } }
            }
        }
    }
    override fun onPause() {
        super.onPause()
        SchoolWidget.update(this)
    }
}

@Composable
fun WidgetScreen(store: Store, id: Int, done: () -> Unit) {
    var rev by remember { mutableIntStateOf(0) }
    fun set(k: String, v: Int) { store.set("w${id}_$k", v); rev++ }
    Column(Modifier.systemBarsPadding().padding(16.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        Text(tr("Попередній перегляд", "Предпросмотр", "Preview"))
        AndroidView({ FrameLayout(it) }, Modifier.fillMaxWidth().aspectRatio(16f / 9f)) { box ->
            rev.let {
                box.removeAllViews()
                box.addView(SchoolWidget.build(box.context, id).apply(box.context, box))
            }
        }
        key(rev) {
            Choice(tr("Фон", "Фон", "Background"), listOf(tr("Чорно-фіолетовий", "Чёрно-фиолетовый", "Black-purple"), tr("Чорний", "Чёрный", "Black"), tr("Темне скло", "Тёмное стекло", "Dark glass"), tr("Синьо-фіолетовий", "Сине-фиолетовый", "Blue-purple"), tr("Світле скло", "Светлое стекло", "Light glass")), store.widget(id, "bg", 0)) { set("bg", it) }
            Choice(tr("Акцент", "Акцент", "Accent"), ACCENT_NAMES, store.widget(id, "accent", 0)) { set("accent", it) }
            Text(tr("Непрозорість фону: ${store.widget(id, "alpha", 100)}%", "Непрозрачность фона: ${store.widget(id, "alpha", 100)}%", "Background opacity: ${store.widget(id, "alpha", 100)}%"))
            Slider(store.widget(id, "alpha", 100).toFloat(), { set("alpha", it.toInt()) }, valueRange = 30f..100f)
            listOf("deco" to tr("Сезонні декорації", "Сезонные декорации", "Seasonal decorations"), "date" to tr("Дата", "Дата", "Date"), "next" to tr("Наступний урок", "Следующий урок", "Next lesson"), "bar" to tr("Індикатор прогресу", "Индикатор прогресса", "Progress bar")).forEach { (k, title) ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Switch(store.widget(id, k, 1) == 1, { set(k, if (it) 1 else 0) })
                    Text(title)
                }
            }
        }
        Button(done, Modifier.fillMaxWidth()) { Text(tr("Готово", "Готово", "Done")) }
    }
}
