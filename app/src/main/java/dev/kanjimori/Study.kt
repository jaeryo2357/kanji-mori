package dev.kanjimori

import android.net.Uri
import android.util.AtomicFile
import dev.kanjimori.data.StudyBackup
import dev.kanjimori.designsystem.R as Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.kanjimori.data.LocalStudyRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltAndroidApp
class KanjiApplication : Application()

@Module
@InstallIn(SingletonComponent::class)
object StudyModule {
    @Provides @Singleton
    fun repository(@ApplicationContext context: Context): StudyRepository =
        LocalStudyRepository(context, R.raw.lessons)
}

data class BackupState(
    val busy: Boolean = false, val preview: Progress? = null, val message: Int? = null,
    val exported: Long = 0, val canUndo: Boolean = false
)

@HiltViewModel
class StudyViewModel @Inject constructor(repository: StudyRepository, @ApplicationContext private val context: Context) : ViewModel() {
    private val store = StudyStore(repository)
    val state = store.state
    private val events = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val failed = MutableStateFlow(false)
    val error = failed.asStateFlow()

    init {
        viewModelScope.launch {
            attempt { store.load() }
            for (event in events) {
                event()
            }
        }
    }

    private suspend fun attempt(block: suspend () -> Unit) {
        try {
            block()
            failed.value = false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            android.util.Log.e("Study", "Study storage failure", error)
            failed.value = true
        }
    }

    fun retry() { viewModelScope.launch { attempt { store.load() } } }
    fun send(event: Intent) {
        if (!backup.value.busy && backup.value.preview == null)
            events.trySend { attempt { store.dispatch(event, LocalDate.now().toEpochDay()) } }
    }

    private val prefs = context.getSharedPreferences("backup", 0)
    private val undo = AtomicFile(context.filesDir.resolve("before-restore.json"))
    private val transfer = MutableStateFlow(BackupState(
        exported = prefs.getLong("exported", 0), canUndo = undo.baseFile.exists()
    ))
    val backup = transfer.asStateFlow()

    private fun runTransfer(errorText: Int, job: suspend (BackupState, StudyState) -> BackupState) {
        val old = transfer.value
        if (old.busy) return
        transfer.value = old.copy(busy = true, message = null)
        events.trySend {
            transfer.value = try {
                job(old.copy(message = null), checkNotNull(state.value))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                old.copy(message = errorText, preview = null)
            }
        }
    }

    fun export(uri: Uri) = runTransfer(Strings.string.backup_write_error) { old, st ->
        withContext(Dispatchers.IO) {
            val bytes = StudyBackup.encode(st.progress)
            StudyBackup.read(bytes.inputStream(), st.catalog)
            checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
            val now = System.currentTimeMillis()
            prefs.edit().putLong("exported", now).apply()
            old.copy(exported = now, message = Strings.string.backup_saved)
        }
    }

    fun preview(uri: Uri?) = runTransfer(Strings.string.backup_read_error) { old, st ->
        withContext(Dispatchers.IO) {
            val stream = if (uri == null) undo.openRead() else checkNotNull(context.contentResolver.openInputStream(uri))
            old.copy(preview = stream.use { StudyBackup.read(it, st.catalog) })
        }
    }

    fun cancelPreview() { if (!backup.value.busy) transfer.value = transfer.value.copy(preview = null) }

    fun confirmRestore() = runTransfer(Strings.string.backup_restore_error) { old, st ->
        val incoming = checkNotNull(old.preview)
        val keep = st.progress != incoming && st.progress != Progress() &&
            (st.progress.visits.isNotEmpty() || st.progress.daily.isNotEmpty() || st.session.ids.isNotEmpty() ||
                st.progress.reviews.isNotEmpty() || st.progress.scores.isNotEmpty())
        if (keep) withContext(Dispatchers.IO) {
            val bytes = StudyBackup.encode(st.progress)
            StudyBackup.read(bytes.inputStream(), st.catalog)
            val out = undo.startWrite()
            try {
                out.write(bytes)
                undo.finishWrite(out)
            } catch (e: Exception) {
                undo.failWrite(out)
                throw e
            }
            check(undo.openRead().use { it.readBytes() }.contentEquals(bytes))
        }
        store.restore(incoming)
        old.copy(preview = null, canUndo = keep || old.canUndo, message = Strings.string.backup_restored)
    }
}
