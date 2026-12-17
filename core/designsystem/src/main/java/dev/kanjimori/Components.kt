package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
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

val Blue = Color(0xFF315CE8)
val Ink = Color(0xFF20283B)
val Gray = Color(0xFF626F86)
val White = Color.White
val Fog = Color(0xFFF5F7FB)
val Sky = Color(0xFFEAF0FF)
val Green = Color(0xFF087451)
val Red = Color(0xFFC03947)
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
@Composable fun Panel(bg: Color = White, content: @Composable ColumnScope.()->Unit) {
    Column(fill.background(bg,round(22)).padding(18.dp),verticalArrangement=gap,content=content)
}
@Composable fun Line(content: @Composable RowScope.()->Unit) {
    Row(fill,horizontalArrangement=Arrangement.SpaceBetween,
        verticalAlignment=Alignment.CenterVertically,content=content)
}
@Composable fun Action(text:String, bg:Color=Blue, fg:Color=White,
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
    Box(fill.height(8.dp).clip(round(6)).background(Color(0xFFE4E9F2))) {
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
