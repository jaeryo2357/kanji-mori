package dev.kanjimori

import kotlin.random.Random
import kotlin.math.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Item(val e: Entry, val kind: Kind) {
    val id get() = e.glyph + kind.code
    val prompt get() = when(kind) {
        Kind.Meaning -> e.glyph
        Kind.Glyph -> e.meaning
        Kind.On -> e.f[4]
        Kind.Kun, Kind.Tiles, Kind.Recall -> e.f[8]
        Kind.Sentence -> e.f[12]
    }
    val answer get() = when(kind) {
        Kind.Meaning -> e.meaning
        Kind.Glyph -> e.glyph
        Kind.On -> e.f[5]
        Kind.Kun, Kind.Tiles, Kind.Recall -> e.f[9]
        Kind.Sentence -> e.f[14]
    }
    val sound get() = when(kind) {
        Kind.Sentence -> e.f[18]
        Kind.On -> e.f[5]
        else -> e.f[9]
    }
    fun choices(all: List<Entry>, seed: Int): List<String> {
        if (kind == Kind.Recall) return emptyList()
        val rng = Random(seed)
        if (kind == Kind.Sentence) return e.f.subList(14,18).shuffled(rng)
        if (kind == Kind.Tiles) {
            val fillers = "むしすやかもりおこいきなはらつたんゆ".filterNot { it in answer }
            return (answer.toList() + fillers.toList().shuffled(rng).take(8-answer.length))
                .shuffled(rng).map { it.toString() }
        }
        val near = similarSets.firstOrNull { e.glyph in it }.orEmpty()
        val pool = all.shuffled(rng).sortedByDescending { it.glyph in near }
        val others = if(kind==Kind.On && e.glyph=="休")
            listOf("きょうじつ","きゅうにち","きょじつ")
        else pool.map { Item(it,kind).answer }.distinct().filterNot { it == answer }
        return (others.take(3)+answer).shuffled(rng)
    }
    fun explain(selected: String, all: List<Entry>): String {
        val detail = when(kind) {
            Kind.Meaning,Kind.Glyph -> e.hint
            Kind.On -> e.example(4)
            Kind.Kun,Kind.Tiles,Kind.Recall -> e.example(8)
            Kind.Sentence -> prompt.replace("（　）",answer)+"\n"+e.f[13]
        }
        if (selected == answer || kind !in listOf(Kind.Meaning, Kind.Glyph)) return detail
        val other = all.find { Item(it,kind).answer == selected } ?: return detail
        return other.glyph+"  "+other.meaning+"   /   "+e.glyph+"  "+e.meaning+"\n"+detail
    }
}

fun course(group: List<Entry>, round: Int): List<Item> {
    val out = mutableListOf<Item>()
    val mix = listOf(Kind.Meaning,Kind.Glyph,Kind.On,Kind.Tiles,Kind.Kun)
    for(i in group.indices) out += Item(group[i],mix[(i+round)%5])
    out += Item(group[round%group.size], Kind.Sentence)
    if (group.size >= 4) {
        val first = group[0]
        out.add(2, Item(first, if (out[0].kind == Kind.On) Kind.Kun else Kind.On))
        out.add(4, Item(first, if (out[0].kind == Kind.Tiles) Kind.Glyph else Kind.Tiles))
    }
    return out.distinct()
}


private val similarSets = listOf("休体木本", "林森木本", "上下中小", "日目白百", "人入八大",
    "左右友外", "土十千午", "天大本木", "間聞見目", "語読話書", "月円日明")

fun String.hiragana() = java.text.Normalizer.normalize(trim(), java.text.Normalizer.Form.NFKC)
    .map { if (it in 'ァ'..'ヶ') it - 96 else it }.joinToString("")

class Catalog(val entries: List<Entry>) {
    val groups = entries.take(25).chunked(5) + entries.drop(25).chunked(6)
    val bank = entries.flatMap { e -> Kind.entries.map { Item(e, it) } }.associateBy { it.id }
    init {
        require(entries.isNotEmpty() && bank.size == entries.size * Kind.entries.size)
    }
}

interface StudyRepository {
    suspend fun load(): StudyState
    suspend fun save(progress: Progress)
    suspend fun selectTab(tab: Int)
}

data class StudyState(val catalog: Catalog, val progress: Progress, val tab: Int = 0) {
    val entries get() = catalog.entries
    val groups get() = catalog.groups
    val session get() = progress.session
    val queue = session.ids.map(catalog.bank::getValue)
    val answers get() = session.answers
    val incomplete get() = answers.size < queue.size
    val misses get() = catalog.bank.values.filter { progress.reviews[it.id]?.missed == true }
    fun due(day: Long) = catalog.bank.values.filter { (progress.reviews[it.id]?.due ?: Long.MAX_VALUE) <= day }
    fun viewed(e: Entry, day: Long) = progress.visits[e.glyph] == day
    fun rounds(i: Int) = progress.rounds[i] ?: 0
    fun mastered(e: Entry) = Kind.entries.count {
        val review = progress.reviews[Item(e, it).id]
        review != null && !review.missed && review.level >= 2
    }

    fun recallPractice(): List<Item> = groups[active].map { Item(it, Kind.Recall) }

