package dev.kanjimori

import androidx.compose.foundation.*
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

private data class PitchUi(val book: PitchBook?, val enabled: Boolean, val change: (Boolean) -> Unit)
private val LocalPitch = compositionLocalOf { PitchUi(null, true, {}) }

@Composable
fun PitchScope(rawId: Int, content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val prefs = remember { context.getSharedPreferences("appearance",0) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("pitch", true)) }
    val book by produceState<PitchBook?>(null, rawId) {
        value = withContext(Dispatchers.IO) {
            context.resources.openRawResource(rawId).bufferedReader().use { PitchBook(it.readText()) }
        }
    }
    val ui = remember(enabled,book) { PitchUi(book,enabled) {
        enabled = it
        prefs.edit().putBoolean("pitch",it).apply()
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

@Composable
fun PitchExample(word: Word, modifier: Modifier = Modifier) {
    val ui = LocalPitch.current
    val pitch = ui.book?.get(word)
    if (!ui.enabled || pitch == null) {
        Label(word.label,15,modifier=modifier)
        return
    }
    var index by rememberSaveable(word.text, word.reading) { mutableIntStateOf(0) }
    var showGa by rememberSaveable(word.text, word.reading) { mutableStateOf(false) }
    val drop = pitch.drops.getOrElse(index) { pitch.drops.first() }
    Column(modifier.testTag("pitch-" + word.text),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Label(word.text + "  ·  " + word.gloss,16,bold=true)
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
    }
}

@Composable
fun PitchSettings() {
    val ui = LocalPitch.current
    var show by rememberSaveable { mutableStateOf(false) }
    Panel {
        Line {
            Label("발음 높낮이 표시",17,bold=true,modifier=Modifier.weight(1f))
            Switch(ui.enabled,ui.change,Modifier.semantics { contentDescription="발음 높낮이 표시" })
        }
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
