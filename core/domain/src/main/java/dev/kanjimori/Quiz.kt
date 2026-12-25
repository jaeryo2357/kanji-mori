package dev.kanjimori

import kotlin.random.Random
import kotlin.math.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Item @JvmOverloads constructor(val e: Entry, val kind: Kind, val variant: Int = 0) {
    // Keep the review identity stable. A saved quiz additionally identifies its exact example.
    val id get() = e.glyph + kind.code
    val token get() = if (variant == 0) id else "$id:$variant"
    // Both added clozes use the first extra pair, first its on word then its other word.
    val word get() = if (kind == Kind.Sentence && variant > 0) e.word(1, variant == 1)
        else e.word(variant, kind == Kind.On)
    val translation get() = e.sentence(variant, true)
    val maskedWord get() = if (e.expanded) e.focus.takeIf { s -> s.any { it != '□' } } else null
    val glyphHint get() = if (e.expanded) listOfNotNull(maskedWord, word.reading).joinToString(" · ") else ""
    val prompt get() = when (kind) {
        Kind.Meaning -> e.glyph
        Kind.Glyph -> if (e.expanded) e.meaning + "\n" + glyphHint else e.meaning
        Kind.On -> if (e.expanded) e.glyph else word.text
        Kind.Sentence -> if (e.expanded) maskedWord ?: word.gloss else e.sentence(variant)
        else -> if (e.expanded) word.text + "\n" + word.gloss else word.text
    }
    val answer get() = when (kind) {
        Kind.Meaning -> e.meaning
        Kind.Glyph -> e.glyph
        Kind.On -> if (e.expanded) e.onSounds.first() else word.reading
        Kind.Sentence -> if (e.expanded) e.glyph else if (variant == 0) e.f[14] else word.text
        else -> word.reading
    }
    val sound get() = when {
        e.expanded && kind == Kind.On -> answer
        !e.expanded && kind == Kind.Sentence && variant == 0 -> e.f[18]
        else -> word.reading
    }

    fun choices(all: List<Entry>, seed: Int): List<String> {
        val rng = Random(seed)
        if (e.expanded && kind != Kind.Tiles) {
            val wrong = linkedSetOf<String>()
            val start = rng.nextInt(all.size)
            for (i in all.indices) {
                val entry = all[(start + i) % all.size]
                if (entry.glyph == e.glyph || entry.meaning == e.meaning) continue
                val option = when (kind) {
                    Kind.Glyph, Kind.Sentence -> entry.glyph
                    Kind.Meaning -> entry.meaning
                    Kind.On -> entry.onSounds.first()
                    else -> entry.word(0, false).reading
                }
                if (option != "—" && option != answer && !(kind == Kind.On && option in e.onSounds)) wrong += option
                if (wrong.size == 10) break
            }
            return (wrong.shuffled(rng).take(3) + answer).shuffled(rng)
        }
        val original = all.take(89)
        if (kind == Kind.Sentence) {
            val alternatives = original.filter { it.glyph != e.glyph }.map { it.word(0, false).text }.shuffled(rng)
            val familiar = if (variant == 0) e.f.subList(15, 18) else
                (0 until e.variantCount).map { e.word(it, variant == 1).text }
            val wrong = (familiar.shuffled(rng).take(2) + alternatives).distinct().filterNot { it == answer }
            return (wrong.take(3) + answer).shuffled(rng)
        }
        if (kind == Kind.Tiles) {
            val fillers = "むしすやかもりおこいきなはらつたんゆ".filterNot { it in answer }
            return (answer.toList() + fillers.toList().shuffled(rng).take(8-answer.length))
                .shuffled(rng).map { it.toString() }
        }
        val near = similarSets.firstOrNull { e.glyph in it }.orEmpty()
        val pool = original.shuffled(rng).sortedByDescending { it.glyph in near }
        val others = if(kind==Kind.On && e.glyph=="休" && variant==0)
            listOf("きょうじつ","きゅうにち","きょじつ")
        else {
            val candidates = pool.map { Item(it, kind, rng.nextInt(it.variantCount)).answer }
                .distinct().filterNot { it == answer }
            if (kind == Kind.On || kind == Kind.Kun)
                candidates.sortedBy { abs(it.length - answer.length) }
            else candidates
        }
        return (others.take(3)+answer).shuffled(rng)
    }
    fun explain(selected: String, all: List<Entry>): String {
        if (e.expanded) return when (kind) {
            Kind.On -> e.glyph + " · " + e.kana + "\n" + word.label
            Kind.Glyph, Kind.Meaning -> e.glyph + " · " + e.meaning + "\n" + e.hint
            else -> word.label
        }
        val detail = when(kind) {
            Kind.Meaning,Kind.Glyph -> e.hint
            Kind.On,Kind.Kun,Kind.Tiles -> word.label
            Kind.Sentence -> prompt.replace("（　）",answer)+"\n"+translation
        }
        if (selected == answer || kind !in listOf(Kind.Meaning, Kind.Glyph)) return detail
        val other = all.find { Item(it,kind).answer == selected } ?: return detail
        return other.glyph+"  "+other.meaning+"   /   "+e.glyph+"  "+e.meaning+"\n"+detail
    }
}

