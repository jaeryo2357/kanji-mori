package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kanjimori.designsystem.R

private val dayColors = lightColorScheme(
    primary = Color(0xFF315CE8), onPrimary = Color.White,
    primaryContainer = Color(0xFFEAF0FF), onPrimaryContainer = Color(0xFF163680),
    background = Color(0xFFF5F7FB), onBackground = Color(0xFF20283B),
    surface = Color.White, onSurface = Color(0xFF20283B),
    onSurfaceVariant = Color(0xFF59667D), outlineVariant = Color(0xFFD8E0EE),
    secondaryContainer = Color(0xFFF1EDFF), onSecondaryContainer = Color(0xFF6140BE),
    tertiary = Color(0xFF087451), tertiaryContainer = Color(0xFFE8F9F1),
    error = Color(0xFFAC303E), errorContainer = Color(0xFFFFEFEF)
)
private val nightColors = darkColorScheme(
    primary = Color(0xFFA9C4FF), onPrimary = Color(0xFF102960),
    primaryContainer = Color(0xFF233A62), onPrimaryContainer = Color(0xFFDBE7FF),
    background = Color(0xFF0E1420), onBackground = Color(0xFFEDF2FF),
    surface = Color(0xFF192232), onSurface = Color(0xFFEDF2FF),
    surfaceVariant = Color(0xFF263249), onSurfaceVariant = Color(0xFFBEC9DE),
    surfaceContainer = Color(0xFF1A2436), surfaceContainerHigh = Color(0xFF232F43),
    surfaceContainerHighest = Color(0xFF2D3B52), outline = Color(0xFF91A1BC),
    outlineVariant = Color(0xFF43516A), secondary = Color(0xFFCAB9FF),
    secondaryContainer = Color(0xFF392D59), onSecondaryContainer = Color(0xFFDFD3FF),
    tertiary = Color(0xFF82E4B7), tertiaryContainer = Color(0xFF123D33),
    error = Color(0xFFFFACB2), errorContainer = Color(0xFF4C252F)
)

@Composable
fun KanjiTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) nightColors else dayColors) {
        Surface(Modifier.fillMaxSize(), color = Fog, content = content)
    }
}

val Blue @Composable get() = MaterialTheme.colorScheme.primary
val Ink @Composable get() = MaterialTheme.colorScheme.onSurface
val Gray @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val CardSurface @Composable get() = MaterialTheme.colorScheme.surface
val Fog @Composable get() = MaterialTheme.colorScheme.background
val Sky @Composable get() = MaterialTheme.colorScheme.primaryContainer
val Green @Composable get() = MaterialTheme.colorScheme.tertiary
val Red @Composable get() = MaterialTheme.colorScheme.error
val gap = Arrangement.spacedBy(12.dp)
val center = Alignment.CenterHorizontally
val fill = Modifier.fillMaxWidth()
fun round(n: Int) = RoundedCornerShape(n.dp)

