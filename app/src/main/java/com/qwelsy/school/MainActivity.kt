package com.qwelsy.school

import android.animation.ValueAnimator
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { App(Store(this)) }
    }
    override fun onPause() {
        super.onPause()
        SchoolWidget.update(this)
    }
}

@Composable
fun QTheme(store: Store, rev: Int, content: @Composable () -> Unit) {
    val mode = remember(rev) { store.get("theme") }
    val accent = Color(remember(rev) { ACCENTS[store.get("accent")] })
    val dark = mode == 0 || (mode == 2 && isSystemInDarkTheme())
    val scheme = if (dark) darkColorScheme(primary = accent, secondaryContainer = accent.copy(.5f),
        background = Color(0xFF08060D), surface = Color(0xFF180D2B), onBackground = Color(0xFFF8F5FF))
    else lightColorScheme(primary = accent, secondaryContainer = accent.copy(.25f),
        background = Color(0xFFF8F5FF), surface = Color.White, onBackground = Color(0xFF180D2B))
    MaterialTheme(scheme, content = content)
}

@Composable
fun Glass(active: Boolean = false, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier.fillMaxWidth(),
          content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val size by animateFloatAsState(if (pressed) .96f else 1f, label = "press")
    val c = MaterialTheme.colorScheme
    val top = if (active) c.primary.copy(.45f) else c.surface.copy(.75f)
    var m = modifier.scale(size)
        .background(Brush.linearGradient(listOf(top, c.surface.copy(.35f))), shape)
        .border(if (active) 2.dp else 1.dp, c.primary.copy(if (active) .9f else .3f), shape)
    if (onClick != null) m = m.clickable(source, LocalIndication.current, onClick = onClick)
    Column(m.padding(16.dp), Arrangement.spacedBy(6.dp), content = content)
}

@Composable
fun Particles(kind: Int) {
    val t by rememberInfiniteTransition(label = "p").animateFloat(
        0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "y")
    Canvas(Modifier.fillMaxSize()) {
        val color = listOf(Color.White, Color(0xFFF9A8D4), Color(0xFFFCD34D), Color(0xFFFB923C))[kind - 1]
        for (i in 0 until 30) {
            val y = (i * .137f + t * (1 + i % 3)) % 1f
            val o = Offset((i * .618f % 1f) * size.width, (if (kind == 3) 1 - y else y) * size.height)
            val r = 3f + i % 5
            val tint = if (kind == 2 && i % 4 == 0) Color(0xFF86EFAC) else color
            if (kind == 1 || kind == 3) drawCircle(tint.copy(.35f), r, o)
            else rotate(t * 720 + i * 40, o) { drawOval(tint.copy(.4f), o, Size(r * 3, r * 1.6f)) }
        }
        if (kind == 1) for (k in 0..11) {
            val a = k * .15f
            val end = Offset(kotlin.math.cos(a) * (60 + k % 3 * 30), kotlin.math.sin(a) * (60 + k % 3 * 30))
            drawLine(Color(0x44BFDBFE), Offset.Zero, end, 2f)
        }
    }
}

