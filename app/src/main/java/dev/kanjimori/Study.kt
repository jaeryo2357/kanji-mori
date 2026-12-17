package dev.kanjimori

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

@HiltViewModel
class StudyViewModel @Inject constructor(repository: StudyRepository) : ViewModel() {
    private val store = StudyStore(repository)
    val state = store.state
    private val events = Channel<Intent>(Channel.UNLIMITED)
    private val failed = MutableStateFlow(false)
    val error = failed.asStateFlow()

    init {
        viewModelScope.launch {
            attempt { store.load() }
            for (event in events) {
                attempt { store.dispatch(event, LocalDate.now().toEpochDay()) }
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
    fun send(event: Intent) { events.trySend(event) }
}