@Composable fun Label(text: String, size: Int = 15, color: Color = Ink,
    bold: Boolean = false, modifier: Modifier = Modifier, jp: Boolean = false) {
    Text(text,modifier,color,fontSize=size.sp,lineHeight=(size*1.35f).sp,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal,
        fontFamily=if(jp) FontFamily.Serif else FontFamily.Default)
}
@Composable fun Panel(bg: Color = CardSurface, content: @Composable ColumnScope.()->Unit) {
    Column(fill.background(bg,round(20)).padding(16.dp),verticalArrangement=gap,content=content)
}
@Composable fun Line(content: @Composable RowScope.()->Unit) {
    Row(fill,horizontalArrangement=Arrangement.SpaceBetween,
        verticalAlignment=Alignment.CenterVertically,content=content)
}
@Composable fun Action(text:String, bg:Color=Blue, fg:Color=MaterialTheme.colorScheme.onPrimary,
    enabled:Boolean=true, onClick:()->Unit) {
    Button(onClick,fill.heightIn(min=56.dp),enabled=enabled,shape=round(16),
        colors=ButtonDefaults.buttonColors(containerColor=bg,contentColor=fg)) {
        Text(text,fontSize=16.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
    }
}
@Composable fun Badge(text:String) {
    Label(text,13,Blue,true,Modifier.background(Sky,round(20)).padding(horizontal=12.dp,vertical=7.dp))
}
@Composable fun Meter(fraction:Float) {
    val value by animateFloatAsState(fraction.coerceIn(0f,1f), label="progress")
    Box(fill.height(8.dp).clip(round(6)).background(MaterialTheme.colorScheme.outlineVariant)) {
        Box(Modifier.fillMaxWidth(value).fillMaxHeight().background(Blue,round(6)))
    }
}
@Composable fun Today(st:StudyState,day:Long) {
    val total=st.progress.daily[day]?.total ?: 0
    val score=st.progress.daily[day]?.correct ?: 0
    Panel {
        Line {
            listOf(st.entries.count { st.viewed(it,day) }.toString(),total.toString(),
                if(total==0) "–" else (100*score/total).toString()+"%").forEachIndexed { i,n ->
                if(i>0) Box(Modifier.width(1.dp).height(34.dp).background(Sky))
                Column(Modifier.weight(1f),horizontalAlignment=center) {
                    Label(n,23,bold=true)
                    Label(s(listOf(R.string.seen,R.string.attempts,R.string.rate)[i]),12,Gray)
                }
            }
        }
    }
}


// Track the tapped control, since different words can have identical readings.
class PlaybackIndicator {
    var active by mutableStateOf<Any?>(null)
    var requested: Any? = null
        private set

    fun request(token: Any, start: () -> Unit) {
        requested = token
        try { start() } finally { requested = null }
    }
}

val LocalPlayback = staticCompositionLocalOf<PlaybackIndicator?> { null }

@Composable
fun ListenButton(reading: String, description: String, speak: (String) -> Unit, label: String? = null) {
    val indicator = LocalPlayback.current
    val token = remember(reading, description) { Any() }
    val playing = indicator?.active === token
    val background by animateColorAsState(if (playing) Blue else Sky, label = "speaker")
    val tint = if (playing) MaterialTheme.colorScheme.onPrimary else Blue
    val status = s(R.string.ui_playing)
    val target = Modifier.heightIn(min = 48.dp).semantics {
        contentDescription = description
        if (playing) stateDescription = status
    }
    val play: () -> Unit = {
        if (indicator == null) speak(reading)
        else indicator.request(token) { speak(reading) }
    }
    if (label == null) {
        IconButton(play, target.width(48.dp)) {
            Box(Modifier.size(34.dp).background(background, round(17)), contentAlignment = Alignment.Center) {
                SpeakerGlyph(tint, playing, Modifier.size(21.dp))
            }
        }
    } else {
        TextButton(play, target, contentPadding = PaddingValues(0.dp)) {
            Row(Modifier.background(background, round(11)).padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Label(label, 16, if (playing) tint else Ink, true, Modifier.weight(1f, fill = false))
                SpeakerGlyph(tint, playing, Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SpeakerGlyph(tint: Color, playing: Boolean, modifier: Modifier) {
    val wave = if (playing) rememberInfiniteTransition(label = "voice").animateFloat(
        initialValue = .25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(280), RepeatMode.Reverse), label = "wave"
    ) else null
    Canvas(modifier) {
        val u = size.minDimension / 24f
        drawPath(Path().apply {
            moveTo(2*u, 9*u); lineTo(6*u, 9*u); lineTo(12*u, 4*u)
            lineTo(12*u, 20*u); lineTo(6*u, 15*u); lineTo(2*u, 15*u); close()
        }, tint)
        for (r in listOf(5f, 9f)) {
            drawArc(tint, -47f, 94f, false, Offset((12-r)*u, (12-r)*u),
                Size(2*r*u, 2*r*u), alpha = if (r > 5) wave?.value ?: 1f else 1f,
                style = Stroke(2.1f*u, cap = StrokeCap.Round))
        }
    }
}
