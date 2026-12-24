package com.qwelsy.school

import android.animation.ValueAnimator
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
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
        Reminder.schedule(this)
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
    val context = LocalContext.current
    val face = remember(rev) { Fonts.load(context, store.font()) }
    val family = if (face == null) FontFamily.Default else FontFamily(face)
    val style = remember(rev) { store.style() }
    val size = remember(rev) { store.get("fsize", 100) / 100f }
    val t = Typography()
    val type = t.copy(bodyLarge = t.bodyLarge.copy(fontFamily = family), bodyMedium = t.bodyMedium.copy(fontFamily = family),
        bodySmall = t.bodySmall.copy(fontFamily = family), labelLarge = t.labelLarge.copy(fontFamily = family),
        labelMedium = t.labelMedium.copy(fontFamily = family), titleLarge = t.titleLarge.copy(fontFamily = family),
        headlineSmall = t.headlineSmall.copy(fontFamily = family))
    fun TextStyle.styled() = copy(fontWeight = if (style % 2 == 1) FontWeight.Bold else fontWeight,
        fontStyle = if (style >= 2) FontStyle.Italic else FontStyle.Normal)
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * size)) {
        MaterialTheme(scheme, typography = type.copy(bodyLarge = type.bodyLarge.styled(), bodyMedium = type.bodyMedium.styled(),
            bodySmall = type.bodySmall.styled(), labelLarge = type.labelLarge.styled(), labelMedium = type.labelMedium.styled(),
            titleLarge = type.titleLarge.styled(), headlineSmall = type.headlineSmall.styled()), content = content)
    }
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
    var m = modifier.appear(0).scale(size).animateContentSize()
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
            CompositionLocalProvider(LocalMotion provides motion) {
            Scaffold(containerColor = Color.Transparent, contentColor = c.onBackground, bottomBar = {
                BottomBar(tab, rev.let { store.get("nav", 90) } / 100f, motion) { tab = it }
            }) { pad ->
                AnimatedContent(tab, label = "tab", transitionSpec = {
                    val ms = if (motion) 380 else 0
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(ms)) { it / 4 * dir } + fadeIn(tween(ms))) togetherWith
                        (slideOutHorizontally(tween(ms)) { -it / 4 * dir } + fadeOut(tween(ms / 2)))
                }) { t ->
                    Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
                        Arrangement.spacedBy(12.dp)) {
                        when (t) {
                            0 -> Home(store) { tab = if (store.subjects().isEmpty()) 1 else 2 }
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
                val shown by animateFloatAsState(passed / ((to - from) * 60f), tween(700), label = "bar")
                LinearProgressIndicator({ shown }, Modifier.fillMaxWidth())
                Text(tr("Минуло: %d хв %d с", "Прошло: %d мин %d с", "Elapsed: %d min %d s").format(passed / 60, passed % 60))
            }
        }
        Text(x.next)
        if (x.state == State.NOT_CONFIGURED) Button(edit) { Text(tr("Заповнити розклад", "Заполнить расписание", "Fill in timetable")) }
    }
    val d = now.dayOfWeek.value - 1
    if (d < 5) (0..6).filter { store.subject(d, it).isNotBlank() }.forEach { i ->
        val past = store.end(i) >= 0 && sec >= store.end(i) * 60
        val name = store.subject(d, i)
        Glass(active = !past && store.start(i) >= 0 && store.end(i) >= 0 && sec >= store.start(i) * 60) {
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
    var cell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var rev by remember { mutableIntStateOf(0) }
    val short = listOf(tr("Пн", "Пн", "Mon"), tr("Вт", "Вт", "Tue"), tr("Ср", "Ср", "Wed"), tr("Чт", "Чт", "Thu"), tr("Пт", "Пт", "Fri"))
    val c = MaterialTheme.colorScheme
    key(rev) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = (maxWidth.value - 16) / 5 - 6
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (d in 0..4) Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    Text(short[d], color = c.primary)
                    for (i in 0..6) {
                        val n = store.subject(d, i)
                        val longest = n.split(" ", "-").maxOf { it.length }.coerceAtLeast(1)
                        val font = with(LocalDensity.current) { (width / (longest * if (store.font() == "@block" || store.font() == "@mc") .82f else .62f)).coerceIn(6f, 12f).dp.toSp() }
                        val shape = RoundedCornerShape(12.dp)
                        Column(Modifier.fillMaxWidth().height(68.dp).appear((d + i) * 35)
                            .background(c.surface.copy(.75f), shape)
                            .border(1.dp, if (n.isBlank()) c.primary.copy(.25f) else Color(store.color(n)), shape)
                            .clickable { cell = d to i }.padding(3.dp),
                            Arrangement.Center, Alignment.CenterHorizontally) {
                            Text("${i + 1}", fontSize = 10.sp, color = c.primary)
                            if (n.isNotBlank()) Text(n, fontSize = font, lineHeight = font * 1.15f, textAlign = TextAlign.Center, maxLines = 3)
                        }
                    }
                }
            }
        }
    }
    cell?.let { (d, i) ->
        var name by remember { mutableStateOf(store.subject(d, i)) }
        var color by remember { mutableLongStateOf(store.color(name)) }
        fun save(value: String) {
            val same = suggest(value, store.known()).firstOrNull { norm(it) == norm(value) }
            store.setSubject(d, i, same ?: value, color); cell = null; rev++
        }
        AlertDialog(onDismissRequest = { cell = null },
            title = { Text("${DAYS[d]}, ${i + 1}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(tr("Предмет", "Предмет", "Subject")) }, singleLine = true)
                    suggest(name, store.known()).filter { it != name }.forEach { s ->
                        SuggestionChip({ name = s; color = store.color(s) }, { Text(s) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        COLORS.forEach { v ->
                            Box(Modifier.size(28.dp).background(Color(v), CircleShape)
                                .border(if (v == color) 3.dp else 0.dp, c.onSurface, CircleShape).clickable { color = v })
                        }
                    }
                }
            },
            confirmButton = { TextButton({ save(name) }) { Text(tr("Зберегти", "Сохранить", "Save")) } },
            dismissButton = { TextButton({ save("") }) { Text(tr("Видалити", "Удалить", "Delete")) } })
    }
}

@Composable
fun TimeField(label: String, value: Int, modifier: Modifier, save: (Int?) -> Boolean) {
    var field by remember { mutableStateOf(TextFieldValue(if (value < 0) "" else hm(value))) }
    var bad by remember { mutableStateOf(false) }
    OutlinedTextField(field, {
        val digits = it.text.filter(Char::isDigit).take(4)
        val text = if (digits.length > 2) digits.take(2) + ":" + digits.drop(2) else digits
        val changed = text != field.text
        field = TextFieldValue(text, TextRange(text.length))
        if (changed) {
            if (digits.length < 4) {
                save(null); bad = false
            } else {
                val h = digits.take(2).toInt()
                val m = digits.drop(2).toInt()
                val valid = h < 24 && m < 60
                bad = !save(if (valid) h * 60 + m else null) || !valid
            }
        }
    }, modifier, label = { Text(label) }, placeholder = { Text("0830") }, singleLine = true, isError = bad,
        supportingText = { if (bad) Text(tr("Невірний час", "Неверное время", "Invalid time")) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
fun Bells(store: Store) {
    var rev by remember { mutableIntStateOf(0) }
    Text(tr("Введіть 4 цифри, наприклад 0830. Уроки не повинні накладатися.",
        "Введите 4 цифры, например 0830. Уроки не должны пересекаться.",
        "Type 4 digits, e.g. 0830. Lessons must not overlap."))
    for (i in 0..6) Glass {
        val pause = rev.let { if (i < 6 && store.end(i) >= 0 && store.start(i + 1) >= 0) store.start(i + 1) - store.end(i) else null }
        Text(tr("Урок", "Урок", "Lesson") + " ${i + 1}" +
            (if (pause == null) "" else " · " + tr("перерва", "перемена", "break") + " $pause " + tr("хв", "мин", "min")))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeField(tr("Початок", "Начало", "Start"), store.start(i), Modifier.weight(1f)) { v -> store.setBell(i, true, v).also { rev++ } }
            TimeField(tr("Кінець", "Конец", "End"), store.end(i), Modifier.weight(1f)) { v -> store.setBell(i, false, v).also { rev++ } }
        }
    }
}

val LocalMotion = compositionLocalOf { true }

@Composable
fun Modifier.appear(delayMs: Int): Modifier {
    val motion = LocalMotion.current
    val a = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(450, delayMs, FastOutSlowInEasing)) }
    return graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 40f }
}