@Composable
fun App(store: Store) {
    var tab by remember { mutableIntStateOf(0) }
    var rev by remember { mutableIntStateOf(0) }
    QTheme(store, rev) {
        val c = MaterialTheme.colorScheme
        val motion = remember(rev) { store.get("anim", 1) == 1 } && ValueAnimator.areAnimatorsEnabled()
        val kind = remember(rev) { season(store.get("season"), LocalDateTime.now().monthValue) }
        var shift = 0f
        if (motion) {
            val s by rememberInfiniteTransition(label = "bg").animateFloat(
                0f, 1f, infiniteRepeatable(tween(12000), RepeatMode.Reverse), label = "s")
            shift = s
        }
        val lang = remember(rev) { store.get("lang") }
        key(lang) { Box(Modifier.fillMaxSize().background(c.background).background(Brush.linearGradient(
            listOf(Color.Transparent, c.primary.copy(.25f), Color.Transparent),
            Offset(shift * 900, 0f), Offset(900f, 1800f + shift * 600)))) {
            if (motion && kind > 0) Particles(kind)
            Scaffold(containerColor = Color.Transparent, contentColor = c.onBackground, bottomBar = {
                NavigationBar(containerColor = c.surface.copy(.7f)) {
                    listOf(tr("Головна", "Главная", "Home"), tr("Розклад", "Расписание", "Timetable"), tr("Дзвінки", "Звонки", "Bells"), tr("Опції", "Опции", "Options")).forEachIndexed { i, title ->
                        NavigationBarItem(tab == i, { tab = i }, { Text(listOf("🏠", "📅", "🔔", "⚙️")[i]) }, label = { Text(title) })
                    }
                }
            }) { pad ->
                Crossfade(tab, animationSpec = tween(if (motion) 300 else 0), label = "tab") { t ->
                    Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
                        Arrangement.spacedBy(12.dp)) {
                        when (t) {
                            0 -> Home(store) { tab = 1 }
                            1 -> Schedule(store)
                            2 -> Bells(store)
                            else -> Settings(store) { rev++ }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun Home(store: Store, edit: () -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(500) } }
    val x = info(store.plan(), now)
    val sec = now.toLocalTime().toSecondOfDay()
    val primary = MaterialTheme.colorScheme.primary
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(androidx.compose.ui.res.painterResource(R.drawable.ic_icon), null, Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)))
        Text("QSchool", fontSize = 28.sp)
    }
    Text(dateText(now), color = primary)
    Text("%02d:%02d".format(now.hour, now.minute), fontSize = 56.sp,
        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
    Glass(active = true) {
        Text(x.head, color = primary)
        Text(x.name, fontSize = 28.sp, lineHeight = 32.sp)
        Text(x.time)
        x.to?.let { to ->
            val left = to * 60 - sec
            Text(tr("Залишилося %d:%02d", "Осталось %d:%02d", "%d:%02d left").format(left / 60, left % 60), fontSize = 24.sp)
            x.from?.let { from ->
                val passed = sec - from * 60
                LinearProgressIndicator({ passed / ((to - from) * 60f) }, Modifier.fillMaxWidth())
                Text(tr("Минуло: %d хв %d с", "Прошло: %d мин %d с", "Elapsed: %d min %d s").format(passed / 60, passed % 60))
            }
        }
        Text(x.next)
        if (x.state == State.NOT_CONFIGURED) Button(edit) { Text(tr("Заповнити розклад", "Заполнить расписание", "Fill in timetable")) }
    }
    val d = now.dayOfWeek.value - 1
    if (d < 5) (0..6).filter { store.subject(d, it).isNotBlank() }.forEach { i ->
        val past = sec >= store.end(i) * 60
        val name = store.subject(d, i)
        Glass(active = !past && sec >= store.start(i) * 60) {
            val color = MaterialTheme.colorScheme.onBackground.copy(if (past) .4f else 1f)
            Text("● ${i + 1}. $name", color = Color(store.color(name)).copy(if (past) .4f else 1f), fontSize = 18.sp)
            Text("${hm(store.start(i))} — ${hm(store.end(i))}", color = color)
        }
    }
}

@Composable
fun Choice(title: String, options: List<String>, selected: Int, pick: (Int) -> Unit) {
    Text(title)
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, n -> FilterChip(selected == i, { pick(i) }, { Text(n) }) }
    }
}

@Composable
fun Schedule(store: Store) {
    var view by remember { mutableIntStateOf(0) }
    var day by remember { mutableIntStateOf((LocalDateTime.now().dayOfWeek.value - 1).coerceAtMost(4) % 5) }
    var cell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var rev by remember { mutableIntStateOf(0) }
    Choice(tr("Вигляд", "Вид", "View"), listOf(tr("День", "День", "Day"), tr("Тиждень", "Неделя", "Week")), view) { view = it }
    if (view == 0) Choice(tr("День", "День", "Day"), DAYS, day) { day = it }
    key(rev, view, day) {
        @Composable
        fun Cell(d: Int, i: Int, modifier: Modifier) {
            val n = store.subject(d, i)
            Glass(onClick = { cell = d to i }, modifier = modifier) {
                Text("${i + 1}. ${n.ifBlank { "—" }}", maxLines = 2,
                    color = if (n.isBlank()) MaterialTheme.colorScheme.onBackground else Color(store.color(n)))
            }
        }
        if (view == 0) for (i in 0..6) Cell(day, i, Modifier.fillMaxWidth())
        else Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            for (d in 0..4) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(DAYS[d])
                for (i in 0..6) Cell(d, i, Modifier.size(150.dp, 80.dp))
            }
        }
    }
    cell?.let { (d, i) ->
        var name by remember { mutableStateOf(store.subject(d, i)) }
        var color by remember { mutableLongStateOf(store.color(name)) }
        fun save(value: String) {
            store.setSubject(d, i, value, color); cell = null; rev++
        }
        AlertDialog(onDismissRequest = { cell = null },
            title = { Text(tr("${DAYS[d]}, ${i + 1} урок", "${DAYS[d]}, ${i + 1} урок", "${DAYS[d]}, lesson ${i + 1}")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(tr("Предмет", "Предмет", "Subject")) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        COLORS.forEach { c ->
                            Box(Modifier.size(28.dp).background(Color(c), CircleShape)
                                .border(if (c == color) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .clickable { color = c })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                        store.subjects().forEach { s -> AssistChip({ name = s; color = store.color(s) }, { Text(s) }) }
                    }
                }
            },
            confirmButton = { TextButton({ save(name) }) { Text(tr("Зберегти", "Сохранить", "Save")) } },
            dismissButton = { TextButton({ save("") }) { Text(tr("Видалити", "Удалить", "Delete")) } })
    }
}

@Composable
fun Bells(store: Store) {
    val context = LocalContext.current
    var rev by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf("") }
    fun pick(current: Int, done: (Int) -> Boolean) {
        TimePickerDialog(context, { _, h, m ->
            error = if (done(h * 60 + m)) "" else tr("Некоректний час: кінець має бути після початку, а уроки не повинні накладатися. Спершу змініть сусідній урок.", "Неверное время: конец должен быть после начала, а уроки не должны пересекаться. Сначала измените соседний урок.", "Invalid time: the end must be after the start and lessons must not overlap. Change the neighbouring lesson first.")
            rev++
        }, current / 60, current % 60, true).show()
    }
    if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
    key(rev) {
        for (i in 0..6) Glass {
            val a = store.start(i)
            val b = store.end(i)
            Text(tr("${i + 1} урок", "${i + 1} урок", "Lesson ${i + 1}") + if (i < 6) tr(" · перерва після ${store.start(i + 1) - b} хв", " · перемена после ${store.start(i + 1) - b} мин", " · then a ${store.start(i + 1) - b} min break") else "")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ pick(a) { store.setBell(i, it, b) } }) { Text(tr("Початок ${hm(a)}", "Начало ${hm(a)}", "Start ${hm(a)}")) }
                Button({ pick(b) { store.setBell(i, a, it) } }) { Text(tr("Кінець ${hm(b)}", "Конец ${hm(b)}", "End ${hm(b)}")) }
            }
        }
    }
}
