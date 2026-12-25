package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kanjimori.designsystem.R


@Composable fun Quiz(st:StudyState, tiles:(String)->Unit, queue:List<Item>, pos:Int, answers:List<String>,
    speak:(String)->Unit, submit:(String)->Unit, next:()->Unit) {
    val run = st.session.marathon
    val q=queue[pos]
    val picked=answers.getOrNull(pos)
    val ok=picked==q.answer
    val assembly=q.kind==Kind.Tiles
    val opts=remember(q,pos,st.session.seed) {
        if (queue.size == 4 && queue.all { it.kind == Kind.Glyph })
            queue.map { it.answer }.shuffled(kotlin.random.Random(st.session.seed + pos))
        else q.choices(st.entries,st.session.seed+pos)
    }
    val score=answers.indices.count { answers[it]==queue[it].answer }
    val haptic=LocalHapticFeedback.current
    fun grade(value:String) {
        if(picked!=null) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        submit(value)
    }
    val single = q.kind == Kind.Sentence && q.e.expanded && q.maskedWord == null
    val question = if (single) Kind.Glyph else q.kind
    Line {
        Badge(stringArrayResource(R.array.types)[question.ordinal])
        Label(if (run == null) s(R.string.right,score) else s(R.string.streak,run.streak),14,Green,true)
    }
    Label(stringArrayResource(R.array.prompts)[question.ordinal],20,bold=true,modifier=fill)
    Column(fill.heightIn(min=118.dp).padding(vertical=8.dp),
        verticalArrangement=Arrangement.Center,horizontalAlignment=center) {
        when {
            q.kind == Kind.Glyph || single -> {
                val meaning = if (single) q.word.gloss else q.e.meaning
                Label(meaning,if (meaning.length > 7) 24 else 32,bold=true)
                if (q.glyphHint.isNotEmpty()) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Label(q.glyphHint,18,Gray,modifier=Modifier.weight(1f,fill=false),jp=true)
                        if (picked == null) IconButton({ speak(q.sound) }) {
                            Icon(Icons.Default.PlayArrow,s(R.string.listen),tint=Blue)
                        }
                    }
                }
            }
            q.kind == Kind.Sentence -> {
                Label(q.prompt,25,jp=true)
                Label(q.translation,16,Gray)
            }
            q.e.expanded && (q.kind == Kind.Tiles || q.kind == Kind.Kun) -> {
                Label(q.word.text,if (q.word.text.length > 4) 32 else 46,jp=true)
                Label(q.word.gloss,17,Gray)
            }
            else -> Label(q.prompt,when { q.prompt.length==1 -> 78; q.prompt.length>3 -> 36; else -> 48 },jp=true)
        }
    }
    if(assembly && picked==null) {
        var chosen by remember(q,pos,st.session.seed) { mutableStateOf(st.session.tiles) }
        fun change(str:String) { chosen=str; tiles(str) }
        val letters=chosen.map { opts[it.digitToInt()] }
        Row(fill,horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)) {
            repeat(q.answer.length) { i ->
                val desc=s(R.string.remove,i+1)
                Box(Modifier.widthIn(max=62.dp).weight(1f,fill=false).height(62.dp)
                    .clip(round(12)).background(if(i<chosen.length) Sky else Fog)
                    .border(1.dp,if(i<chosen.length) Blue else MaterialTheme.colorScheme.outlineVariant,round(12))
                    .clickable(enabled=i<chosen.length,onClickLabel=desc) {
                        if(i<chosen.length) change(chosen.removeRange(i,i+1))
                    }.padding(horizontal=6.dp).fillMaxWidth(),contentAlignment=Alignment.Center) {
                    Label(letters.getOrNull(i)?:"＿",25,Blue,jp=true)
                }
            }
        }
        Label(s(R.string.tip),13,Gray)
        repeat(2) { row ->
            Row(fill,horizontalArrangement=gap) {
                repeat(4) { col ->
                    val index=row*4+col
                    val active=index.digitToChar() !in chosen && chosen.length<q.answer.length
                    Surface(onClick={
                        if(index.digitToChar() !in chosen && chosen.length<q.answer.length) change(chosen+index)
                    },modifier=Modifier.weight(1f).testTag("kana"),enabled=active,shape=round(14),
                        color=if(active) CardSurface else Fog,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
                        Box(Modifier.heightIn(min=58.dp),contentAlignment=Alignment.Center) {
                            Label(opts[index],25,if(active) Ink else Gray.copy(alpha=.65f),jp=true)
                        }
                    }
                }
            }
        }
        Action(s(R.string.grade),enabled=chosen.length==q.answer.length) {
            grade(letters.joinToString(""))
        }
    } else if(!assembly) {
        opts.chunked(2).forEach { pair ->
            Row(fill,horizontalArrangement=gap) {
                pair.forEach { option ->
                    val correct=picked!=null && option==q.answer
                    val wrong=option==picked && !ok
                    val accent=when {correct->Green; wrong->Red; else->Ink}
                    val bg by animateColorAsState(when {
                        correct->MaterialTheme.colorScheme.tertiaryContainer
                        wrong->MaterialTheme.colorScheme.errorContainer
                        else->CardSurface
                    },label="choice")
                    Surface(onClick={grade(option)},modifier=Modifier.weight(1f),
                        shape=round(17),enabled=picked==null,color=bg,
                        border=BorderStroke(1.5.dp,if(correct||wrong) accent else MaterialTheme.colorScheme.outlineVariant)) {
                        Box(Modifier.heightIn(min=78.dp).padding(8.dp),contentAlignment=Alignment.Center) {
                            Text(option,color=accent,fontWeight=FontWeight.SemiBold,
                                fontSize=when {option.length==1->34;option.length>5->16;else->19}.sp,
                                textAlign=TextAlign.Center,lineHeight=34.sp,
                                fontFamily=if (q.kind == Kind.Glyph || q.kind == Kind.Sentence)
                                    androidx.compose.ui.text.font.FontFamily.Serif else null)
                            if(correct||wrong) Icon(if(correct) Icons.Default.Check else Icons.Default.Close,
                                null,Modifier.size(16.dp).align(Alignment.TopEnd),tint=accent)
                        }
                    }
                }
            }
        }
    }
    AnimatedVisibility(visible=picked!=null,enter=fadeIn()+expandVertically()) {
        val color=if(ok) Green else Red
        Panel(if(ok) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer) {
            Label(s(if(ok) R.string.success else R.string.oops),17,color,true,
                Modifier.semantics { liveRegion=LiveRegionMode.Polite })
            Line {
                Column(Modifier.weight(1f)) {
                    Label(s(R.string.answer,q.answer),19,bold=true)
                    if(!ok) Label(s(R.string.selected,picked.orEmpty()),14,Gray)
                }
                IconButton({speak(q.sound)}) { Icon(Icons.Default.PlayArrow,s(R.string.listen),tint=color) }
            }
            if (q.kind == Kind.Glyph || q.kind == Kind.Meaning) Label(q.word.label,16,color,true)
            Label(q.explain(picked.orEmpty(),st.entries))
            if(!ok) Label(s(R.string.saved),13,Gray)
            Action(s(if(run == null && pos==queue.lastIndex) R.string.results else R.string.next),color,onClick=next)
        }
    }
}


