package dev.kanjimori

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import android.view.Window
import android.content.res.Configuration
import androidx.activity.SystemBarStyle
import androidx.core.view.WindowCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.delay
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import dagger.hilt.android.AndroidEntryPoint
import dev.kanjimori.designsystem.R

private enum class Appearance {
    SYSTEM, LIGHT, DARK;

    fun dark(systemDark: Boolean) = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

internal fun Window.syncBarIcons(dark: Boolean) {
    WindowCompat.getInsetsController(this, decorView).apply {
        isAppearanceLightStatusBars = !dark
        isAppearanceLightNavigationBars = !dark
    }
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private lateinit var player: Pronunciation
    override fun onCreate(savedInstanceState: Bundle?) {
        val settings = getSharedPreferences("appearance", MODE_PRIVATE)
        val saved = settings.getString("theme", null)
        val initial = Appearance.entries.firstOrNull { it.name == saved } ?: Appearance.SYSTEM
        val darkAtLaunch = initial.dark(resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES)
        setTheme(if (darkAtLaunch) android.R.style.Theme_Material_NoActionBar
            else android.R.style.Theme_Material_Light_NoActionBar)
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT,
            android.graphics.Color.TRANSPARENT) { darkAtLaunch }
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val model by viewModels<StudyViewModel>()
        player = Pronunciation(this)
        setContent {
            var appearance by remember { mutableStateOf(initial) }
            val dark = appearance.dark(isSystemInDarkTheme())
            SideEffect { window.syncBarIcons(dark) }
            KanjiTheme(dark) {
                val state by model.state.collectAsStateWithLifecycle()
                val error by model.error.collectAsStateWithLifecycle()
                if (error) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Button(onClick = model::retry) { Text("학습 기록을 불러오지 못했어요. 다시 시도") }
                    }
                } else if (state == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else PitchScope(dev.kanjimori.R.raw.pitches) {
                    CompositionLocalProvider(LocalPlayback provides player.indicator) {
                        App(requireNotNull(state), model, appearance, { selected ->
                            appearance = selected
                            settings.edit().putString("theme", selected.name).apply()
                        }, player)
                    }
                }
            }
        }
    }
    override fun onStop() {
        player.stop()
        super.onStop()
    }
    override fun onDestroy() {
        player.close()
        super.onDestroy()
    }
}


