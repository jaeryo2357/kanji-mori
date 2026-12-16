package dev.kanjimori

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import android.util.Base64InputStream
import android.util.Base64
import androidx.compose.ui.res.stringResource as tr
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.delay

private val ink = Color(0xFF203D2E)
private val leaf = Color(0xFF305C40)
private val paper = Color(0xFFFFFAEF)
private val tea = Color(0xFF914317)

class MainActivity : ComponentActivity() {
    private var voice: TextToSpeech? = null
    private var ready = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val study = Study(this)
        voice = TextToSpeech(this) { status ->
            ready = status == TextToSpeech.SUCCESS &&
                (voice?.setLanguage(Locale.JAPAN) ?: -1) >= 0
        }
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = leaf, surface = paper, onSurface = ink)) {
                Surface(Modifier.fillMaxSize()) {
                    App(study) { word ->
                        if (!ready || voice?.speak(word, TextToSpeech.QUEUE_FLUSH, null, word) != TextToSpeech.SUCCESS)
                            Toast.makeText(this, R.string.tts_missing, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
    override fun onDestroy() {
        voice?.shutdown()
        super.onDestroy()
    }
}

@Composable private fun Action(label: Int, action: () -> Unit) {
    Button(onClick = action, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(20.dp)) {
        Text(tr(label), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable private fun Heading(text: String) {
    Text(text, fontSize = 26.sp, lineHeight = 34.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
}

@Composable private fun Reading(card: Card, speak: (String) -> Unit) {
    val kana = card.reading.map { if (it in 'ァ'..'ヶ') it - 96 else it }.joinToString("")
    val title = tr(if (card.kind == 1) R.string.on_read else R.string.kun_read)
    Column(Modifier.fillMaxWidth().background(Color(0xFFF5EDDA), RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text(title + "   " + card.reading + if (card.kind == 1) " ($kana)" else "", color = tea)
        Text(card.prompt + "  ·  " + card.answer + "  ·  " + card.gloss, fontSize = 19.sp, lineHeight = 28.sp)
        TextButton(onClick = { speak(card.answer) }) { Text(tr(R.string.listen, card.prompt)) }
    }
}

@Composable private fun Lesson(entry: Entry, speak: (String) -> Unit) {
    Text(entry.glyph, fontSize = 110.sp, lineHeight = 126.sp, fontFamily = FontFamily.Serif)
    Heading(entry.meaning)
    Text(tr(R.string.mnemonic), color = tea, fontWeight = FontWeight.Bold)
    Text(entry.hint, fontSize = 18.sp, lineHeight = 28.sp)
    entry.cards.drop(1).forEach { Reading(it, speak) }
}

@Composable private fun App(study: Study, speak: (String) -> Unit) {
    val resources = LocalContext.current.resources
    val forest = remember(resources) {
        Base64InputStream(resources.openRawResource(R.raw.forest), Base64.DEFAULT).use {
            requireNotNull(BitmapFactory.decodeStream(it)).asImageBitmap()
        }
    }
    var page by rememberSaveable { mutableStateOf("home") }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var queue by rememberSaveable { mutableStateOf("") }
    var retry by rememberSaveable { mutableStateOf("") }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var day by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    LaunchedEffect(page) {
        while (true) {
            day = LocalDate.now().toEpochDay()
            delay(15000)
        }
    }
    val entries = study.entries
    val cards = remember { entries.flatMap { it.cards }.associateBy { it.key } }
    val due = study.due(day)
    val fresh = study.fresh(day)
    val known = entries.count(study::learned)
    val current = cards[queue.take(2)]
    fun back() { page = if (page == "detail") "book" else "home" }
    fun advance() {
        revealed = false
        val next = cards[queue.take(2)]
        page = when {
            next == null -> "done"
            !study.seen(next.entry) -> "lesson"
            else -> "quiz"
        }
    }
    fun grade(ok: Boolean) {
        val c = current ?: return
        if (!revealed || queue.take(2) != c.key) return
        study.grade(c, ok)
        queue = queue.drop(2)
        if (!ok && c.key !in retry.chunked(2)) {
            retry += c.key
            queue += c.key
        }
        advance()
    }
    BackHandler(page != "home") { back() }
    Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        key(page, current?.key, revealed) {
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (page != "home") {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { back() }) { Text(tr(R.string.back)) }
                        Spacer(Modifier.weight(1f))
                        if (page == "lesson" || page == "quiz")
                            Text(tr(R.string.progress, queue.length / 2))
                    }
                }
                when (page) {
                    "home" -> {
                        Heading(tr(R.string.app_name))
                        Image(forest, null, Modifier.fillMaxWidth().aspectRatio(2f))
                        Heading(tr(R.string.today))
                        Text(tr(R.string.review, due.size) + "     " + tr(R.string.new_count, fresh.size), color = tea)
                        if (due.isEmpty() && fresh.isEmpty()) Text(tr(R.string.complete))
                        else Action(R.string.start) {
                            val newCards = (0..2).flatMap { i -> fresh.map { it.cards[i] } }
                            queue = (due + newCards).joinToString("") { it.key }
                            retry = ""
                            advance()
                        }
                        Text(tr(R.string.status, entries.count(study::seen), entries.size, known))
                        Row {
                            TextButton(onClick = { page = "book" }) { Text(tr(R.string.dictionary)) }
                            TextButton(onClick = { page = "forest" }) { Text(tr(R.string.forest)) }
                        }
                    }
                    "forest" -> {
                        Heading(tr(R.string.trees, known))
                        Image(forest, null, Modifier.fillMaxWidth().aspectRatio(2f))
                        Text(tr(R.string.note))
                        Text(entries.filter(study::learned).joinToString("  ") { it.glyph }
                            .ifEmpty { tr(R.string.empty) }, fontSize = 26.sp, lineHeight = 38.sp)
                    }
                    "book" -> {
                        Heading(tr(R.string.dictionary))
                        entries.forEachIndexed { index, e ->
                            Row(Modifier.fillMaxWidth().clickable { selected = index; page = "detail" }
                                .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(e.glyph, fontSize = 30.sp)
                                Text(e.meaning, Modifier.weight(1f).padding(horizontal = 12.dp))
                                Text(tr(when {
                                    study.learned(e) -> R.string.tree
                                    study.seen(e) -> R.string.seed
                                    else -> R.string.new_card
                                }), color = tea)
                            }
                            HorizontalDivider()
                        }
                    }
                    "detail" -> Lesson(entries[selected], speak)
                    "lesson" -> if (current != null) {
                        Lesson(current.entry, speak)
                        Action(R.string.check) { page = "quiz" }
                    }
                    "quiz" -> if (current != null) {
                        Heading(tr(if (current.kind == 0) R.string.meaning else R.string.read))
                        Text(current.prompt, fontSize = 54.sp, lineHeight = 70.sp, fontFamily = FontFamily.Serif)
                        if (!revealed) {
                            Text(tr(R.string.recall))
                            Action(R.string.reveal) { revealed = true }
                        } else {
                            if (current.kind == 0) {
                                Heading(current.answer)
                                Text(current.entry.hint)
                            } else Reading(current, speak)
                            Action(R.string.correct) { grade(true) }
                            OutlinedButton(onClick = { grade(false) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                Text(tr(R.string.again))
                            }
                        }
                    }
                    "done" -> {
                        Heading(tr(R.string.done))
                        Text(tr(if (due.isEmpty()) R.string.complete else R.string.retry))
                        Action(R.string.home) { back() }
                    }
                }
            }
        }
    }
}
