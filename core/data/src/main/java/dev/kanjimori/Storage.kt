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