    fun contrastPractice(): List<Item> {
        val candidates = similarSets.filter { set -> set.all { glyph -> "$glyph" + Kind.Glyph.code in catalog.bank } }
        val set = candidates.shuffled().maxByOrNull { group ->
            group.sumOf { glyph ->
                val review = progress.reviews["$glyph" + Kind.Glyph.code]
                when {
                    review == null -> 1L
                    review.missed -> 3L
                    else -> 0L
                }
            }
        } ?: return emptyList()
        return set.map { catalog.bank.getValue("$it" + Kind.Glyph.code) }.shuffled()
    }

    val active get() = if (incomplete && session.group in groups.indices) session.group else groups.indices.minBy(::rounds)
}

// FSRS-4.5, binary grading (Again / Good), target retention 0.9.
// https://github.com/open-spaced-repetition/awesome-fsrs/wiki/The-Algorithm
private val legacyDays = listOf(0, 1, 3, 7, 14, 30, 60)

fun Review.grade(day: Long, correct: Boolean): Review {
    if (correct && day < due) return this
    val legacy = legacyDays[level.coerceIn(legacyDays.indices)]
    val s = stability.takeIf { it > 0 } ?: legacy.toDouble()
    val d = difficulty.takeIf { it > 0 } ?: 5.1618
    val elapsed = (day - (lastDay ?: (due - legacy))).coerceAtLeast(0)
    val r = (1 + 19.0 / 81 * elapsed / s.coerceAtLeast(0.1)).pow(-0.5)
    val nextD = when {
        s == 0.0 -> if (correct) 5.1618 else 5.1618 + 2 * 1.2298
        elapsed == 0L && missed -> d
        else -> 0.031 * 5.1618 + 0.969 * (d + if (correct) 0.0 else 2 * 0.8975)
    }.coerceIn(1.0, 10.0)
    val nextS = when {
        s == 0.0 -> if (correct) 3.7145 else 0.4872
        elapsed == 0L && missed -> s
        correct -> s * (1 + exp(1.6474) * (11 - d) * s.pow(-0.1367) * expm1(1.0461 * (1 - r)))
        else -> min(s, 2.1072 * d.pow(-0.0793) * ((s + 1).pow(0.3246) - 1) * exp(1.587 * (1 - r)))
    }.coerceIn(0.1, 36500.0)
    // Failed cards remain available immediately, then return tomorrow after correction.
    val interval = when {
        !correct -> 0
        missed && elapsed == 0L -> 1
        else -> nextS.roundToInt().coerceAtLeast(1)
    }
    return Review(if (correct) level + 1 else 0, day + interval, !correct, nextS, nextD, day)
}

sealed interface Intent {
    data class Begin(val items: List<Item>, val group: Int = -1, val seed: Int = Random.nextInt()) : Intent
    data class Visit(val entry: Entry) : Intent
    data class Tiles(val value: String, val position: Int) : Intent
    data class Submit(val question: Item, val choice: String, val position: Int) : Intent
    data class Tab(val index: Int) : Intent
}

fun StudyState.reduce(event: Intent, day: Long): StudyState {
    val p = progress
    return when (event) {
        is Intent.Tab -> copy(tab = event.index)
        is Intent.Begin -> {
            if (event.items.isEmpty()) return this
            copy(progress = p.copy(session = Session(event.items.map { it.id }, group = event.group, seed = event.seed)))
        }
        is Intent.Visit -> copy(progress = p.copy(visits = p.visits + (event.entry.glyph to day)))
        is Intent.Tiles -> {
            if (event.position != answers.size || queue.getOrNull(event.position)?.kind != Kind.Tiles) return this
            copy(progress = p.copy(session = session.copy(tiles = event.value)))
        }
        is Intent.Submit -> {
            val q = event.question
            if (event.position != answers.size || queue.getOrNull(event.position) != q) return this
            val choice = if (q.kind == Kind.Recall) event.choice.hiragana() else event.choice
            if (q.kind == Kind.Recall && (choice.isBlank() || choice.any { it !in 'ぁ'..'ゖ' && it != 'ー' })) return this
            val ok = q.answer == choice
            val review = (p.reviews[q.id] ?: Review()).grade(day, ok)
            val type = q.kind.code
            val i = session.group
            val finished = event.position == queue.lastIndex && i in groups.indices
            copy(progress = p.copy(
                session = session.copy(answers = answers + choice, tiles = ""),
                reviews = p.reviews + (q.id to review),
                visits = p.visits + (q.e.glyph to day),
                daily = p.daily + (day to (p.daily[day] ?: Score()).add(ok)),
                types = p.types + (type to (p.types[type] ?: Score()).add(ok)),
                rounds = if (finished) p.rounds + (i to rounds(i) + 1) else p.rounds
            ))
        }
    }
}

class StudyStore(private val repository: StudyRepository) {
    private val mutable = MutableStateFlow<StudyState?>(null)
    val state = mutable.asStateFlow()

    suspend fun load() { mutable.value = repository.load() }

    // The ViewModel delivers intents serially. Publish only committed changes.
    suspend fun dispatch(event: Intent, day: Long) {
        val old = checkNotNull(mutable.value)
        val next = old.reduce(event, day)
        if (old.progress != next.progress) repository.save(next.progress)
        if (old.tab != next.tab) repository.selectTab(next.tab)
        mutable.value = next
    }
}
