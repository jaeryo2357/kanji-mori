package dev.kanjimori

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.random.Random

private val Plum @Composable get() = MaterialTheme.colorScheme.onSecondaryContainer
private val Lilac @Composable get() = MaterialTheme.colorScheme.secondaryContainer
private val Gold = Color(0xFFFFDE83)

private fun RootBook.seen(root: String, p: Progress) =
    groups.getValue(root).filter { it.glyph in p.visits }

@Composable
internal fun RootLink(st: StudyState, e: Entry?, open: (String) -> Unit) {
    val book = st.catalog.roots
    val p = st.progress
    val key = e?.radical ?: book.keys.filter { book.seen(it, p).size >= 3 }
        .maxByOrNull { k -> book.seen(k, p).maxOf { p.visits.getValue(it.glyph) } }
    if (e == null) {
        Column(fill.clip(round(22)).background(Brush.linearGradient(listOf(Color(0xFF28245B), Color(0xFF5232A5))))
            .clickable { open("") }.padding(18.dp), verticalArrangement = gap) {
            Line {
                Label("부수 도감", 20, Color.White, true)
                Label("모두 보기 ›", 14, Gold, true)
            }
            if (key == null) Label("같은 부수의 한자를 세 글자 만나면 공통점을 알려 줄게요.", 14, Color.White)
            else Discovery(book, p, key, true)
        }
    } else {
        val guide = rootGuides[e.radical]
        val seen = book.seen(e.radical, p)
        val pair = book.parts[e.glyph]
        Panel {
            TextButton({ open(e.radical) }, contentPadding = PaddingValues(0.dp)) {
                val name = guide?.label ?: e.radical
                val title = if (e.expanded) androidx.compose.ui.res.stringResource(
                    dev.kanjimori.designsystem.R.string.stroke_count, name, e.f[10]
                ) else "부수  $name"
                Label(title + "   " + guide?.title.orEmpty() + "  ›",16,Blue,true)
            }
            if (pair != null) {
                Line {
                    pair.forEachIndexed { i, part ->
                        if (i == 1) Label(" + ", 18, Gray)
                        val k = when (part) {
                            "亻" -> "人"
                            "氵" -> "水"
                            "扌" -> "手"
                            "忄" -> "心"
                            "艹" -> "艸"
                            "辶" -> "辵"
                            "月" -> if (e.radical == "肉") "肉" else "月"
                            "攵" -> "攴"
                            else -> part
                        }
                        val caption = rootGuides[k]?.title ?: componentMeanings[part] ?: book.glyphs[part]?.meaning.orEmpty()
                        Column(Modifier.weight(1f).clip(round(16)).background(if(i == 0) Sky else Lilac)
                            .clickable { open(if (k in book.groups) k else "@$part") }.padding(10.dp),
                            horizontalAlignment = center) {
                            Label(part,32,if(i == 0) Blue else Plum,true,jp=true)
                            Label(caption,13)
                        }
                    }
                }
                Label("모양으로 나눠 보는 기억법이에요. 각 조각을 눌러 보세요.",13,Gray)
            }
            book.families[e.glyph]?.let { f ->
                Label("소리 단서   ${f.part} · ${f.kana}",15,Plum,true)
                Label(f.members.toList().joinToString("  ") + "  모두 ${f.kana}로도 읽어요.",14)
            }
            if (seen.size >= 3) Discovery(book,p,e.radical,false)
            else if (guide != null) Label(guide.hint,14,Gray)
        }
    }
}

@Composable
private fun Discovery(book: RootBook, p: Progress, key: String, dark: Boolean) {
    val seen = book.seen(key,p)
    Label("공통점 발견  ·  $key  ${seen.size}자",15,if(dark) Gold else Green,true)
    Label(seen.take(6).joinToString("  ") { it.glyph },24,if(dark) Color.White else Ink,true,jp=true)
    Label(rootGuides[key]?.hint ?: "이 글자들의 사전 부수는 모두 $key 이에요.",14,if(dark) Color.White else Gray)
}

