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
        StudyState(catalog, progress, tab)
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
    val session = if (ids.all { it in catalog.bank }) {
        Session(ids, tokens("answers").take(ids.size), int("group"), int("seed"), (old["tiles"] as? String).orEmpty())
    } else Session()
    return Progress(
        session = session,
        reviews = catalog.bank.keys.filter { "due$it" in old }.associateWith {
            Review(int("level$it"), old["due$it"] as Long, old["miss$it"] == true)
        },
        visits = catalog.entries.mapNotNull { e ->
            (old["view" + e.glyph] as? Long)?.let { e.glyph to it }
        }.toMap(),
        daily = old.keys.filter { it.startsWith("day") }.associate { it.drop(3).toLong() to score(it) },
        types = Kind.entries.associate { it.code to score("type" + it.code) },
        rounds = catalog.groups.indices.associateWith { int("round$it") }
    )
}
