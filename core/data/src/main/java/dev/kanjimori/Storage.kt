package dev.kanjimori.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import dev.kanjimori.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity
data class Snapshot(@PrimaryKey val id: Int, val payload: String)

@Dao
interface ProgressDao {
    @Query("SELECT payload FROM Snapshot WHERE id = 1")
    suspend fun read(): String?

    @Upsert
    suspend fun write(value: Snapshot)
}

@Database(entities = [Snapshot::class], version = 1, exportSchema = false)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun progress(): ProgressDao
}

private val Context.settings by preferencesDataStore("settings")
private val lastTab = intPreferencesKey("last_tab")

class LocalStudyRepository(private val context: Context, private val lessons: Int) : StudyRepository {
    private val dao by lazy {
        Room.databaseBuilder(context, StudyDatabase::class.java, "study.db").build().progress()
    }

    override suspend fun load() = withContext(Dispatchers.IO) {
        val catalog = context.resources.openRawResource(lessons).bufferedReader().useLines { rows ->
            Catalog(rows.filter(String::isNotBlank).map { Entry(it.split('|')) }.toList())
        }
        val tab = context.settings.data.first()[lastTab] ?: 0
        val saved = dao.read()
        val progress = if (saved != null) Json.decodeFromString<Progress>(saved)
        else {
            val imported = importLegacy(context.getSharedPreferences("quiz-v1", 0).all, catalog)
            save(imported)
            imported
        }
        val migrated = progress.touchOnly()
        if (migrated !== progress) save(migrated)
        StudyState(catalog, migrated, tab)
    }

    override suspend fun save(progress: Progress) = withContext(Dispatchers.IO) {
        // One commit covers both the answer and its scheduling/statistics effects.
        dao.write(Snapshot(1, Json.encodeToString(progress)))
    }

    override suspend fun selectTab(tab: Int) {
        context.settings.edit { it[lastTab] = tab }
    }
}

fun importLegacy(old: Map<String, *>, catalog: Catalog): Progress {
    fun int(key: String) = old[key] as? Int ?: 0
    fun tokens(key: String) = (old[key] as? String).orEmpty().split(',').filter(String::isNotEmpty)
    fun score(key: String) = Score(int(key), int("ok$key"))
    val ids = tokens("queue")
    val session = if (ids.all { touchToken(it).substringBefore(':') in catalog.bank }) {
        Session(ids, tokens("answers").take(ids.size), int("group"), int("seed"), (old["tiles"] as? String).orEmpty())
    } else Session()
    return Progress(
        session = session,
        reviews = (catalog.bank.keys + catalog.entries.map { it.glyph + "6" }).filter { "due$it" in old }.associateWith {
            Review(int("level$it"), old["due$it"] as Long, old["miss$it"] == true)
        },
        visits = catalog.entries.mapNotNull { e ->
            (old["view" + e.glyph] as? Long)?.let { e.glyph to it }
        }.toMap(),
        daily = old.keys.filter { it.startsWith("day") }.associate { it.drop(3).toLong() to score(it) },
        types = (0..6).associateWith { score("type" + it) },
        rounds = catalog.groups.indices.associateWith { int("round$it") }
    ).touchOnly()
}

// Saved tokens are glyph + stable type code, optionally followed by :example.
private fun touchToken(token: String): String {
    val id = token.substringBefore(':')
    return if (id.endsWith('6')) id.dropLast(1) + Kind.Tiles.code + token.removePrefix(id) else token
}

fun Progress.touchOnly(): Progress {
    val ids = session.ids.map(::touchToken)
    val pending = session.marathon?.retries.orEmpty()
    val retired = (scores.keys + reviews.keys + variants.keys).filter { it.endsWith('6') }
    if (retired.isEmpty() && 6 !in types && ids == session.ids &&
        pending.keys.none { it != touchToken(it) } && previous.values.none { list -> list.any { it.endsWith('6') } })
        return this

    fun Score.plusAttempts(other: Score?) = Score(total + (other?.total ?: 0), correct + (other?.correct ?: 0))
    val combined = scores.toMutableMap()
    val schedules = reviews.toMutableMap()
    val examples = variants.toMutableMap()
    for (old in retired) {
        val id = touchToken(old)
        combined.remove(old)?.let { combined[id] = it.plusAttempts(combined[id]) }
        val review = schedules.remove(old)
        val existing = schedules[id]
        // Keep unresolved mistakes first, otherwise preserve the earlier review.
        val preferOld = review != null && (existing == null ||
            if (existing.missed != review.missed) review.missed else review.due < existing.due)
        if (preferOld) schedules[id] = checkNotNull(review)
        val variant = examples.remove(old)
        if (preferOld || id !in examples) examples[id] = variant ?: 0
    }
    val mergedTypes = types.toMutableMap()
    val tiles = Kind.Tiles.code
    mergedTypes.remove(6)?.let { mergedTypes[tiles] = it.plusAttempts(mergedTypes[tiles]) }
    val retries = mutableMapOf<String, Int>()
    for ((key, due) in pending) {
        val token = touchToken(key)
        retries[token] = minOf(retries[token] ?: due, due)
    }
    return copy(session = session.copy(ids = ids, marathon = session.marathon?.copy(retries = retries)),
        scores = combined, reviews = schedules, variants = examples, types = mergedTypes,
        previous = previous.mapValues { (_, list) -> list.map(::touchToken).distinct() })
}