@Composable
internal fun RootAwards(st: StudyState) {
    val book = st.catalog.roots
    val wins = st.progress.rootWins
    fun mastered(k: String) = book.groups[k].orEmpty().count { st.mastered(it) > 0 }
    val awards = listOf(
        Triple("물의 달인",mastered("水"),20), Triple("식물 박사",mastered("艸"),20),
        Triple("마음을 읽는 자",mastered("心"),15), Triple("한자 분석가",wins.count { it.startsWith("b") },50),
        Triple("부수 마스터",rootGuides.keys.count { k -> book.groups[k].orEmpty().count { "r"+it.glyph in wins } >= 3 },50)
    )
    Column(fill.clip(round(22)).background(Brush.linearGradient(listOf(Color(0xFF211758),Color(0xFF5232A5))))
        .padding(18.dp),verticalArrangement=gap) {
        Label("부수 트로피   ${awards.count { it.second >= it.third }} / 5",19,Gold,true)
        Label("水 · 艸 · 心은 한 유형 이상 숙달한 글자, 분석가는 맞힌 조합, 마스터는 세 글자 이상 맞힌 핵심 부수를 세요.",13,Color.White)
        awards.forEachIndexed { i, (title,count,goal) ->
            Line {
                Label((if(count >= goal) "★ " else "☆ ") + listOf("水  ","艸  ","心  ","","")[i]+title,
                    15,if(count >= goal) Gold else Color.White,true)
                Label("$count / $goal",13,Gold)
            }
            Box(fill.height(5.dp).clip(round(6)).background(Color.White.copy(alpha=.2f))) {
                Box(Modifier.fillMaxWidth((count.toFloat()/goal).coerceAtMost(1f)).height(5.dp).background(Gold))
            }
        }
    }
}

