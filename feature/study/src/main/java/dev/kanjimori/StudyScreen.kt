package dev.kanjimori

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kanjimori.designsystem.R

// The dots mark okurigana and hyphens mark bound forms. Neither is pronounced.
fun readingKana(reading: String) = reading.filterNot { it == '.' || it == '-' || it == '—' }
    .map { if (it in 'ァ'..'ヶ') it - 96 else it }.joinToString("")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingRow(e: Entry, on: Boolean, speak: (String) -> Unit) {
    val title = s(if (on) R.string.on_read else R.string.kun_read)
    val listen = s(R.string.listen)
    val readings = (if (on) e.f[3] else e.f[7]).split('、')
        .map { it to readingKana(it) }.filter { it.second.isNotBlank() }
    Row(fill, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
        Label(title,14,Gray,true)
        if (readings.isEmpty()) Label("—", 17, Gray)
        else FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            readings.forEach { (raw, kana) ->
                ListenButton(kana, "$title $kana $listen", speak, if (on) "$raw ($kana)" else raw)
            }
        }
    }
}

@Composable
fun OriginCard(entry: Entry) = key(entry.glyph) {
    val origin = entry.origin
    val mnemonic = entry.mnemonic
    if (origin != null || mnemonic != null) {
        var expanded by rememberSaveable { mutableStateOf(origin != null) }
        var related by rememberSaveable { mutableStateOf("") }
        var showTip by rememberSaveable { mutableStateOf(false) }
        val toggle = s(if (expanded) R.string.ui_fold else R.string.ui_expand)
        Column(fill.background(Sky, round(16)).padding(horizontal = 16.dp)) {
            Row(fill.heightIn(min = 48.dp).clickable(onClickLabel = toggle) { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically) {
                Label(origin?.let { "글자의 유래 · ${it.kind}" } ?: "창작 암기법", 15, Blue, true, Modifier.weight(1f))
                Label(toggle, 13, Blue)
            }
            if (expanded) {
                if (origin != null) {
                    Label(origin.description, 16)
                    if (entry.glyph == "自") NoseHistory()
                    OriginSource(origin)
                    if (origin.related.isNotEmpty()) {
                        Row(fill, verticalAlignment = Alignment.CenterVertically) {
                            Label("함께 보기", 13, Gray, true, Modifier.weight(1f))
                            origin.related.forEach { c ->
                                val glyph = c.toString()
                                TextButton(onClick = { related = if (related == glyph) "" else glyph }) {
                                    Label(glyph, 21, Blue, related == glyph, jp = true)
                                }
                            }
                        }
                        origins[related]?.let { other ->
                            Column(fill.background(Fog, round(12)).padding(12.dp)) {
                                Label("$related · ${other.kind}", 14, Blue, true)
                                Label(other.description)
                                OriginSource(other)
                            }
                        }
                    }
                }
                if (mnemonic != null) {
                    if (origin != null) {
                        TextButton(onClick = { showTip = !showTip }) {
                            Label(if (showTip) "창작 암기법 닫기" else "창작 암기법 보기", 14, Blue)
                        }
                    }
                    if (origin == null || showTip) Label(mnemonic, 15, modifier = Modifier.padding(bottom = 14.dp))
                }
            }
        }
    }
}

@Composable
private fun OriginSource(origin: KanjiOrigin) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    var failed by remember(origin) { mutableStateOf(false) }
    TextButton(onClick = {
        failed = runCatching { uri.openUri(origin.url) }.isFailure
    }) { Label("출처 · ${origin.source}  ↗", 13, Blue, true) }
    if (failed) Label("브라우저를 열 수 없어요.", 13, Gray)
}

