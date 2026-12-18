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
            Badge(s(if(i==0) R.string.on_read else if(e.hasKun) R.string.kun_read else R.string.extra_read))
            Column(Modifier.weight(1f)) {
                Label(e.readings[i],17,bold=true)
                Label(e.example(idx),14,Gray)
            }
            IconButton({speak(e.f[idx+1])}) { Icon(Icons.Default.PlayArrow,s(R.string.listen),tint=Blue) }
        }
        HorizontalDivider(color=Fog)
    }
    Label(s(R.string.more_words), 16, bold = true, modifier = fill)
    for (variant in 1 until e.variantCount) {
        for (on in listOf(true, false)) {
            val word = e.word(variant, on)
            Row(fill, verticalAlignment = Alignment.CenterVertically) {
                Label(word.label, 15, modifier = Modifier.weight(1f))
                IconButton({ speak(word.reading) }) {
                    Icon(Icons.Default.PlayArrow, s(R.string.listen), tint = Blue)
                }
            }
        }
    }
}

@Composable
fun ColumnScope.StudyScreen(st: StudyState, resume: () -> Unit, review: () -> Unit, endless: () -> Unit, practice: (List<Item>) -> Unit, open: (Int) -> Unit) {
    val titles = stringArrayResource(R.array.courses)
    val incomplete = st.incomplete
    val misses = st.misses
    Label(s(R.string.learn),26,bold=true,modifier=fill)
    Label(s(R.string.learn_desc),14,Gray,modifier=fill)
    if(incomplete) Action(s(R.string.resume)){resume()}
    if(misses.isNotEmpty()) Action(s(R.string.wrong_review,misses.size),Sky,Blue){review()}
    Panel {
        Line {
            Label(s(R.string.endless), 19, bold = true)
            Label(s(R.string.record, st.progress.bestStreak), 13, Blue)
        }
        val count = st.studied.size
        Label(if (count == 0) s(R.string.endless_empty) else s(R.string.endless_info, count), 14, Gray)
        if (count > 0) Action(s(R.string.start_endless), onClick = endless)
    }
    Label(s(R.string.adaptive_info), 14, Gray, modifier = fill)
    Action(s(R.string.recall_practice, titles[st.active])) { practice(st.recallPractice()) }
    Action(s(R.string.contrast_practice), Sky, Blue) { practice(st.contrastPractice()) }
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

@Composable
fun ColumnScope.Mastery(st: StudyState, entry: Entry, day: Long, practice: () -> Unit) {
    val types = stringArrayResource(R.array.types)
    Panel(Sky) {
        Label(s(R.string.mastery, st.mastered(entry), Kind.entries.size), 18, Blue, true)
        Label(s(R.string.mastery_rule), 14, Gray)
        Kind.entries.forEach { kind ->
            val record = st.progress.reviews[Item(entry, kind).id]
            Line {
                Column(Modifier.weight(1f)) {
                    Label(types[kind.code])
                    st.progress.scores[Item(entry, kind).id]?.let {
                        Label(s(R.string.item_score, it.correct, it.total), 13, Gray)
                    }
                }
                val status = when {
                    record == null -> s(R.string.unseen)
                    record.due <= day -> s(R.string.due_today)
                    else -> s(R.string.due_later, record.due - day)
                }
                Label(status, 14, if (record?.missed == true) Red else Gray)
            }
        }
    }
    Action(s(R.string.practice_one), onClick = practice)
}