@Composable
internal fun RootExplorer(st: StudyState, initial: String, send: (Intent) -> Unit, close: () -> Unit) {
    val book = st.catalog.roots
    var root by rememberSaveable { mutableStateOf(initial) }
    var glyph by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("") }
    var seed by rememberSaveable { mutableIntStateOf(0) }
    var retry by rememberSaveable { mutableStateOf(emptyList<String>()) }
    fun play(kind: String) {
        retry = st.progress.rootMisses.toList()
        seed = Random.nextInt()
        mode = kind
    }
    fun back() {
        when {
            mode.isNotEmpty() -> mode = ""
            glyph.isNotEmpty() -> glyph = ""
            // Only pop to the list if it was the entry point.
            initial.isEmpty() && root.isNotEmpty() -> root = ""
            else -> close()
        }
    }
    Dialog(onDismissRequest=::back, properties=DialogProperties(usePlatformDefaultWidth=false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val dark = Fog.luminance() < 0.5f
        SideEffect { window?.syncBarIcons(dark) }
        Column(Modifier.fillMaxSize().background(Fog).safeDrawingPadding(), horizontalAlignment=center) {
            Line {
                TextButton(::back) { Text(if (mode.isEmpty() && root.isEmpty()) "돌아가기" else "‹ 이전") }
                Label("부수 도감",18,bold=true)
                TextButton(close) { Text("닫기") }
            }
            val scroll = rememberScrollState()
            LaunchedEffect(root,mode,glyph,seed) { scroll.scrollTo(0) }
            Column(Modifier.widthIn(max=600.dp).fillMaxWidth().verticalScroll(scroll).padding(18.dp),
                horizontalAlignment=center,verticalArrangement=gap) {
                when {
                    mode.isNotEmpty() -> key(seed) {
                        RootRound(book,mode,retry,seed,send,{ scroll.scrollTo(0) },{ play(mode) },::back,st.progress.rootMisses)
                    }
                    glyph.isNotEmpty() -> {
                        val entry = book.glyphs.getValue(glyph)
                        Label(entry.glyph,64,jp=true)
                        Label(entry.meaning,20,bold=true)
                        Label(entry.word(0,false).label,16,Blue,true)
                        RootLink(st,entry) { root=it; glyph="" }
                        Panel { Label("연상 기억법",14,Blue,true); Label(entry.hint) }
                    }
                    root.startsWith("@") -> {
                        val part = root.drop(1)
                        Label(part,56,jp=true)
                        Label(componentMeanings[part] ?: book.glyphs[part]?.meaning.orEmpty(),19,bold=true)
                        Label("이 조각이 보이는 한자",15,Gray)
                        book.parts.filterValues { part in it }.keys.forEach { g ->
                            TextButton({ glyph=g }) { Text("$g  ·  "+book.glyphs.getValue(g).meaning) }
                        }
                    }
                    root.isNotEmpty() -> key(root) {
                        val guide = rootGuides[root]
                        val entries = book.groups.getValue(root)
                        val correct = entries.count { "r"+it.glyph in st.progress.rootWins }
                        Panel {
                            Label(guide?.label ?: root,34,Plum,true,jp=true)
                            Label(guide?.title ?: "사전 부수 $root",20,bold=true)
                            guide?.let { Label(it.hint) }
                            Label("만난 글자 ${book.seen(root,st.progress).size}자 · 부수 정답 $correct / ${entries.size}",14,Gray)
                            Meter(correct.toFloat()/entries.size)
                        }
                        Action("부수 찾기 · ${minOf(5,entries.size)}문제") { play(root) }
                        var limit by rememberSaveable { mutableIntStateOf(18) }
                        entries.take(limit).forEach { e ->
                            Line {
                                TextButton({ glyph=e.glyph },modifier=Modifier.weight(1f)) {
                                    Label(e.glyph,26,Blue,true,jp=true)
                                    Label("   ${e.level}  ${e.meaning}",15,modifier=Modifier.weight(1f))
                                }
                                Label(when {
                                    "r"+e.glyph in st.progress.rootMisses -> "오답"
                                    "r"+e.glyph in st.progress.rootWins -> "정답"
                                    e.glyph in st.progress.visits -> "학습"
                                    else -> "›"
                                },13,Gray)
                            }
                        }
                        if (limit < entries.size) Action("더 보기", Sky,Blue) { limit+=18 }
                    }
                    else -> {
                        val p = st.progress
                        val hits = book.keys.count { book.seen(it,p).size >= 3 }
                        Panel {
                            Label("공통점 발견  $hits / ${book.keys.size}",20,Plum,true)
                            Label("같은 부수의 한자를 세 글자 만나 보세요. 뜻과 소리를 짐작하는 단서에는 예외도 있어요.",14,Gray)
                            Action("한자 조합 퀴즈") { play("build") }
                            Action("같은 음독 찾기",Lilac,Plum) { play("sound") }
                            if (p.rootMisses.isNotEmpty()) Action("부수 오답 다시 풀기 · ${p.rootMisses.size}개",Sky,Blue) { play("retry") }
                        }
                        var filter by rememberSaveable { mutableIntStateOf(0) }
                        var limit by rememberSaveable(filter) { mutableIntStateOf(15) }
                        Row(fill.horizontalScroll(rememberScrollState()),horizontalArrangement=gap) {
                            listOf("핵심 50","발견한 부수","전체").forEachIndexed { i, name ->
                                FilterChip(selected=filter==i,onClick={filter=i},label={Text(name)})
                            }
                        }
                        val keys = book.keys.filter { when(filter) {
                            0 -> it in rootGuides
                            1 -> book.seen(it,p).size >= 3
                            else -> true
                        } }
                        if (keys.isEmpty()) Label("학습한 한자가 쌓이면 여기에 모여요.",14,Gray)
                        keys.take(limit).forEach { k ->
                            val guide=rootGuides[k]
                            val seen=book.seen(k,p)
                            val entries=book.groups.getValue(k)
                            Row(fill.clip(round(18)).background(CardSurface).clickable { root=k }.padding(14.dp),
                                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
                                Label(k,30,Plum,true,Modifier.background(Lilac,round(12)).padding(9.dp),true)
                                Column(Modifier.weight(1f)) {
                                    Label(guide?.title ?: "사전 부수 $k",16,bold=true)
                                    Label((if(seen.size>=3) "발견  " else "") + "${seen.size} / ${entries.size}자",13,Gray)
                                }
                                Label(entries.take(3).joinToString("") { it.glyph }+" ›",16,Blue,jp=true)
                            }
                        }
                        if (limit < keys.size) Action("부수 더 보기",Sky,Blue) { limit+=15 }
                        RootAwards(st)
                    }
                }
            }
        }
    }
}

