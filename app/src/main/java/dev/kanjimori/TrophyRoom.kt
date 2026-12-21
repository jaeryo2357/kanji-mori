package dev.kanjimori

import android.content.Intent as SendIntent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream
import kotlinx.coroutines.*

private val lemon = Color(0xFFFFE57E)
private val night = Color(0xFF211758)

@Composable private fun Cup(width: Int, unlocked: Boolean = true) {
    Canvas(Modifier.width(width.dp).aspectRatio(600f / 520f)) {
        val c = drawContext.canvas.nativeCanvas
        c.save()
        c.scale(size.width / 600f, size.height / 520f)
        if (!unlocked) c.saveLayerAlpha(0f, 0f, 600f, 520f, 65)
        c.drawCup()
        if (!unlocked) c.restore()
        c.restore()
    }
}

@Composable internal fun TrophyHeader(st: StudyState, day: Long, days: Days) {
    val daily = st.progress.daily
    val stats = remember(daily, day) { cabinet(daily, day, days) }
    var show by rememberSaveable { mutableStateOf(false) }
    val next = stats.next
    val target = answerAwards.firstOrNull { it > stats.correct }
    val hint = when {
        next != null -> s(R.string.streak_goal, next - days.streak)
        target != null -> s(R.string.hit_goal, target - stats.correct)
        else -> s(R.string.all_earned)
    }
    val action = s(R.string.trophies)
    Column(fill.clip(round(24)).background(Brush.linearGradient(listOf(night, Color(0xFF5735CA))))
        .clickable(onClickLabel = action) { show = true }.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Line {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (days.total == 0) {
                    Label(s(R.string.day_start), 20, Color.White, true)
                    Label(s(R.string.new_days), 13, Color(0xFFEAF0FF))
                } else {
                    Label(s(R.string.day_count, days.elapsed), 14, Color(0xFFEAF0FF), true)
                    Label(s(R.string.streak_title, days.streak), 29, lemon, true)
                    Label(s(when {
                        days.done -> R.string.today_done
                        days.streak > 0 -> R.string.today_todo
                        else -> R.string.today_again
                    }), 13, Color.White)
                }
            }
            Cup(96)
        }
        if (next != null) Box(fill.height(6.dp).clip(round(6)).background(Color.White.copy(alpha = 0.22f))) {
            Box(Modifier.fillMaxWidth(days.streak.toFloat() / next).height(6.dp).background(lemon, round(6)))
        }
        Line {
            Label(hint, 13, Color(0xFFEAF0FF), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            Label(s(R.string.trophy_count, stats.earned, streakAwards.size + answerAwards.size), 13, lemon, true)
        }
    }
    if (show) Dialog(onDismissRequest = { show = false }) {
        Column(fill.clip(round(24)).background(CardSurface).verticalScroll(rememberScrollState())
            .padding(16.dp), verticalArrangement = gap) {
            Line {
                Label(s(R.string.trophies), 21, bold = true, modifier = Modifier.weight(1f))
                TextButton({ show = false }) { Text(s(R.string.cup_close)) }
            }
            if (days.total > 0) CardPreview(stats)
            else Label(s(R.string.new_days), 14, Gray)
            Label(s(R.string.prize_info), 13, Gray)
            Awards(s(R.string.best_title, stats.best), streakAwards, stats.best.toLong(), R.string.streak_reward)
            RootAwards(st)
            Awards(s(R.string.hits_title, stats.correct), answerAwards, stats.correct, R.string.hit_reward)
        }
    }
}

@Composable private fun Awards(title: String, levels: List<Int>, achieved: Long, text: Int) {
    Label(title, 16, bold = true)
    levels.chunked(3).forEach { row ->
        Row(fill, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { n ->
                val won = achieved >= n
                val status = s(if (won) R.string.earned else R.string.locked)
                Column(Modifier.weight(1f).background(if (won) night else Fog, round(14))
                    .semantics(mergeDescendants = true) { contentDescription = status }
                    .padding(vertical = 8.dp), horizontalAlignment = center) {
                    Cup(48, won)
                    Label(s(text, n), 13, if (won) lemon else Gray, true)
                }
            }
        }
    }
}

internal fun Bitmap.writePng(stream: OutputStream) = stream.use {
    check(compress(Bitmap.CompressFormat.PNG, 100, it))
}

@Composable private fun CardPreview(stats: Cabinet) {
    val context = LocalContext.current
    val d = stats.days
    var record by rememberSaveable(d.streak) { mutableStateOf(d.streak == 0) }
    val scope = rememberCoroutineScope()
    val image by produceState<Bitmap?>(null, stats, record) {
        value = null
        value = withContext(Dispatchers.Default) { awardCard(context, stats, record) }
    }
    var busy by remember { mutableStateOf(false) }
    fun notify(id: Int) = Toast.makeText(context, id, Toast.LENGTH_SHORT).show()
    fun export(uri: Uri?, bitmap: Bitmap) {
        busy = true
        scope.launch {
            try {
                val share = withContext(Dispatchers.IO) {
                    if (uri != null) {
                        bitmap.writePng(checkNotNull(context.contentResolver.openOutputStream(uri)))
                        null
                    } else {
                        val dir = File(context.cacheDir, "trophy-cards").apply { mkdirs() }
                        dir.listFiles()?.filter { it.lastModified() < System.currentTimeMillis() - 86400000L }
                            ?.forEach { it.delete() }
                        val file = File.createTempFile("KanjiMori-", ".png", dir)
                        bitmap.writePng(file.outputStream())
                        FileProvider.getUriForFile(context, context.packageName + ".trophy", file)
                    }
                }
                if (share == null) notify(R.string.card_saved)
                else context.startActivity(SendIntent.createChooser(SendIntent(SendIntent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(SendIntent.EXTRA_STREAM, share)
                    addFlags(SendIntent.FLAG_GRANT_READ_URI_PERMISSION)
                }, null))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notify(R.string.card_error)
            } finally { busy = false }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        busy = false
        if (uri != null) export(uri, image ?: awardCard(context, stats, record))
    }
    if (d.streak in 1 until stats.best) Line {
        TextButton({ record = false }, enabled = !busy && record) { Text(s(R.string.streak_label)) }
        TextButton({ record = true }, enabled = !busy && !record) { Text(s(R.string.best_label)) }
    }
    val picture = image
    val desc = s(if (record) R.string.best_title else R.string.streak_title, if (record) stats.best else d.streak) +
        ", " + s(R.string.card_info, d.elapsed, d.total)
    Box(fill.aspectRatio(0.8f).clip(round(18)).background(night), contentAlignment = Alignment.Center) {
        if (picture == null) CircularProgressIndicator(color = lemon)
        else Image(picture.asImageBitmap(), desc, Modifier.fillMaxSize())
    }
    Row(fill, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton({
            busy = true
            try { save.launch("KanjiMori.png") } catch (_: Exception) { busy = false; notify(R.string.card_error) }
        }, Modifier.weight(1f), enabled = !busy && picture != null, contentPadding = PaddingValues(6.dp)) {
            Text(s(R.string.card_save))
        }
        Button({ if (picture != null) export(null, picture) }, Modifier.weight(1f),
            enabled = !busy && picture != null) { Text(s(R.string.card_share)) }
    }
}