@Composable
fun BottomBar(tab: Int, k: Float, motion: Boolean, pick: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    val icons = listOf(R.drawable.nav_home, R.drawable.nav_week, R.drawable.nav_bell, R.drawable.nav_opts)
    val titles = listOf(tr("Головна", "Главная", "Home"), tr("Розклад", "Расписание", "Timetable"),
        tr("Дзвінки", "Звонки", "Bells"), tr("Опції", "Опции", "Options"))
    Row(Modifier.fillMaxWidth().background(c.surface.copy(.85f)).navigationBarsPadding().padding(vertical = (6 * k).dp)) {
        titles.forEachIndexed { i, title ->
            val on = tab == i
            val pill by animateColorAsState(if (on) c.primary.copy(.4f) else Color.Transparent, tween(if (motion) 300 else 0), label = "pill")
            val zoom by animateFloatAsState(if (on && motion) 1.12f else 1f, spring(dampingRatio = .45f), label = "zoom")
            Column(Modifier.weight(1f).clickable(remember { MutableInteractionSource() }, null) { pick(i) },
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.background(pill, CircleShape).padding(horizontal = (16 * k).dp, vertical = (4 * k).dp)) {
                    Icon(androidx.compose.ui.res.painterResource(icons[i]), title, Modifier.size((24 * k).dp).scale(zoom))
                }
                Text(title, fontSize = (12 * k).sp, lineHeight = (15 * k).sp, maxLines = 1)
            }
        }
    }
}
