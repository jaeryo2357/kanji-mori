package dev.kanjimori

import androidx.compose.foundation.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.res.stringResource
import dev.kanjimori.designsystem.R
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A contracted sound occupies one beat. Small tsu, nasal n and long vowels keep a beat.
fun morae(reading: String): List<String> = buildList {
    reading.forEach { c ->
        if (c in "ゃゅょぁぃぅぇぉゎ" && isNotEmpty()) this[lastIndex] = last() + c
        else add(c.toString())
    }
}

data class Pitch(val beats: List<String>, val noun: Boolean, val drops: List<Int>) {
    // Accent 0 has no drop. A final drop becomes audible on the following particle.
    fun heights(drop: Int, particle: Boolean): List<Boolean> =
        List(beats.size + if (particle && noun) 1 else 0) { i ->
            when (drop) {
                0 -> i > 0
                1 -> i == 0
                else -> i in 1 until drop
            }
        }
}

class PitchBook(raw: String) {
    val license = raw.substringBefore("\n---\n")
    private val words = raw.substringAfter("\n---\n").lineSequence().filter { it.isNotBlank() }.associate {
        val (word, kana, pos, patterns) = it.split('|')
        val pitch = Pitch(morae(kana), pos == "N", patterns.split(',').map(String::toInt))
        require(pitch.drops.all { n -> n in 0..pitch.beats.size })
        (word to kana) to pitch
    }
    operator fun get(word: Word) = words[word.text to word.reading]
}

private enum class DisplayMode(val title: String) {
    ON_DEMAND("필요할 때"), ALWAYS("항상"), OFF("끄기")
}

private data class PitchUi(val book: PitchBook?, val mode: DisplayMode, val change: (DisplayMode) -> Unit)
private val LocalPitch = compositionLocalOf { PitchUi(null, DisplayMode.ON_DEMAND, {}) }

@Composable
fun PitchScope(rawId: Int, content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val prefs = remember { context.getSharedPreferences("appearance",0) }
    var mode by remember {
        val saved = prefs.getString("pitchMode", null)
        val fallback = if (prefs.getBoolean("pitch", true)) DisplayMode.ON_DEMAND else DisplayMode.OFF
        mutableStateOf(DisplayMode.entries.firstOrNull { it.name == saved } ?: fallback)
    }
    val book by produceState<PitchBook?>(null, rawId) {
        value = withContext(Dispatchers.IO) {
            context.resources.openRawResource(rawId).bufferedReader().use { PitchBook(it.readText()) }
        }
    }
    val ui = remember(mode,book) { PitchUi(book,mode) {
        mode = it
        prefs.edit().putString("pitchMode",it.name).apply()
    } }
    CompositionLocalProvider(LocalPitch provides ui, content = content)
}

@Composable
private fun Contour(pitch: Pitch, drop: Int, withGa: Boolean) {
    val high = pitch.heights(drop,withGa)
    val labels = pitch.beats + if (high.size > pitch.beats.size) listOf("が") else emptyList()
    val blue = Blue
    val amber = if (Fog.luminance() < .5f) Color(0xFFFFCE80) else Color(0xFF994C03)
    val description = labels.zip(high).joinToString(", ") { (kana, up) -> kana + if (up) " 높음" else " 낮음" }
    val fontScale = LocalDensity.current.fontScale
    Row(Modifier.horizontalScroll(rememberScrollState()).clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically) {
        labels.forEachIndexed { i, kana ->
            val color = if (i == pitch.beats.size) amber else blue
            val width = ((if (kana.length > 1) 43 else 28) * fontScale.coerceAtLeast(1f)).dp
            Column(Modifier.width(width), horizontalAlignment = center) {
                Canvas(fill.height(23.dp)) {
                    val top = 4.dp.toPx()
                    val low = size.height - top
                    val y = if (high[i]) top else low
                    val pen = 2.dp.toPx()
                    val end = if (i == high.lastIndex) size.width * .86f else size.width
                    drawLine(blue, Offset(if(i==0) size.width*.14f else 0f,y),Offset(end,y),pen)
                    if (i > 0 && high[i-1] != high[i]) drawLine(blue,Offset(0f,top),Offset(0f,low),pen)
                    drawCircle(color,3.6.dp.toPx(),Offset(size.width/2,y))
                }
                Label(kana,17,if (i == pitch.beats.size) amber else Ink,true,jp=true)
            }
        }
    }
}

