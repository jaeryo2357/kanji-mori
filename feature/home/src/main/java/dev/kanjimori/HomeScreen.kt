package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kanjimori.designsystem.R

@Composable private fun Hero(group: List<Entry>, title:String, index:Int, resume:Boolean, start:()->Unit) {
    val banner = if (Fog.luminance() < 0.5f) Color(0xFF24468F) else Color(0xFF315CE8)
    val paper = Color.White
    val note = Color(0xFFEAF0FF)
    Column(fill.background(banner,round(26)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
        Line {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Label(s(R.string.lesson_no,index+1),13,note,true)
                Label(title,23,paper,true)
                Label(s(R.string.summary,group.size,group.size + 3),13,note)
            }
            Box(Modifier.width(94.dp).height(98.dp),contentAlignment=Alignment.Center) {
                listOf(-15f,10f).forEachIndexed { i,angle ->
                    Box(Modifier.offset(x=if(i==0) (-12).dp else 8.dp).rotate(angle).size(64.dp,82.dp)
                        .background(if(i==0) Color(0xFF84A6FF) else paper,round(12)),contentAlignment=Alignment.Center) {
                        Label(group[i].glyph,42,Color(0xFF183A90),true,jp=true)
                    }
                }
            }
        }
        Action(s(if(resume) R.string.resume else R.string.start)+"   →",paper,banner,onClick=start)
    }
}

@Composable
fun ColumnScope.HomeScreen(st: StudyState, day: Long, resume: () -> Unit,
    open: (Int) -> Unit, review: () -> Unit, skip: () -> Unit, tab: (Int) -> Unit,
    detail: (Entry) -> Unit, header: @Composable () -> Unit, achievements: @Composable () -> Unit) {
    val titles = stringArrayResource(R.array.courses)
    val active = st.active
    val group = st.groups[active]
    val incomplete = st.incomplete
    val due = st.due(day)
    header()
    Hero(group,titles[active],active,incomplete) {
        if(incomplete) {resume()} else open(active)
    }
    if(due.isNotEmpty()) Action(s(R.string.review,due.size),Sky,Blue){review()}
    Line {
        Label(s(R.string.today),20,bold=true)
        TextButton({tab(3)}) {Text(s(R.string.details))}
    }
    Today(st,day)
    achievements()
    Line {
        Label(s(R.string.kanji),20,bold=true)
        TextButton({tab(2)}) {Text(s(R.string.book))}
    }
    group.chunked(5).forEach { entries ->
        Row(fill,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            entries.forEach { e ->
                Column(Modifier.weight(1f).clip(round(14)).background(CardSurface)
                    .clickable {detail(e)}.padding(vertical=12.dp),horizontalAlignment=center) {
                    Label(e.glyph,29,jp=true)
                    Label(e.meaning,11,if(st.viewed(e,day)) Blue else Gray)
                }
            }
        }
    }
    TextButton(onClick = skip) { Text(s(R.string.skip)) }
}