// Inverse smoothed accuracy gives unseen types a chance and prioritizes recent errors.
private fun Progress.weight(q: Item): Double {
    val score = scores[q.id] ?: Score()
    val errorRate = (score.total - score.correct + 1.0) / (score.total + 2.0)
    return 0.2 + 4 * errorRate * errorRate + if (reviews[q.id]?.missed == true) 2.0 else 0.0
}

private fun Progress.pick(pool: List<Item>, rng: Random): Item {
    val q = pool.minBy { -ln(1.0 - rng.nextDouble()) / weight(it) }
    if (q.kind == Kind.Meaning || q.kind == Kind.Glyph || q.e.variantCount == 1) return q
    val indexes = (0 until q.e.variantCount).filterNot { it == variants[q.id] }
    return q.copy(variant = indexes.random(rng))
}

private fun Entry.questions() = kinds.map { Item(this, it) }

fun StudyState.newCourse(group: Int, rng: Random = Random.Default): List<Item> {
    val entries = groups[group]
    val last = progress.previous[group].orEmpty()
    val pool = entries.flatMap { it.questions() }
    val chosen = mutableListOf<Item>()
    fun add(options: List<Item>) {
        val unused = options.filter { q -> chosen.none { it.id == q.id } }
        val fresh = unused.filterNot { it.id in last }
        chosen += progress.pick(fresh.ifEmpty { unused }, rng)
    }
    entries.shuffled(rng).forEach { add(it.questions()) }
    repeat(minOf(3, entries.size)) {
        val eligible = pool.filter { q -> chosen.count { it.e == q.e } < 2 }
        val missing = eligible.filter { q -> chosen.none { it.kind == q.kind } }
        add(if (it == 0 && missing.any { q -> q.id !in last }) missing else eligible)
    }
    val result = chosen.shuffled(rng).toMutableList()
    for (i in 1 until result.size) {
        if (result[i].e == result[i-1].e) {
            val j = (i+1 until result.size).firstOrNull { result[it].e != result[i].e } ?: continue
            java.util.Collections.swap(result, i, j)
        }
    }
    return result
}

private fun Marathon.graded(q: Item, ok: Boolean): Marathon {
    val chain = if (ok) streak + 1 else 0
    return copy(total = total + 1, hits = hits + if (ok) 1 else 0, streak = chain,
        best = maxOf(best, chain), retries = if (ok) retries - q.token else retries + (q.token to total + 4))
}

private val similarSets = listOf("休体木本", "林森木本", "上下中小", "日目白百", "人入八大",
    "左右友外", "土十千午", "天大本木", "間聞見目", "語読話書", "月円日明")

