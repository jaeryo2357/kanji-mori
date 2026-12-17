package dev.kanjimori

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var voice: TextToSpeech? = null
    private var ready = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val study = Study(this)
        voice = TextToSpeech(this) { status ->
            ready = status == TextToSpeech.SUCCESS && (voice?.setLanguage(Locale.JAPAN) ?: -1) >= 0
        }
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Blue, surface = White, onSurface = Ink)) {
                App(study) { word ->
                    if (!ready || voice?.speak(word,TextToSpeech.QUEUE_FLUSH,null,word) != TextToSpeech.SUCCESS)
                        Toast.makeText(this,R.string.tts_missing,Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    override fun onDestroy() {
        voice?.shutdown()
        super.onDestroy()
    }
}

private val Blue = Color(0xFF315CE8)
private val Ink = Color(0xFF20283B)
private val Gray = Color(0xFF626F86)
private val White = Color.White
private val Fog = Color(0xFFF5F7FB)
private val Sky = Color(0xFFEAF0FF)
private val Green = Color(0xFF087451)
private val Red = Color(0xFFC03947)
private val gap = Arrangement.spacedBy(12.dp)
private val center = Alignment.CenterHorizontally
private val fill = Modifier.fillMaxWidth()
private fun round(n: Int) = RoundedCornerShape(n.dp)

@Composable private fun Label(text: String, size: Int = 15, color: Color = Ink,
    bold: Boolean = false, modifier: Modifier = Modifier, jp: Boolean = false) {
    Text(text,modifier,color,fontSize=size.sp,lineHeight=(size*1.35f).sp,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Normal,
        fontFamily=if(jp) FontFamily.Serif else FontFamily.Default)
}
@Composable private fun Panel(bg: Color = White, content: @Composable ColumnScope.()->Unit) {
    Column(fill.background(bg,round(22)).padding(18.dp),verticalArrangement=gap,content=content)
}
@Composable private fun Line(content: @Composable RowScope.()->Unit) {
    Row(fill,horizontalArrangement=Arrangement.SpaceBetween,
        verticalAlignment=Alignment.CenterVertically,content=content)
}
@Composable private fun Action(text:String, bg:Color=Blue, fg:Color=White,
    enabled:Boolean=true, onClick:()->Unit) {
    Button(onClick,fill.heightIn(min=56.dp),enabled=enabled,shape=round(16),
        colors=ButtonDefaults.buttonColors(containerColor=bg,contentColor=fg)) {
        Text(text,fontSize=16.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
    }
}
@Composable private fun Badge(text:String) {
    Label(text,13,Blue,true,Modifier.background(Sky,round(20)).padding(horizontal=12.dp,vertical=7.dp))
}
@Composable private fun Meter(fraction:Float) {
    val value by animateFloatAsState(fraction.coerceIn(0f,1f), label="progress")
    Box(fill.height(8.dp).clip(round(6)).background(Color(0xFFE4E9F2))) {
        Box(Modifier.fillMaxWidth(value).fillMaxHeight().background(Blue,round(6)))
    }
}
@Composable private fun Today(st:Study,day:Long) {
    val total=st.count("day"+day)
    val score=st.count("okday"+day)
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
@Composable private fun Hero(group: List<Entry>, title:String, index:Int, resume:Boolean, start:()->Unit) {
    Column(fill.background(Blue,round(26)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
        Line {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Label(s(R.string.lesson_no,index+1),13,Sky,true)
                Label(title,23,White,true)
                Label(s(R.string.summary,group.size,course(group,0).size),13,Sky)
            }
            Box(Modifier.width(94.dp).height(98.dp),contentAlignment=Alignment.Center) {
                listOf(-15f,10f).forEachIndexed { i,angle ->
                    Box(Modifier.offset(x=if(i==0) (-12).dp else 8.dp).rotate(angle).size(64.dp,82.dp)
                        .background(if(i==0) Color(0xFF84A6FF) else White,round(12)),contentAlignment=Alignment.Center) {
                        Label(group[i].glyph,42,Blue,true,jp=true)
                    }
                }
            }
        }
        Action(s(if(resume) R.string.resume else R.string.start)+"   →",White,Blue,onClick=start)
    }
}
@Composable private fun Lesson(e:Entry,speak:(String)->Unit) {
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

@Composable private fun Quiz(st:Study, queue:List<Item>, pos:Int, answers:List<String>,
    speak:(String)->Unit, submit:(String)->Unit, next:()->Unit) {
    val q=queue[pos]
    val picked=answers.getOrNull(pos)
    val ok=picked==q.answer
    val assembly=q.kind==Kind.Tiles
    val opts=remember(q,pos) { q.choices(st.entries,st.count("seed")+pos) }
    val score=answers.indices.count { answers[it]==queue[it].answer }
    val haptic=LocalHapticFeedback.current
    fun grade(value:String) {
        if(picked!=null) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        submit(value)
    }
    Line {
        Badge(stringArrayResource(R.array.types)[q.kind.ordinal])
        Label(s(R.string.right,score),14,Green,true)
    }
    Label(stringArrayResource(R.array.prompts)[q.kind.ordinal],21,bold=true,modifier=fill)
    Column(fill.heightIn(min=132.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=center) {
        val size=when(q.kind) {
            Kind.Sentence -> 25
            Kind.Glyph -> 36
            else -> if(q.prompt.length==1) 88 else if(q.prompt.length>3) 44 else 58
        }
        Label(q.prompt,size,bold=q.kind==Kind.Glyph,jp=q.kind!=Kind.Glyph)
        if(q.kind==Kind.Sentence) Label(q.e.f[13],16,Gray)
    }
    if(assembly && picked==null) {
        var chosen by remember(q,pos) { mutableStateOf(st.value("tiles")) }
        fun change(str:String) { chosen=str; st.tiles(str) }
        val letters=chosen.map { opts[it.digitToInt()] }
        Row(fill,horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)) {
            repeat(q.answer.length) { i ->
                val desc=s(R.string.remove,i+1)
                Box(Modifier.widthIn(max=62.dp).weight(1f,fill=false).height(62.dp)
                    .clip(round(12)).background(if(i<chosen.length) Sky else Fog)
                    .border(1.dp,if(i<chosen.length) Blue else Color(0xFFDCE3EE),round(12))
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
                    },modifier=Modifier.weight(1f),enabled=active,shape=round(14),
                        color=if(active) White else Fog,border=BorderStroke(1.dp,Color(0xFFDFE5EE))) {
                        Box(Modifier.heightIn(min=58.dp),contentAlignment=Alignment.Center) {
                            Label(opts[index],25,if(active) Ink else Color(0xFFB1B9C8),jp=true)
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
                        correct->Color(0xFFE8F9F1)
                        wrong->Color(0xFFFFEFEF)
                        else->White
                    },label="choice")
                    Surface(onClick={grade(option)},modifier=Modifier.weight(1f),
                        shape=round(17),enabled=picked==null,color=bg,
                        border=BorderStroke(1.5.dp,if(correct||wrong) accent else Color(0xFFDFE5EE))) {
                        Box(Modifier.heightIn(min=78.dp).padding(8.dp),contentAlignment=Alignment.Center) {
                            Text(option,color=accent,fontWeight=FontWeight.SemiBold,
                                fontSize=when {option.length==1->34;option.length>5->16;else->19}.sp,
                                textAlign=TextAlign.Center,lineHeight=30.sp)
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
        Panel(if(ok) Color(0xFFE9F9F1) else Color(0xFFFFF0F0)) {
            Label(s(if(ok) R.string.success else R.string.oops),17,color,true,
                Modifier.semantics { liveRegion=LiveRegionMode.Polite })
            Line {
                Column(Modifier.weight(1f)) {
                    Label(s(R.string.answer,q.answer),19,bold=true)
                    if(!ok) Label(s(R.string.selected,picked.orEmpty()),14,Gray)
                }
                if(q.kind!=Kind.Meaning && q.kind!=Kind.Glyph)
                    IconButton({speak(q.sound)}) { Icon(Icons.Default.PlayArrow,s(R.string.listen),tint=color) }
            }
            Label(q.explain(picked.orEmpty(),st.entries))
            if(!ok) Label(s(R.string.saved),13,Gray)
            Action(s(if(pos==queue.lastIndex) R.string.results else R.string.next),color,onClick=next)
        }
    }
}

@Composable private fun App(st:Study,speak:(String)->Unit) {
    var page by rememberSaveable { mutableStateOf("tabs") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var unit by rememberSaveable { mutableIntStateOf(0) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var pos by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var day by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var revision by remember { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val queue=remember(revision) { st.session() }
    val answers=remember(revision) { st.answers() }
    val incomplete=answers.size<queue.size
    val names=stringArrayResource(R.array.nav)
    val titles=stringArrayResource(R.array.courses)
    val types=stringArrayResource(R.array.types)
    val due=st.due(day)
    val misses=st.missed()
    val suggested=st.groups.indices.minBy { st.count("round"+it) }
    val active=if(incomplete && st.count("group")>=0) st.count("group") else suggested
    val group=st.groups[active]
    val top=page=="tabs"
    val state=rememberScrollState()
    LaunchedEffect(Unit) {
        while(true) {
            day=LocalDate.now().toEpochDay()
            delay(10000)
        }
    }
    LaunchedEffect(tab,page,index,pos) { state.scrollTo(0) }
    LaunchedEffect(page,pos,answers.size) {
        if(page=="quiz" && answers.size>pos) {
            delay(320)
            state.animateScrollTo(state.maxValue)
        }
    }
    fun back() {
        when {
            page=="lesson" && index>0 -> index--
            !top -> page="tabs"
            else -> tab=0
        }
    }
    fun open(i:Int) { unit=i; index=0; page="lesson" }
    fun start(items:List<Item>,i:Int=-1) {
        if(items.isEmpty()) return
        st.begin(items,i)
        pos=0
        revision++
        page="quiz"
    }
    fun ask(action:()->Unit) { if(incomplete) pending=action else action() }
    fun startCourse(i:Int) { start(course(st.groups[i],st.count("round"+i)),i) }
    fun detail(e:Entry) { index=st.entries.indexOf(e); page="detail" }
    BackHandler(!top||tab!=0) { back() }
    if(pending!=null) AlertDialog(onDismissRequest={pending=null},
        title={Text(s(R.string.replace))},text={Text(s(R.string.replace_desc))},
        confirmButton={TextButton({pending?.invoke();pending=null}){Text(s(R.string.new_quiz))}},
        dismissButton={TextButton({pending=null}){Text(s(R.string.cancel))}})
    Scaffold(containerColor=if(top) Fog else White,contentWindowInsets=WindowInsets.safeDrawing,
        bottomBar={
            if(top) NavigationBar(containerColor=White,tonalElevation=0.dp) {
                val icons=listOf(Icons.Default.Home,Icons.Default.PlayArrow,Icons.Default.List,Icons.Default.DateRange)
                names.forEachIndexed { i,name ->
                    NavigationBarItem(selected=tab==i,onClick={tab=i},
                        icon={Icon(icons[i],null)},label={Text(name)},
                        colors=NavigationBarItemDefaults.colors(selectedIconColor=Blue,selectedTextColor=Blue,
                            indicatorColor=Sky,unselectedIconColor=Gray,unselectedTextColor=Gray))
                }
            }
        }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(),contentAlignment=Alignment.TopCenter) {
            key(page,tab,pos,index) {
                val appear=remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState=true } }
                AnimatedVisibility(visibleState=appear,enter=fadeIn()+slideInVertically { it/65 }) {
                    Column(Modifier.widthIn(max=600.dp).fillMaxWidth().verticalScroll(state)
                        .padding(horizontal=20.dp,vertical=16.dp),
                        horizontalAlignment=center,verticalArrangement=Arrangement.spacedBy(16.dp)) {
                        if(!top && page!="result") Line {
                            IconButton({back()}) { Icon(Icons.Default.ArrowBack,s(R.string.back)) }
                            when(page) {
                                "quiz" -> {
                                    Box(Modifier.weight(1f).padding(horizontal=10.dp)) {
                                        Meter(answers.size.toFloat()/queue.size)
                                    }
                                    Label((pos+1).toString()+" / "+queue.size,14,Gray,true)
                                }
                                "lesson" -> Label(titles[unit]+"   "+(index+1)+" / "+st.groups[unit].size,14,Gray,true)
                                else -> Label(s(R.string.dictionary),16,bold=true)
                            }
                            IconButton({page="tabs"}){ Icon(Icons.Default.Close,s(R.string.close)) }
                        }
                        when(page) {
                            "tabs" -> when(tab) {
                                0 -> {
                                    Line {
                                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
                                            Box(Modifier.size(36.dp).background(Blue,round(11)),contentAlignment=Alignment.Center) {
                                                Label("字",23,White,true,jp=true)
                                            }
                                            Label(s(R.string.brand),21,bold=true)
                                        }
                                        Badge(s(R.string.basic))
                                    }
                                    Column(fill.padding(vertical=6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                        Label(s(R.string.greeting,group.size),26,bold=true)
                                        Label(s(R.string.intro),14,Gray)
                                    }
                                    Hero(group,titles[active],active,incomplete) {
                                        if(incomplete) {pos=answers.size;page="quiz"} else open(active)
                                    }
                                    if(due.isNotEmpty()) Action(s(R.string.review,due.size),Sky,Blue){ask{start(due)}}
                                    Line {
                                        Label(s(R.string.today),20,bold=true)
                                        TextButton({tab=3}) {Text(s(R.string.details))}
                                    }
                                    Today(st,day)
                                    Line {
                                        Label(s(R.string.kanji),20,bold=true)
                                        TextButton({tab=2}) {Text(s(R.string.book))}
                                    }
                                    group.chunked(5).forEach { entries ->
                                        Row(fill,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                            entries.forEach { e ->
                                                Column(Modifier.weight(1f).clip(round(14)).background(White)
                                                    .clickable {detail(e)}.padding(vertical=12.dp),horizontalAlignment=center) {
                                                    Label(e.glyph,29,jp=true)
                                                    Label(e.meaning,11,if(st.viewed(e,day)) Blue else Gray)
                                                }
                                            }
                                        }
                                    }
                                    Action(s(R.string.skip),Sky,Blue){ask{startCourse(active)}}
                                }
                                1 -> {
                                    Label(s(R.string.learn),26,bold=true,modifier=fill)
                                    Label(s(R.string.learn_desc),14,Gray,modifier=fill)
                                    if(incomplete) Action(s(R.string.resume)){pos=answers.size;page="quiz"}
                                    if(misses.isNotEmpty()) Action(s(R.string.wrong_review,misses.size),Sky,Blue){ask{start(misses.shuffled())}}
                                    st.groups.forEachIndexed { i,items ->
                                        Row(fill.clip(round(20)).background(White).clickable {ask{open(i)}}.padding(18.dp),
                                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
                                            Badge((i+1).toString().padStart(2,'0'))
                                            Column(Modifier.weight(1f)) {
                                                Label(titles[i],17,bold=true)
                                                Label(items.joinToString("  "){it.glyph},15,Gray)
                                            }
                                            Label(s(R.string.rounds,st.count("round"+i)),12,Gray)
                                        }
                                    }
                                }
                                2 -> {
                                    Label(s(R.string.dictionary),26,bold=true,modifier=fill)
                                    OutlinedTextField(query,{query=it},fill,singleLine=true,shape=round(16),
                                        leadingIcon={Icon(Icons.Default.Search,null)},
                                        placeholder={Text(s(R.string.search))},
                                        trailingIcon={if(query.isNotEmpty()) IconButton({query=""}) {
                                            Icon(Icons.Default.Close,s(R.string.close))
                                        }})
                                    val filtered=st.entries.filter { e ->
                                        e.f.take(11).any { query.trim() in it } || query.trim() in e.kana
                                    }
                                    if(filtered.isEmpty()) Label(s(R.string.none))
                                    filtered.forEach { e ->
                                        Row(fill.clip(round(16)).background(White).clickable {detail(e)}.padding(16.dp),
                                            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
                                            Label(e.glyph,32,jp=true)
                                            Column(Modifier.weight(1f)) {
                                                Label(e.meaning,16,bold=true)
                                                Label(e.kana+"  ·  "+e.f[7],14,Gray)
                                            }
                                            Label("›",23,Gray)
                                        }
                                    }
                                }
                                3 -> {
                                    Label(s(R.string.stats),26,bold=true,modifier=fill)
                                    Label(s(R.string.today),18,bold=true,modifier=fill)
                                    Today(st,day)
                                    Panel {
                                        Label(s(R.string.accuracy),18,bold=true)
                                        types.forEachIndexed { i,name ->
                                            val n=st.count("type"+i)
                                            val hit=st.count("oktype"+i)
                                            Line {
                                                Label(name,14,Gray)
                                                Label(if(n==0) "–" else "$hit / $n   ·   "+(100*hit/n)+"%",14,bold=true)
                                            }
                                            Meter(hit.toFloat()/n.coerceAtLeast(1))
                                        }
                                    }
                                    Label(s(R.string.mistakes),20,bold=true,modifier=fill)
                                    if(misses.isEmpty()) Label(s(R.string.clean),15,Gray)
                                    else {
                                        Action(s(R.string.wrong_review,misses.size)){ask{start(misses.shuffled())}}
                                        misses.forEach { q ->
                                            Panel {
                                                Label(types[q.kind.ordinal],13,Blue,true)
                                                Label(q.prompt+"   →   "+q.answer,18,bold=true)
                                                if(q.kind==Kind.Sentence) Label(q.e.f[13],14,Gray)
                                            }
                                        }
                                    }
                                }
                            }
                            "lesson" -> {
                                val list=st.groups[unit]
                                val e=list[index]
                                LaunchedEffect(e) { st.visit(e) }
                                Meter((index+1f)/list.size)
                                Lesson(e,speak)
                                Action(s(if(index==list.lastIndex) R.string.quiz else R.string.next_entry)) {
                                    if(index==list.lastIndex) startCourse(unit) else index++
                                }
                                if(index<list.lastIndex) TextButton({startCourse(unit)}){Text(s(R.string.quiz_only))}
                            }
                            "detail" -> Lesson(st.entries[index],speak)
                            "quiz" -> Quiz(st,queue,pos,answers,speak,{ answer ->
                                st.submit(queue[pos],answer,pos)
                                revision++
                            }) {
                                if(pos==queue.lastIndex) page="result" else pos++
                            }
                            "result" -> {
                                val failed=queue.filterIndexed { i,q -> answers.getOrNull(i)!=q.answer }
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
                                    Action(s(R.string.wrong_review,failed.size)){start(failed.shuffled())}
                                    failed.forEach { q ->
                                        Label(q.prompt+"   →   "+q.answer,17,bold=true,modifier=fill)
                                        Label(q.explain(answers[queue.indexOf(q)],st.entries),14,Gray,modifier=fill)
                                        HorizontalDivider()
                                    }
                                } else Action(s(R.string.again)){start(queue.shuffled())}
                                Action(s(R.string.home),Sky,Blue){page="tabs";tab=0}
                            }
                        }
                    }
                }
            }
        }
    }
}