@Composable
fun ColumnScope.Results(st: StudyState, start: (List<Item>) -> Unit, home: () -> Unit) {
    val run = st.session.marathon
    if (run != null) {
        Label(s(R.string.run_summary), 24, bold = true)
        Panel(Sky) {
            Label(s(R.string.score, run.total, run.hits), 20, bold = true)
            Label(s(R.string.run_best, run.best), 17, Blue)
            Label(s(R.string.record, st.progress.bestStreak), 15, Gray)
        }
        val pending = run.retries.keys.map(st.catalog::resolve)
        if (pending.isNotEmpty()) {
            Action(s(R.string.pending_retry, pending.size)) { start(pending) }
            pending.forEach { q -> Label(q.prompt + "   →   " + q.answer, modifier = fill) }
        }
        Action(s(R.string.home), Sky, Blue, onClick = home)
        return
    }
    val queue = st.queue
    val answers = st.answers
    if (queue.isEmpty() || queue.size != answers.size) return
    val failed = queue.zip(answers).filter { (question, answer) -> question.answer != answer }
    val n=queue.size
    val score=n-failed.size
    Box(Modifier.padding(top=20.dp).size(80.dp).background(Sky,round(40)),contentAlignment=Alignment.Center) {
        Icon(Icons.Default.Check,null,Modifier.size(46.dp),tint=Blue)
    }
    Label(s(if(failed.isEmpty()) R.string.perfect else R.string.finish),24,bold=true)
    Panel(Sky) {
        Label((100*score/n).toString()+"%",44,Blue,true,Modifier.align(center))
        Label(s(R.string.score,n,score),16,Gray,modifier=Modifier.align(center))
    }
    if(failed.isNotEmpty()) {
        Action(s(R.string.wrong_review,failed.size)){start(failed.map { it.first }.shuffled())}
        failed.forEach { (q, selected) ->
            Label(q.prompt+"   →   "+q.answer,17,bold=true,modifier=fill)
            if (q.kind == Kind.Glyph || q.kind == Kind.Meaning) Label(q.word.label,16,color,true)
            Label(q.explain(selected,st.entries),14,Gray,modifier=fill)
            HorizontalDivider()
        }
    } else Action(s(R.string.again)){start(st.replay(queue))}
    Action(s(R.string.home),Sky,Blue){home()}
}