class Catalog(val entries: List<Entry>) {
    fun resolve(token: String): Item {
        val q = bank.getValue(token.substringBefore(':'))
        return q.copy(variant = token.substringAfter(':', "0").toInt())
    }
    val groups = entries.take(25).chunked(5) + entries.drop(25).take(64).chunked(6) +
        entries.drop(89).groupBy { it.level }.values.flatMap { level ->
            val parts = level.chunked(6).toMutableList()
            if (parts.size > 1 && parts.last().size < 3) {
                val tail = parts.removeAt(parts.lastIndex)
                val prev = parts.removeAt(parts.lastIndex)
                parts.add(prev.take(4))
                parts.add(prev.drop(4) + tail)
            }
            parts
        }
    val roots by lazy { RootBook(entries) }
    val bank = entries.flatMap { it.questions() }.associateBy { it.id }
    init {
        require(entries.isNotEmpty() && entries.distinctBy { it.glyph }.size == entries.size)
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
    val queue = session.ids.map(catalog::resolve)
    val answers get() = session.answers
    val incomplete get() = session.marathon?.let { !it.ended } ?: (answers.size < queue.size)
    val studied get() = entries.filter { it.glyph in progress.visits }

    fun endlessQuestion(rng: Random = Random.Default, run: Marathon = Marathon()): Item {
        val pending = run.retries.minByOrNull { it.value }
        if (pending != null && pending.value <= run.total) return catalog.resolve(pending.key)
        val blocked = run.retries.keys.map { it.substringBefore(':') }.toSet()
        val available = studied.flatMap { it.questions() }.filterNot { it.id in blocked }
        val previous = queue.lastOrNull()
        val different = available.filter { it.e != previous?.e }
        return progress.pick(different.ifEmpty { available.filter { it.id != previous?.id } }, rng)
    }
    private fun lastExample(q: Item) = q.copy(variant = progress.variants[q.id] ?: 0)
    val misses get() = progress.reviews.filterValues { it.missed }.keys.mapNotNull(catalog.bank::get).map(::lastExample)
    fun due(day: Long) = progress.reviews.filterValues { it.due <= day }.keys.mapNotNull(catalog.bank::get).map(::lastExample)
    fun viewed(e: Entry, day: Long) = progress.visits[e.glyph] == day
    fun rounds(i: Int) = progress.rounds[i] ?: 0
    fun mastered(e: Entry) = e.kinds.count {
        val review = progress.reviews[Item(e, it).id]
        review != null && !review.missed && review.level >= 2
    }

    fun levelTest(level: String, cumulative: Boolean, rng: Random = Random.Default): List<Item> {
        val scope = entries.filter { if (cumulative) it.level >= level else it.level == level }
        val candidates = if (cumulative) scope.filter { it.glyph in progress.visits } else scope
        return candidates.shuffled(rng).take(20).mapIndexed { i, e ->
            val types = listOf(Kind.Meaning, Kind.Glyph, Kind.Kun, Kind.Sentence, Kind.Tiles)
            if (cumulative) progress.pick(e.questions(), rng)
            else progress.pick(listOf(Item(e, types[i % types.size])), rng)
        }
    }

    fun tilePractice(rng: Random = Random.Default, group: Int = active): List<Item> = groups[group].shuffled(rng).map {
        progress.pick(listOf(Item(it, Kind.Tiles)), rng)
    }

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

    fun replay(items: List<Item>): List<Item> = items.shuffled().map {
        progress.pick(listOf(it.copy(variant = 0)), Random.Default)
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
    data class Begin(val items: List<Item>, val group: Int = -1, val seed: Int = Random.nextInt(),
        val endless: Boolean = false) : Intent
    data class More(val seed: Int) : Intent
    data class Finish(val seed: Int) : Intent
    data class Visit(val entry: Entry) : Intent
    data class Tiles(val value: String, val position: Int) : Intent
    data class Submit(val question: Item, val choice: String, val position: Int) : Intent
    data class RootAnswer(val id: String, val choice: String) : Intent
    data class Tab(val index: Int) : Intent
}

fun StudyState.reduce(event: Intent, day: Long): StudyState {
    val p = progress
    return when (event) {
        is Intent.RootAnswer -> {
            if (!catalog.roots.valid(event.id) || event.choice !in catalog.roots.glyphs) return this
            val glyph = event.id.drop(1)
            val ok = event.choice == glyph
            copy(progress = p.copy(
                rootWins = if (ok) p.rootWins + event.id else p.rootWins,
                rootMisses = if (ok) p.rootMisses - event.id else p.rootMisses + event.id,
                visits = p.visits + (glyph to day),
                daily = p.daily + (day to (p.daily[day] ?: Score()).add(ok))
            ))
        }
        is Intent.Tab -> copy(tab = event.index)
        is Intent.Begin -> {
            if (event.items.isEmpty()) return this
            val run = if (event.endless) Marathon() else null
            val next = Session(event.items.map { it.token }, group = event.group, seed = event.seed, marathon = run)
            val history = if (event.group in groups.indices)
                p.previous + (event.group to event.items.map { it.id }) else p.previous
            copy(progress = p.copy(session = next, previous = history,
                variants = p.variants + event.items.associate { it.id to it.variant }))
        }
        is Intent.More -> {
            val run = session.marathon ?: return this
            if (session.seed != event.seed || run.ended || answers.isEmpty()) return this
            val q = endlessQuestion(Random(event.seed), run)
            copy(progress = p.copy(session = Session(listOf(q.token), seed = event.seed + 1, marathon = run),
                variants = p.variants + (q.id to q.variant)))
        }
        is Intent.Finish -> {
            val run = session.marathon ?: return this
            if (session.seed != event.seed || run.ended) return this
            copy(progress = p.copy(session = session.copy(marathon = run.copy(ended = true))))
        }
        is Intent.Visit -> copy(progress = p.copy(visits = p.visits + (event.entry.glyph to day)))
        is Intent.Tiles -> {
            if (event.position != answers.size || queue.getOrNull(event.position)?.kind != Kind.Tiles) return this
            copy(progress = p.copy(session = session.copy(tiles = event.value)))
        }
        is Intent.Submit -> {
            if (session.marathon?.ended == true) return this
            val q = event.question
            if (event.position != answers.size || queue.getOrNull(event.position) != q) return this
            val choice = event.choice
            if (q.kind == Kind.Tiles && (choice.isBlank() || choice.length != q.answer.length)) return this
            val ok = q.answer == choice
            val review = (p.reviews[q.id] ?: Review()).grade(day, ok)
            val type = q.kind.code
            val i = session.group
            val finished = event.position == queue.lastIndex && i in groups.indices
            val run = session.marathon?.graded(q, ok)
            copy(progress = p.copy(
                session = session.copy(answers = answers + choice, tiles = "", marathon = run),
                scores = p.scores + (q.id to (p.scores[q.id] ?: Score()).add(ok)),
                bestStreak = maxOf(p.bestStreak, run?.best ?: 0),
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

    suspend fun restore(progress: Progress) {
        val next = checkNotNull(mutable.value).copy(progress = progress)
        repository.save(progress)
        mutable.value = next
    }

    // The ViewModel delivers intents serially. Publish only committed changes.
    suspend fun dispatch(event: Intent, day: Long) {
        val old = checkNotNull(mutable.value)
        val next = old.reduce(event, day)
        if (old.progress != next.progress) repository.save(next.progress)
        if (old.tab != next.tab) repository.selectTab(next.tab)
        mutable.value = next
    }
}