@Composable
private fun App(current: StudyState, model: StudyViewModel, appearance: Appearance,
                changeAppearance: (Appearance) -> Unit, player: Pronunciation) {
    val speak = player::speak
    val send = model::send
    // Retained NavEntry content must read the latest committed state.
    val st by rememberUpdatedState(current)
    val selectedTheme by rememberUpdatedState(appearance)
    var explorer by rememberSaveable { mutableStateOf<String?>(null) }
    explorer?.let { key -> RootExplorer(st,key,send) { explorer=null } }
    val tab = st.tab
    fun select(i: Int) = send(Intent.Tab(i))
    var page by rememberSaveable { mutableStateOf("tabs") }
    var unit by rememberSaveable { mutableIntStateOf(0) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    // The position immediately after the last question represents a completed result.
    var cursor by rememberSaveable { mutableIntStateOf(0) }
    var day by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val reminder = remember(context) { DailyReminder(context) }
    val days = remember(st.progress.daily, day) { studyDays(st.progress.daily, day) }
    val studiedToday = (st.progress.daily[day]?.total ?: 0) > 0
    LaunchedEffect(day, studiedToday) { reminder.updateStudy(day, studiedToday) }
    LaunchedEffect(reminder) { if (reminder.enabled) reminder.schedule() }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    val answerCount = st.answers.size
    var starting by remember { mutableStateOf<Intent.Begin?>(null) }
    LaunchedEffect(st.session, starting) {
        if (starting?.seed == st.session.seed) {
            starting = null
            cursor = 0
            page = "quiz"
        }
    }
    LaunchedEffect(page, st.session.seed) {
        if (page == "quiz" && st.queue.isEmpty()) page = "tabs"
    }
    val names=stringArrayResource(R.array.nav)
    val titles=stringArrayResource(R.array.courses)
    val top=page=="tabs"
    val state=rememberScrollState()
    LaunchedEffect(Unit) {
        while(true) {
            day=LocalDate.now().toEpochDay()
            delay(10000)
        }
    }
    LaunchedEffect(tab,page,index,cursor,st.session.seed,st.session.marathon?.ended) { state.scrollTo(0) }
    LaunchedEffect(page,cursor,answerCount,st.session.marathon?.ended) {
        if(page=="quiz" && answerCount>cursor && st.session.marathon?.ended != true) {
            delay(320)
            state.animateScrollTo(state.maxValue)
        }
    }
    fun back() {
        when {
            page=="lesson" && index>0 -> index--
            !top -> page="tabs"
            else -> select(0)
        }
    }
    fun open(i:Int) { unit=i; index=0; page="lesson" }
    fun start(items:List<Item>,i:Int=-1, endless: Boolean = false) {
        if(items.isEmpty()) return
        if (starting != null) return
        val event = Intent.Begin(items, i, endless = endless)
        starting = event
        send(event)
    }
    fun ask(action:()->Unit) { if(st.incomplete) pending=action else action() }
    fun startCourse(i:Int) { start(st.newCourse(i),i) }
    fun detail(e:Entry) { index=st.entries.indexOf(e); page="detail" }
    BackHandler(top && tab!=0) { back() }
    if(pending!=null) AlertDialog(onDismissRequest={pending=null},
        title={Text(s(R.string.replace))},text={Text(s(R.string.replace_desc))},
        confirmButton={TextButton({pending?.invoke();pending=null}){Text(s(R.string.new_quiz))}},
        dismissButton={TextButton({pending=null}){Text(s(R.string.cancel))}})

    fun resume() { cursor = if (st.session.marathon != null) 0 else st.answers.size; page = "quiz" }
    fun mistakes() = ask { start(st.misses.shuffled()) }
    Scaffold(containerColor=if(top) Fog else CardSurface,contentWindowInsets=WindowInsets.safeDrawing,
        bottomBar={
            if(top) NavigationBar(containerColor=CardSurface,tonalElevation=0.dp) {
                val icons=listOf(Icons.Default.Home,Icons.Default.PlayArrow,Icons.Default.List,Icons.Default.DateRange)
                names.forEachIndexed { i,name ->
                    NavigationBarItem(selected=tab==i,onClick={select(i)},
                        icon={Icon(icons[i],null)},label={Text(name)},
                        colors=NavigationBarItemDefaults.colors(selectedIconColor=Blue,selectedTextColor=Blue,
                            indicatorColor=Sky,unselectedIconColor=Gray,unselectedTextColor=Gray))
                }
            } else if (page == "lesson") {
                val last = index == st.groups[unit].lastIndex
                val shown = index
                FixedAction {
                    Action(s(if (last) R.string.quiz else R.string.next_entry), enabled = starting == null) {
                        if (page == "lesson" && index == shown) {
                            if (last) startCourse(unit) else index++
                        }
                    }
                }
            } else if (page == "quiz" && cursor in st.answers.indices &&
                cursor in st.queue.indices && st.session.marathon?.ended != true) {
                val pos = cursor
                val seed = st.session.seed
                val run = st.session.marathon
                val correct = st.queue[pos].answer == st.answers[pos]
                FixedAction {
                    Action(s(if (run == null && pos == st.queue.lastIndex) R.string.results else R.string.next),
                        if (correct) Green else Red,
                        if (correct) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onError) {
                        if (page == "quiz" && cursor == pos && st.session.seed == seed && pos in st.answers.indices) {
                            if (run == null) cursor = pos + 1 else send(Intent.More(seed))
                        }
                    }
                }
            }
        }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).imePadding(),contentAlignment=Alignment.TopCenter) {
            NavDisplay(
                backStack = if (top) listOf("tabs") else listOf("tabs", page),
                onBack = { back() },
                entryProvider = { route ->
                    NavEntry(route) {
                        val snapshot = st
                        val queue = snapshot.queue
                        val answers = snapshot.answers
                        if (route == "quiz" && queue.isEmpty()) return@NavEntry
                        // A shorter retry can be committed before the navigation effect runs.
                        // Bind rendering and callbacks to one session and its answered prefix.
                        val run = snapshot.session.marathon
                        val pos = if (run != null) 0 else cursor.coerceIn(0, minOf(answers.size, queue.size))
                        val finished = route == "quiz" && (run?.ended ?: (pos == queue.size))
                        if (page == route) key(snapshot.tab, pos, index, snapshot.session.seed, finished) {
                            Column(Modifier.widthIn(max=600.dp).fillMaxWidth().verticalScroll(state)
                                .padding(horizontal=20.dp,vertical=16.dp),
                                horizontalAlignment=center,verticalArrangement=Arrangement.spacedBy(16.dp)) {
                                if(route != "tabs" && route != "settings" && !finished) Line {
                                    IconButton({back()}) { Icon(Icons.Default.ArrowBack,s(R.string.back)) }
                                    when(page) {
                                        "quiz" -> {
                                            if (run == null) {
                                                Box(Modifier.weight(1f).padding(horizontal=10.dp)) {
                                                    Meter(answers.size.toFloat()/queue.size)
                                                }
                                                Label((pos+1).toString()+" / "+queue.size,14,Gray,true)
                                            } else {
                                                Label(s(R.string.endless_count, run.total + 1 - answers.size), 16, Blue, true)
                                            }
                                        }
                                        "lesson" -> Label(titles[unit]+"   "+(index+1)+" / "+st.groups[unit].size,14,Gray,true)
                                        else -> Label(s(R.string.dictionary),16,bold=true)
                                    }
                                    IconButton({page="tabs"}){ Icon(Icons.Default.Close,s(R.string.close)) }
                                }
                                when(page) {
                                    "tabs" -> when(st.tab) {
                                        0 -> HomeScreen(st, day, ::resume, ::open,
                                            { ask { start(st.due(day)) } },
                                            { ask { startCourse(st.active) } }, ::select, ::detail, { DailyHeader() }) { TrophyHeader(st, day, days) }
                                        1 -> StudyScreen(st, ::resume, ::mistakes,
                                            { ask { start(listOf(st.endlessQuestion()), endless = true) } }, { items -> ask { start(items) } }) { ask { open(it) } }
                                        2 -> {
                                            Row(fill, horizontalArrangement = gap) {
                                                FilterChip(explorer == null, { explorer = null }, { Text(s(R.string.dictionary)) })
                                                FilterChip(explorer != null, { explorer = "" }, { Text(s(R.string.ui_roots)) })
                                            }
                                            DictionaryScreen(st, ::detail)
                                        }
                                        3 -> {
                                            StatisticsScreen(st, day, ::mistakes) {
                                                Line {
                                                    Label(s(R.string.stats),26,bold=true,modifier=Modifier.weight(1f))
                                                    IconButton({ page="settings" }) {
                                                        Icon(Icons.Default.Settings,s(R.string.ui_settings),tint=Ink)
                                                    }
                                                }
                                                TrophyHeader(st, day, days)
                                            }
                                            BackupPanel(model, st.progress)
                                        }
                                    }
                                    "settings" -> {
                                        Row(fill, verticalAlignment=Alignment.CenterVertically, horizontalArrangement=gap) {
                                            IconButton({ back() }) { Icon(Icons.Default.ArrowBack,s(R.string.back)) }
                                            Label(s(R.string.ui_settings),22,bold=true)
                                        }
                                        AppearancePanel(selectedTheme, changeAppearance)
                                        VoicePanel(player)
                                        PitchSettings()
                                    }
                                    "lesson" -> {
                                        val list=st.groups[unit]
                                        val e=list[index]
                                        LaunchedEffect(e) { send(Intent.Visit(e)) }
                                        Meter((index+1f)/list.size)
                                        Lesson(e,speak) { RootLink(st,e) { explorer=it } }
                                        if(index<list.lastIndex) TextButton({startCourse(unit)}){Text(s(R.string.quiz_only))}
                                    }
                                    "detail" -> {
                                        val entry = st.entries[index]
                                        Lesson(entry, speak) { RootLink(st,entry) { explorer=it } }
                                        Mastery(st, entry, day) {
                                            ask { start(st.replay(listOf(Item(entry, Kind.Tiles)))) }
                                        }
                                    }
                                    "quiz" -> if (finished) {
                                        queue.map { it.e }.distinctBy { it.radical }.firstOrNull { entry ->
                                            snapshot.catalog.roots.groups.getValue(entry.radical).count {
                                                it.glyph in snapshot.progress.visits
                                            } >= 3
                                        }?.let { entry ->
                                            TextButton({ explorer=entry.radical }) {
                                                Text("공통점 발견 · ${entry.radical} 부수 모아 보기 ›")
                                            }
                                        }
                                        Results(snapshot, { items ->
                                            val group = snapshot.session.group
                                            if (group in snapshot.groups.indices &&
                                                queue.zip(answers).all { (q, answer) -> q.answer == answer }) {
                                                startCourse(group)
                                            } else start(items)
                                        }) { page = "tabs"; select(0) }
                                    } else {
                                        val question = queue[pos]
                                        val seed = snapshot.session.seed
                                        fun isCurrent() = page == "quiz" && st.session.seed == seed && cursor == pos
                                        if (run != null) {
                                            TextButton({ if (isCurrent()) send(Intent.Finish(seed)) }) {
                                                Text(s(R.string.stop_run))
                                            }
                                        }
                                        Quiz(snapshot, { if (isCurrent()) send(Intent.Tiles(it, pos)) },
                                            queue, pos, answers, speak,
                                            { if (isCurrent()) send(Intent.Submit(question, it, pos)) })
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun FixedAction(content: @Composable () -> Unit) {
    Surface(color = CardSurface, shadowElevation = 3.dp) {
        Box(fill.windowInsetsPadding(WindowInsets.safeDrawing.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)), contentAlignment = Alignment.Center) {
            Box(Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun BackupPanel(model: StudyViewModel, current: Progress) {
    val ui by model.backup.collectAsStateWithLifecycle()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(model::export)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let(model::preview)
    }
    Panel {
        Label(s(R.string.backup_title), 19, bold = true)
        val date = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
        Label(if (ui.exported == 0L) s(R.string.backup_none) else
            s(R.string.backup_date, date.format(java.util.Date(ui.exported))), 14, Gray)
        Label(s(R.string.backup_hint), 14, Gray)
        if (ui.busy) LinearProgressIndicator(modifier = fill)
        ui.message?.let { Label(s(it), 14, Blue, true) }
        Action(s(R.string.backup_export), enabled = !ui.busy) {
            create.launch("KanjiMori-${LocalDate.now()}.json")
        }
        Action(s(R.string.backup_import), Sky, Blue, enabled = !ui.busy) {
            open.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        }
        if (ui.canUndo) TextButton({ model.preview(null) }, enabled = !ui.busy) {
            Text(s(R.string.backup_undo))
        }
    }
    ui.preview?.let { incoming ->
        AlertDialog(onDismissRequest = model::cancelPreview,
            title = { Text(s(R.string.backup_preview)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = gap) {
                    Summary(s(R.string.backup_current), current)
                    Summary(s(R.string.backup_incoming), incoming)
                    Label(s(R.string.backup_warning), 14, Gray)
                }
            },
            confirmButton = {
                TextButton(model::confirmRestore, enabled = !ui.busy) { Text(s(R.string.backup_apply)) }
            },
            dismissButton = {
                TextButton(model::cancelPreview, enabled = !ui.busy) { Text(s(R.string.cancel)) }
            })
    }
}

@Composable
private fun Summary(title: String, p: Progress) {
    val days = p.daily.filterValues { it.total > 0 }
    val last = days.keys.maxOrNull()?.let { LocalDate.ofEpochDay(it).toString() } ?: "—"
    Label(title, 15, Blue, true)
    Label(s(R.string.backup_counts, days.size, days.values.sumOf { it.total.toLong() },
        p.reviews.values.count { it.missed }, last), 14)
}

@Composable
private fun AppearancePanel(current: Appearance, change: (Appearance) -> Unit) {
    val options = stringArrayResource(dev.kanjimori.R.array.appearance_modes)
    Panel {
        Label(s(dev.kanjimori.R.string.appearance), 18, bold = true)
        SingleChoiceSegmentedButtonRow(fill) {
            Appearance.entries.forEachIndexed { i, choice ->
                SegmentedButton(
                    selected = current == choice, onClick = { change(choice) },
                    shape = SegmentedButtonDefaults.itemShape(i, Appearance.entries.size)
                ) { Text(options[i]) }
            }
        }
    }
}