@Composable
private fun RootRound(
    book: RootBook, mode: String, retry: List<String>, seed: Int, send: (Intent) -> Unit,
    resetScroll: suspend () -> Unit, repeatRound: () -> Unit, finish: () -> Unit, misses: Set<String>
) {
    val questions = remember(book,mode,seed) { book.questions(mode,retry.toSet(),seed) }
    var pos by rememberSaveable { mutableIntStateOf(0) }
    var answers by rememberSaveable { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(pos) { resetScroll() }
    val q = questions.getOrNull(pos)
    if (q == null) {
        val wrong = questions.filterIndexed { i,item -> answers.getOrNull(i) != item.answer }
        Panel {
            Label("부수 퀴즈 결과",21,bold=true)
            Label("${questions.size-wrong.size} / ${questions.size} 정답",26,Plum,true)
            if(wrong.isEmpty()) Label("전부 맞혔어요!",16,Green,true)
            wrong.forEach { Label(it.clue+"   →   "+it.answer+"  "+it.entry.meaning) }
            if (misses.isNotEmpty()) Label("도감에서 틀린 문제를 다시 풀 수 있어요.",14,Gray)
        }
        if (mode != "retry" || misses.isNotEmpty()) Action("한 번 더 풀기",onClick=repeatRound)
        Action("연습 마치기",Sky,Blue,onClick=finish)
        return
    }
    val picked = answers.getOrNull(pos)
    val kind = q.id.first()
    Badge("${pos+1} / ${questions.size}")
    Meter((pos + if(picked==null) 0f else 1f)/questions.size)
    Label(when(kind) {
        'b' -> "이 조각을 합친 한자는?"
        's' -> "이 조각이 있고 아래 음독으로 읽는 한자는?"
        else -> "사전 부수가 다음과 같은 한자는?"
    },17,bold=true)
    Label(q.clue,38,Plum,true,jp=true)
    if (kind=='r') rootGuides[q.clue]?.let { Label(it.title + " " + it.forms,15,Gray) }
    q.choices.chunked(2).forEach { row ->
        Row(fill,horizontalArrangement=gap) {
            row.forEach { choice ->
                val color = when {
                    picked == null -> Ink
                    choice == q.answer -> Green
                    choice == picked -> Red
                    else -> Gray
                }
                Surface(onClick={
                    if (answers.size == pos) {
                        answers = answers + choice
                        send(Intent.RootAnswer(q.id,choice))
                    }
                },enabled=picked==null,modifier=Modifier.weight(1f).testTag("root-choice"),
                    color=CardSurface,shape=round(18),border=BorderStroke(1.dp,color.copy(alpha=.4f))) {
                    Box(Modifier.padding(14.dp),contentAlignment=Alignment.Center) {
                        Label(choice,34,color,true,jp=true)
                    }
                }
            }
        }
    }
    if (picked != null) {
        Panel {
            val right = picked == q.answer
            Label(if(right) "정답이에요!" else "고른 답 $picked · 정답 ${q.answer}",17,if(right) Green else Red,true)
            Label(q.answer+" · "+q.entry.meaning,19,bold=true)
            Label(q.entry.word(0,false).label,15,Blue)
            when(kind) {
                's' -> Label("같은 음독  "+book.families.getValue(q.answer).members.toList().joinToString("  ")+" · "+book.families.getValue(q.answer).kana)
                'b' -> Label(q.clue+" → "+q.answer+"  ·  사전 부수 "+q.entry.radical)
                else -> Label(rootGuides[q.clue]?.hint ?: "사전 부수 "+q.clue)
            }
        }
        Action(if(pos == questions.lastIndex) "결과 보기" else "다음 부수 문제") {
            if (answers.size == pos+1) pos++
        }
    }
}