private object AboveWord : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
        layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val left = anchorBounds.center.x - popupContentSize.width / 2
        val top = anchorBounds.top - popupContentSize.height
        return IntOffset(left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            if (top >= 0) top else anchorBounds.bottom)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PitchExample(word: Word, speak: (String) -> Unit, modifier: Modifier = Modifier) {
    val ui = LocalPitch.current
    val pitch = ui.book?.get(word)?.takeUnless { ui.mode == DisplayMode.OFF }
    Column(modifier) {
        Row(fill.clip(round(14)).background(Blue.copy(alpha = .07f)),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (pitch == null) WordTitle(word)
                else PitchLink(word,pitch,speak)
            }
            IconButton({ speak(word.reading) }) {
                Icon(Icons.Default.PlayArrow, word.text + " " + stringResource(R.string.listen), tint=Blue)
            }
        }
        if (pitch != null && ui.mode == DisplayMode.ALWAYS) PitchChart(word,pitch,false)
    }
}

@Composable
private fun WordTitle(word: Word, modifier: Modifier = Modifier) {
    Column(modifier.padding(start=12.dp,top=8.dp,bottom=8.dp)) {
        Label(word.text,17,Ink,true,jp=true)
        Label(listOf(word.reading,word.gloss).filter { it.isNotBlank() }.joinToString(" · "),14,Gray)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun PitchLink(word: Word, pitch: Pitch, speak: (String) -> Unit) {
    var details by rememberSaveable(word.text, word.reading) { mutableStateOf(false) }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    var preview by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) { if (!pressed) preview = false }
    Box {
        Row(fill.heightIn(min = 48.dp).clip(round(12))
            .background(if (pressed) Sky else Color.Transparent)
            .testTag("word-" + word.text)
            .combinedClickable(interactionSource = interactions, indication = LocalIndication.current,
                role = Role.Button, onClickLabel = "발음 상세 보기",
                onLongClickLabel = "높낮이 미리보기", onLongClick = {
                    if (pressed) preview = true else details = true
                }, onClick = { details = true })
            .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            WordTitle(word, Modifier.weight(1f))
            val tint = Blue
            Canvas(Modifier.size(16.dp)) {
                val mid = Offset(size.width * .66f, center.y)
                drawLine(tint, Offset(size.width*.36f,size.height*.2f),mid,2.dp.toPx())
                drawLine(tint, mid, Offset(size.width*.36f,size.height*.8f),2.dp.toPx())
            }
        }
        if (preview && pressed) Popup(popupPositionProvider = AboveWord) {
            Surface(Modifier.testTag("pitch-preview").padding(8.dp),
                shape = round(16), color = CardSurface, shadowElevation = 6.dp) {
                Box(Modifier.padding(14.dp)) { Contour(pitch, pitch.drops.first(), false) }
            }
        }
    }
    if (details) ModalBottomSheet(onDismissRequest = { details = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardSurface) {
        Column(fill.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
            .padding(bottom = 24.dp), verticalArrangement = gap) {
            Line {
                Column(Modifier.weight(1f)) {
                    Label(word.text,30,bold=true,jp=true)
                    if (word.gloss.isNotBlank()) Label(word.gloss,16,Gray)
                }
                FilledTonalButton({ speak(word.reading) }) { Text("발음 듣기") }
            }
            Panel(Fog) { PitchChart(word,pitch,true) }
            Label("점 하나가 한 박자예요. 선을 따라 높게 또는 낮게 읽어 보세요.",14,Gray)
            TextButton({ details = false },Modifier.align(Alignment.End)) { Text("닫기") }
        }
    }
}

@Composable
private fun PitchChart(word: Word, pitch: Pitch, explain: Boolean) {
    var index by rememberSaveable(word.text, word.reading) { mutableIntStateOf(0) }
    var showGa by rememberSaveable(word.text, word.reading) { mutableStateOf(false) }
    val drop = pitch.drops.getOrElse(index) { pitch.drops.first() }
    Column(fill.testTag("pitch-" + word.text),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Contour(pitch,drop,showGa)
        Row(fill.horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically) {
            val type = when (drop) {
                0 -> "평판형"
                1 -> "두고형"
                pitch.beats.size -> "미고형"
                else -> "중고형"
            }
            Label("$type $drop",13,Gray,true)
            if (pitch.noun) TextButton({ showGa = !showGa }) {
                Text(if (showGa) "단어만" else "+ が",fontSize=14.sp)
            }
            if (pitch.drops.size > 1) TextButton({ index=(index+1)%pitch.drops.size }) {
                Text("다른 높이 ${index+1}/${pitch.drops.size}",fontSize=13.sp)
            }
        }
        if (explain) Label(when {
            drop == 0 -> "첫 박자 뒤로 높이가 내려가지 않아요."
            drop == pitch.beats.size && pitch.noun -> "마지막 박자 뒤에서 낮아져요. が를 붙여 확인해 보세요."
            else -> "${drop}번째 박자 뒤에서 낮아져요."
        },15)
    }
}

@Composable
fun PitchSettings() {
    val ui = LocalPitch.current
    var show by rememberSaveable { mutableStateOf(false) }
    Panel {
        Label("발음 높낮이 표시",17,bold=true)
        SingleChoiceSegmentedButtonRow(fill) {
            DisplayMode.entries.forEachIndexed { i, option ->
                SegmentedButton(selected=option == ui.mode,onClick={ ui.change(option) },
                    icon = {}, shape=SegmentedButtonDefaults.itemShape(i,DisplayMode.entries.size)) {
                    Text(option.title, fontSize=13.sp)
                }
            }
        }
        if (ui.mode != DisplayMode.OFF)
            Label("화살표가 있는 단어를 누르면 발음이 열려요. 꾹 누르면 잠깐 볼 수 있어요.",14,Gray)
        Label("사전에서 확인한 예시 단어에만 선을 그려요. 듣기 버튼의 기기 음성은 선과 다를 수 있어요.",14,Gray)
        TextButton({show=true},enabled=ui.book!=null) { Text("はし로 높낮이 비교하기") }
    }
    if (show) ui.book?.let { book -> PitchHelp(book) { show=false } }
}

@Composable
private fun PitchHelp(book: PitchBook, close: () -> Unit) {
    var ga by rememberSaveable { mutableStateOf(true) }
    var license by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest=close, title={ Text("같은 はし, 다른 높낮이") },
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=gap) {
                Label(if(ga) "다리는 が에서 낮아지고, 끝은 높은 채로 이어져요." else
                    "다리와 끝은 단어만 읽으면 둘 다 낮게 시작해 높게 끝나요.",15)
                SingleChoiceSegmentedButtonRow(fill) {
                    listOf("단어만","조사 が").forEachIndexed { i, title ->
                        SegmentedButton(selected=ga == (i==1),onClick={ga=i==1},shape=SegmentedButtonDefaults.itemShape(i,2)) { Text(title) }
                    }
                }
                listOf("箸" to "젓가락", "橋" to "다리", "端" to "끝").forEach { (g,meaning) ->
                    val pitch = book[Word(g,"はし",meaning)] ?: return@forEach
                    Row(fill.background(Fog,round(16)).padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f),horizontalAlignment=center) {
                            Label(g,30,bold=true,jp=true)
                            Label(meaning,13,Gray)
                        }
                        Box(Modifier.weight(1.5f),contentAlignment=Alignment.Center) {
                            Contour(pitch,pitch.drops.first(),ga)
                        }
                    }
                }
                Label("점 하나는 한 박자예요. 숫자는 몇 번째 박자 뒤에 낮아지는지 나타내요. 0은 내려가지 않아요. 도쿄식 단어 악센트로, 지역이나 문장에 따라 달라질 수 있어요.",14,Gray)
                TextButton({license=!license}) { Text("UniDic 2.1.2 · BSD 라이선스") }
                if(license) Label(book.license,13,Gray)
            }
        },confirmButton={ TextButton(close) { Text("닫기") } })
}