// Simplified teaching sketches of selected forms, not facsimiles.
@Composable
private fun NoseHistory() {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    val ink = Ink
    Column(fill.padding(top = 12.dp).clip(round(12)).background(Fog).clickable {
        failed = runCatching { uri.openUri("https://chardb.iis.sinica.edu.tw/evolution.jsp?cid=20028") }.isFailure
    }.padding(10.dp), horizontalAlignment = center) {
        Line {
            listOf("갑골문", "금문", "소전", "현재").forEachIndexed { i, title ->
                if (i > 0) Label("›", 17, Gray)
                Column(Modifier.weight(1f), horizontalAlignment = center) {
                    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                        if (i == 3) Label("自", 30, ink, jp = true)
                        else Canvas(Modifier.size(32.dp)) {
                            val unit = size.minDimension / 32f
                            fun stroke(vararg xy: Int) {
                                val points = xy.toList().chunked(2).map { androidx.compose.ui.geometry.Offset(it[0]*unit, it[1]*unit) }
                                drawPoints(points, androidx.compose.ui.graphics.PointMode.Polygon, ink, 1.8f*unit,
                                    androidx.compose.ui.graphics.StrokeCap.Round)
                            }
                            when (i) {
                                0 -> {
                                    stroke(12,2, 12,8, 5,25, 6,30)
                                    stroke(20,2, 20,8, 27,25, 26,30)
                                    stroke(12,8, 20,8)
                                    stroke(7,21, 16,18, 25,21)
                                    stroke(5,25, 16,23, 27,25)
                                }
                                1 -> {
                                    stroke(11,2, 11,8, 6,13, 8,27, 12,30, 20,30, 24,27, 26,13, 21,8, 21,2)
                                    stroke(11,8, 21,8)
                                    stroke(7,16, 25,16)
                                    stroke(8,23, 24,23)
                                }
                                else -> {
                                    stroke(7,2, 7,25, 10,29, 22,29, 25,25, 25,2)
                                    for (y in listOf(7,14,21)) stroke(7,y, 25,y)
                                }
                            }
                        }
                    }
                    Label(title, 12, Gray)
                }
            }
        }
        Label(if (failed) "브라우저를 열 수 없어요." else "간략도 · 중앙연구원 원문 보기 ↗", 12, Blue,
            modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable fun Lesson(e:Entry,speak:(String)->Unit, components: @Composable () -> Unit) {
    Label(e.glyph,84,jp=true)
    Label(e.meaning,23,bold=true)
    components()
    if (!e.expanded && e.glyph !in compositions) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
        e.parts.split(" + ").forEachIndexed { i,part ->
            if(i>0) Label("+",22,Gray)
            Label(part,if(part.length==1) 32 else 16,Ink,false,
                Modifier.background(Fog,round(15)).padding(horizontal=20.dp,vertical=10.dp),true)
        }
    }
    OriginCard(e)
    Panel {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ReadingRow(e, true, speak)
            if (e.expanded || e.hasKun) ReadingRow(e, false, speak)
        }
        val words = remember(e) {
            if (e.expanded) listOf(e.word(0,false)) + e.additionalWords
            else (0 until e.variantCount).flatMap { listOf(e.word(it,true), e.word(it,false)) }
        }
        Column(fill) {
            words.forEach { word ->
                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
                PitchExample(word, speak, fill)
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

    var level by rememberSaveable { mutableStateOf(st.groups[st.active].first().level) }
    var limit by rememberSaveable { mutableIntStateOf(15) }
    Row(fill.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf("N5","N4","N3","N2","N1").forEach { name ->
            FilterChip(level==name,{level=name;limit=15},{Text(name)})
        }
    }
    val selected = remember(level, st.catalog) { st.groups.indices.filter { st.groups[it].first().level == level } }
    val target = selected.minBy(st::rounds)
    val glyphs = remember(level,st.catalog) { st.entries.filter { it.level == level } }
    val solved = remember(level,st.progress.scores,st.progress.reviews) {
        glyphs.count { e -> e.kinds.any {
            val id = Item(e,it).id
            (st.progress.scores[id]?.correct ?: 0) > 0 || (st.progress.reviews[id]?.level ?: 0) > 0
        } }
    }
    val mix = st.studied.count { it.level >= level }.coerceAtMost(20)
    if(incomplete) Action(s(R.string.resume)){resume()}
    if(misses.isNotEmpty()) Action(s(R.string.wrong_review,misses.size),Sky,Blue){review()}
    Panel(Sky) {
        Label(s(R.string.level_progress,level,solved,glyphs.size),16,bold=true)
        Meter(solved.toFloat()/glyphs.size)
        Label(if (solved == glyphs.size) s(R.string.badge_ready,level)
            else s(R.string.badge_left,level,glyphs.size-solved),14,Blue,true)
    }
    var practiceMode by rememberSaveable { mutableStateOf(false) }
    Row(fill, horizontalArrangement=gap) {
        FilterChip(!practiceMode, { practiceMode=false }, { Text(s(R.string.ui_lessons)) })
        FilterChip(practiceMode, { practiceMode=true }, { Text(s(R.string.ui_practice)) })
    }
    if (practiceMode) {
        Action(s(R.string.mock,level)){practice(st.levelTest(level,false))}
        if(mix>0) Action(s(R.string.mix,level,mix),CardSurface,Blue){practice(st.levelTest(level,true))}

        Panel {
            Line {
                Label(s(R.string.endless), 19, bold = true)
                Label(s(R.string.record, st.progress.bestStreak), 13, Blue)
            }
            val count = st.studied.size
            Label(if (count == 0) s(R.string.endless_empty) else s(R.string.endless_info, count), 14, Gray)
            if (count > 0) Action(s(R.string.start_endless), onClick = endless)
        }
        Action(s(R.string.tile_practice, titles[target])) { practice(st.tilePractice(group=target)) }
        Action(s(R.string.contrast_practice), Sky, Blue) { practice(st.contrastPractice()) }

    } else {
        selected.take(limit).forEachIndexed { number,i ->
            val items=st.groups[i]
            Row(fill.clip(round(20)).background(CardSurface).clickable {open(i)}.padding(18.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=gap) {
                Badge((number+1).toString().padStart(2,'0'))
                Column(Modifier.weight(1f)) {
                    Label(titles[i],17,bold=true)
                    Label(items.joinToString("  "){it.glyph},15,Gray)
                }
                Label(s(R.string.rounds,st.rounds(i)),12,Gray)
            }
        }
        if(limit<selected.size) Action(s(R.string.more),Sky,Blue){limit+=15}
    }
    var info by rememberSaveable { mutableStateOf(false) }
    TextButton({info=!info}) { Text(s(if(info) R.string.hide else R.string.info)) }
    if(info) {
        Label(s(R.string.scope),14,Gray,modifier=fill)
        Label(s(R.string.adaptive_info),14,Gray,modifier=fill)
        Label(s(R.string.license),14,Gray,modifier=fill)
    }
}

@Composable
fun ColumnScope.Mastery(st: StudyState, entry: Entry, day: Long, practice: () -> Unit) {
    val types = stringArrayResource(R.array.types)
    Panel(Sky) {
        Label(s(R.string.mastery, st.mastered(entry), entry.kinds.size), 18, Blue, true)
        Label(s(R.string.mastery_rule), 14, Gray)
        entry.kinds.forEach { kind ->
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