// Same envelope for document exports and the one-time ADB migration.
object StudyBackup {
    private const val maxBytes = 8 * 1024 * 1024

    fun encode(progress: Progress): ByteArray {
        val payload = Json.encodeToString(progress)
        return """{"format":"kanjimori-v1","progress":$payload}""".encodeToByteArray()
            .also { require(it.size <= maxBytes) }
    }

    fun read(input: java.io.InputStream, catalog: Catalog): Progress {
        val bytes = java.io.ByteArrayOutputStream()
        val block = ByteArray(8192)
        while (true) {
            val n = input.read(block)
            if (n < 0) break
            require(bytes.size() + n <= maxBytes)
            bytes.write(block, 0, n)
        }
        val root = Json.parseToJsonElement(bytes.toByteArray().decodeToString(throwOnInvalidSequence = true))
            as kotlinx.serialization.json.JsonObject
        require(root["format"] == kotlinx.serialization.json.JsonPrimitive("kanjimori-v1"))
        val p = Json.decodeFromString<Progress>(root.getValue("progress").toString()).touchOnly()
        require(p.visits.isNotEmpty() || p.daily.values.any { it.total > 0 } ||
            p.session.ids.isNotEmpty() || p.reviews.isNotEmpty() || p.scores.isNotEmpty())
        require((p.rootWins + p.rootMisses).all(catalog.roots::valid))
        val days = 0L..365000L
        val glyphs = catalog.entries.map { it.glyph }.toSet()
        require(p.visits.all { it.key in glyphs && it.value in days })
        require(p.daily.keys.all { it in days } && p.types.keys.all { it in 0..5 })
        require(p.rounds.all { it.key in catalog.groups.indices && it.value >= 0 })
        require(p.previous.all { (i, ids) -> i in catalog.groups.indices && ids.all { it in catalog.bank } })
        require(p.scores.keys.all { it in catalog.bank } && p.bestStreak >= 0)
        require((p.daily.values + p.types.values + p.scores.values).all {
            it.total in 0..20000000 && it.correct in 0..it.total
        })
        require(p.reviews.all { (id, r) ->
            id in catalog.bank && r.level >= 0 && r.due in days && (r.lastDay ?: 0L) in days &&
                r.stability in 0.0..36500.0 && r.difficulty in 0.0..10.0
        })
        require(p.variants.all { (id, v) -> v in 0 until catalog.bank.getValue(id).e.variantCount })
        fun valid(token: String): Boolean {
            val item = catalog.resolve(token)
            return item.variant in 0 until item.e.variantCount && item.token == token
        }
        val s = p.session
        require(s.group == -1 || s.group in catalog.groups.indices)
        require(s.ids.size <= catalog.bank.size * 2 && s.ids.all(::valid))
        require(s.answers.size <= s.ids.size && s.answers.all { it.length <= 512 })
        if (s.tiles.isNotEmpty()) {
            val q = catalog.resolve(s.ids[s.answers.size])
            require(q.kind == Kind.Tiles && s.tiles.length <= q.answer.length &&
                s.tiles.all { it in '0'..'7' } && s.tiles.toSet().size == s.tiles.length)
        }
        s.marathon?.let { m ->
            require(s.ids.size == 1 && p.visits.isNotEmpty() && m.total in 0..20000000 &&
                m.hits in 0..m.total && m.best in 0..m.hits && m.streak in 0..m.best)
            require(m.retries.all { (token, due) -> valid(token) && due in 0..m.total + 4 })
        }
        return p
    }
}
