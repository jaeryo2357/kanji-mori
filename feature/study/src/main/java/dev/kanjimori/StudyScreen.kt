package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kanjimori.designsystem.R

@Composable fun Lesson(e:Entry,speak:(String)->Unit) {
    Label(e.glyph,96,jp=true)
    Label(e.meaning,23,bold=true)
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
        e.parts.split(" + ").forEachIndexed { i,part ->
            if(i>0) Label("+",22,Gray)
            Label(part,if(part.length==1) 32 else 16,Ink,false,
                Modifier.background(Fog,round(15)).padding(horizontal=20.dp,vertical=10.dp),true)
        }
    }
    Panel(Sky) {
        Label(s(R.string.mnemonic),14,Blue,true)
        Label(e.hint,16)
    }
    repeat(2) { i ->
        val idx=4+4*i
        Row(fill,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
            Badge(s(if(i==0) R.string.on_read else R.string.kun_read))
            Column(Modifier.weight(1f)) {
                Label(e.readings[i],17,bold=true)
                Label(e.example(idx),14,Gray)
            }
            IconButton({speak(e.f[idx+1])}) { Icon(Icons.Default.PlayArrow,s(R.string.listen),tint=Blue) }
        }
        HorizontalDivider(color=Fog)
    }
}

@Composable
fun ColumnScope.StudyScreen(st: StudyState, resume: () -> Unit, review: () -> Unit, open: (Int) -> Unit) {
    val titles = stringArrayResource(R.array.courses)
    val incomplete = st.incomplete
    val misses = st.misses
    Label(s(R.string.learn),26,bold=true,modifier=fill)
    Label(s(R.string.learn_desc),14,Gray,modifier=fill)
    if(incomplete) Action(s(R.string.resume)){resume()}
    if(misses.isNotEmpty()) Action(s(R.string.wrong_review,misses.size),Sky,Blue){review()}
    st.groups.forEachIndexed { i,items ->
        Row(fill.clip(round(20)).background(White).clickable {open(i)}.padding(18.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
            Badge((i+1).toString().padStart(2,'0'))
            Column(Modifier.weight(1f)) {
                Label(titles[i],17,bold=true)
                Label(items.joinToString("  "){it.glyph},15,Gray)
            }
            Label(s(R.string.rounds,st.rounds(i)),12,Gray)
        }
    }
}
