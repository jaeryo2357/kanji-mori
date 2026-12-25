package dev.kanjimori

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.roundToInt

internal enum class Music(val label: Int, val gain: Int?) {
    MIX(R.string.music_mix, null),
    DUCK(R.string.music_duck, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK),
    PAUSE(R.string.music_pause, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
}

internal data class VoiceOptions(val volume: Int = 100, val speed: Int = 10, val music: Music = Music.DUCK) {
    val rate get() = speed / 10f
    fun params() = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume / 100f) }
}

internal class Pronunciation(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("pronunciation", Context.MODE_PRIVATE)
    var options by mutableStateOf(VoiceOptions(
        prefs.getInt("volume",100).coerceIn(0,100),
        prefs.getInt("speed",10).coerceIn(5,15),
        Music.entries.firstOrNull { it.name == prefs.getString("music",null) } ?: Music.DUCK
    ))
        private set

    private val main = Handler(Looper.getMainLooper())
    private val audio = requireNotNull(app.getSystemService(AudioManager::class.java))
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private var focus: AudioFocusRequest? = null
    private var sequence = 0L
    val indicator = PlaybackIndicator()
    private var source: Any? = null
    private var active: String? = null
    private var ready = false
    private var closed = false
    private val timeout = Runnable { stop() }
    private val listener = object : UtteranceProgressListener() {
        override fun onStart(id: String) {
            main.post { if (active == id) indicator.active = source }
        }
        override fun onDone(id: String) = finish(id)
        override fun onStop(id: String, interrupted: Boolean) = finish(id)
        @Deprecated("Legacy TTS callback")
        override fun onError(id: String) = finish(id, true)
        override fun onError(id: String, errorCode: Int) = finish(id, true)
    }
    private val engine: TextToSpeech = TextToSpeech(app) { status -> main.post { initialize(status) } }

    private fun initialize(status: Int) {
        if (closed || status != TextToSpeech.SUCCESS) return
        ready = engine.setLanguage(Locale.JAPAN) >= 0 &&
            engine.setAudioAttributes(attrs) == TextToSpeech.SUCCESS &&
            engine.setOnUtteranceProgressListener(listener) == TextToSpeech.SUCCESS
    }

    fun update(value: VoiceOptions) {
        if (options == value) return
        stop()
        options = value
        prefs.edit().putInt("volume",value.volume).putInt("speed",value.speed)
            .putString("music",value.music.name).apply()
    }

    private fun message(res: Int) = Toast.makeText(app,res,Toast.LENGTH_SHORT).show()
    private fun unavailable() = message(dev.kanjimori.designsystem.R.string.tts_missing)

    fun speak(text: String) {
        if (closed) return
        val settings = options
        if (settings.volume == 0) return message(R.string.voice_muted)
        if (!ready) return unavailable()
        // Reuse the same focus for rapid taps. Ignore callbacks from flushed utterances.
        val id = (++sequence).toString()
        indicator.active = null
        source = indicator.requested
        active = id
        main.removeCallbacks(timeout)
        main.postDelayed(timeout, 30000)
        val gain = settings.music.gain
        if (gain != null && focus == null) {
            lateinit var request: AudioFocusRequest
            request = AudioFocusRequest.Builder(gain).setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener({ change ->
                    if (focus === request && change < 0) stop()
                }, main).build()
            if (audio.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                release()
                return message(R.string.voice_busy)
            }
            focus = request
        }
        if (engine.setSpeechRate(settings.rate) != TextToSpeech.SUCCESS ||
            engine.speak(text,TextToSpeech.QUEUE_FLUSH,settings.params(),id) != TextToSpeech.SUCCESS) {
            stop()
            unavailable()
        }
    }

    private fun finish(id: String, error: Boolean = false) {
        main.post {
            if (active == id) {
                release()
                if (error) unavailable()
            }
        }
    }

    private fun release() {
        indicator.active = null
        source = null
        active = null
        main.removeCallbacks(timeout)
        val request = focus
        focus = null
        if (request != null) audio.abandonAudioFocusRequest(request)
    }

    fun stop() {
        if (active != null) engine.stop()
        release()
    }

    fun close() {
        closed = true
        stop()
        engine.shutdown()
    }
}

@Composable
internal fun VoicePanel(player: Pronunciation) {
    var open by rememberSaveable { mutableStateOf(false) }
    val current = player.options
    Panel {
        Line {
            Column(Modifier.weight(1f)) {
                Label(str(R.string.voice_title),17,bold=true)
                Label(str(R.string.voice_summary,current.volume,current.rate,str(current.music.label)),14,Gray)
            }
            TextButton({ open = true }) { Text(str(R.string.voice_edit)) }
        }
    }
    if (!open) return
    val dismiss = { player.stop(); open = false }
    AlertDialog(onDismissRequest=dismiss, title={ Text(str(R.string.voice_title)) },
        text={
            Column(Modifier.verticalScroll(rememberScrollState())) {
                VoiceSlider(str(R.string.voice_volume),str(R.string.voice_percent,current.volume),
                    current.volume,0..100,5) { player.update(current.copy(volume=it)) }
                VoiceSlider(str(R.string.voice_speed),str(R.string.voice_rate,current.rate),
                    current.speed,5..15,1) { player.update(current.copy(speed=it)) }
                Label(str(R.string.voice_music),16,bold=true)
                Column(Modifier.selectableGroup()) {
                    Music.entries.forEach { mode ->
                        val selected = mode == current.music
                        Row(fill.selectable(selected, role=Role.RadioButton,
                            onClick={ player.update(current.copy(music=mode)) }).heightIn(min=48.dp),
                            verticalAlignment=Alignment.CenterVertically, horizontalArrangement=gap) {
                            RadioButton(selected,null)
                            Label(str(mode.label))
                        }
                    }
                }
                Label(str(R.string.voice_note),13,Gray)
                Spacer(Modifier.height(12.dp))
                FilledTonalButton({ player.speak("きゅう、きゅうじつ") },fill,enabled=current.volume>0) {
                    Text(str(R.string.voice_preview))
                }
            }
        }, confirmButton={ TextButton(dismiss) { Text(str(R.string.voice_done)) } },
        dismissButton={ TextButton({ player.update(VoiceOptions()) }) { Text(str(R.string.voice_reset)) } })
}

@Composable
private fun VoiceSlider(title: String, value: String, number: Int, range: IntRange, step: Int,
                        update: (Int) -> Unit) {
    Line {
        Label(title,16,bold=true)
        Label(value,16,Blue,true)
    }
    Slider(number.toFloat(), { update((it / step).roundToInt() * step) },
        fill.semantics { contentDescription = title; stateDescription = value },
        valueRange=range.first.toFloat()..range.last.toFloat(),
        steps=(range.last-range.first)/step-1)
}
