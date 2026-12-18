package dev.kanjimori

import android.Manifest
import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent as AndroidIntent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource as s
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.*

internal data class Days(val elapsed: Long, val streak: Int, val total: Int, val done: Boolean)

internal fun studyDays(daily: Map<Long, Score>, today: Long): Days {
    val dates = daily.filter { (day, score) -> day <= today && score.total > 0 }.keys
    val first = dates.minOrNull() ?: return Days(0, 0, 0, false)
    val done = today in dates
    var cursor = if (done) today else today - 1
    var streak = 0
    while (cursor in dates) {
        cursor--
        streak++
    }
    return Days(today - first + 1, streak, dates.size, done)
}

internal fun nextReminder(now: ZonedDateTime, minutes: Int): ZonedDateTime {
    val time = LocalTime.of(minutes / 60, minutes % 60)
    val date = now.toLocalDate()
    val today = date.atTime(time).atZone(now.zone)
    return if (today.isAfter(now)) today else date.plusDays(1).atTime(time).atZone(now.zone)
}

private const val CHANNEL = "study_daily"
private const val ID = 302
private const val FIRE = "dev.kanjimori.DAILY"
private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

internal class DailyReminder(private val context: Context) {
    private val prefs = context.getSharedPreferences(CHANNEL, Context.MODE_PRIVATE)
    private val notifications = context.getSystemService(NotificationManager::class.java)!!
    private val alarms = context.getSystemService(AlarmManager::class.java)!!
    val enabled get() = prefs.getBoolean("enabled", false)
    val minutes get() = prefs.getInt("minutes", 20 * 60)
    fun allowed(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return false
        return notifications.areNotificationsEnabled() &&
            notifications.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun save(on: Boolean, at: Int) {
        prefs.edit().putBoolean("enabled", on).putInt("minutes", at).apply()
        if (on) notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.reminder), NotificationManager.IMPORTANCE_DEFAULT))
        else notifications.cancel(ID)
        schedule()
    }

    fun updateStudy(today: Long, done: Boolean) {
        prefs.edit().putLong("studied", if (done) today else -1L).apply()
        if (done) notifications.cancel(ID)
    }

    fun schedule() {
        val now = ZonedDateTime.now()
        val next = nextReminder(now, minutes)
        val intent = AndroidIntent(context, DailyReceiver::class.java).setAction(FIRE)
            .putExtra("day", next.toLocalDate().toEpochDay())
        val token = PendingIntent.getBroadcast(context, ID, intent, FLAGS)
        if (!enabled) alarms.cancel(token)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), token)
    }

    fun receive(intent: AndroidIntent) {
        if (!enabled) return
        val day = LocalDate.now().toEpochDay()
        schedule()
        if (intent.action != FIRE || intent.getLongExtra("day", -1) != day ||
            prefs.getLong("studied", -1) == day || prefs.getLong("sent", -1) == day || !allowed()) return
        val open = AndroidIntent(context, MainActivity::class.java)
            .addFlags(AndroidIntent.FLAG_ACTIVITY_CLEAR_TOP or AndroidIntent.FLAG_ACTIVITY_SINGLE_TOP)
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_daily)
            .setColor(context.getColor(R.color.kanji_blue))
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_body))
            .setContentIntent(PendingIntent.getActivity(context, ID, open, FLAGS))
            .setAutoCancel(true).build()
        try {
            notifications.notify(ID, notification)
            prefs.edit().putLong("sent", day).apply()
        } catch (_: SecurityException) {
            // Permission was withdrawn between the check and notify.
        }
    }
}

class DailyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: AndroidIntent) = DailyReminder(context).receive(intent)
}

@Composable
internal fun DailyHeader(daily: Map<Long, Score>, day: Long) {
    val context = LocalContext.current
    val reminder = remember(context) { DailyReminder(context) }
    val days = remember(daily, day) { studyDays(daily, day) }
    var show by rememberSaveable { mutableStateOf(false) }
    var granted by remember { mutableStateOf(reminder.allowed()) }
    var enabled by remember { mutableStateOf(reminder.enabled) }
    var minutes by remember { mutableIntStateOf(reminder.minutes) }
    var draft by rememberSaveable { mutableIntStateOf(minutes) }
    var on by rememberSaveable { mutableStateOf(enabled) }
    var blocked by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(reminder) {
        granted = reminder.allowed()
        if (granted) blocked = false
        onPauseOrDispose {}
    }
    fun save() {
        reminder.save(on, draft)
        enabled = on
        minutes = draft
        show = false
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = reminder.allowed()
        if (it && granted) save() else blocked = true
    }
    fun format(value: Int) = "%02d:%02d".format(value / 60, value % 60)
    Line {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
            Image(painterResource(R.drawable.kanji_mark), null,
                Modifier.size(46.dp).clip(round(14)).background(Blue))
            Label(s(dev.kanjimori.designsystem.R.string.brand), 21, bold = true, modifier = Modifier.weight(1f))
        }
        TextButton({
            draft = minutes
            on = enabled
            blocked = enabled && !granted
            show = true
        }) {
            Icon(Icons.Default.Notifications, null, Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(if (enabled && granted) s(R.string.reminder_on, format(minutes)) else s(R.string.reminder_off))
        }
    }
    Column(fill, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label(if (days.total == 0) s(R.string.day_start) else s(R.string.day_count, days.elapsed), 26, bold = true)
        if (days.total == 0) Label(s(R.string.new_days), 14, Gray)
        else {
            Label(s(R.string.streak_days, days.streak, days.total), 16, Blue, true)
            Label(s(when {
                days.done -> R.string.today_done
                days.streak > 0 -> R.string.today_todo
                else -> R.string.today_again
            }), 14, if (days.done) Green else Gray)
        }
    }
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text(s(R.string.reminder)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = gap) {
                Line {
                    Label(s(R.string.reminder), modifier = Modifier.weight(1f))
                    val description = s(R.string.reminder)
                    Switch(on, { on = it }, Modifier.semantics { contentDescription = description })
                }
                Line {
                    Label(s(R.string.reminder_time), modifier = Modifier.weight(1f))
                    TextButton(enabled = on, onClick = {
                        TimePickerDialog(context, { _, h, m -> draft = h * 60 + m },
                            draft / 60, draft % 60, DateFormat.is24HourFormat(context)).show()
                    }) { Text(format(draft)) }
                }
                Label(s(R.string.reminder_desc), 14, Gray)
                if (blocked && on && !granted) {
                    Label(s(R.string.reminder_blocked), 14, Red)
                    TextButton({
                        val channel = context.getSystemService(NotificationManager::class.java)!!
                            .getNotificationChannel(CHANNEL)
                        val action = if (channel?.importance == NotificationManager.IMPORTANCE_NONE)
                            Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS else Settings.ACTION_APP_NOTIFICATION_SETTINGS
                        context.startActivity(AndroidIntent(action)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL))
                    }) { Text(s(R.string.reminder_settings)) }
                }
            }
        },
        confirmButton = {
            TextButton({
                when {
                    !on || reminder.allowed() -> save()
                    Build.VERSION.SDK_INT >= 33 && !blocked &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else -> blocked = true
                }
            }) { Text(s(R.string.reminder_save)) }
        },
        dismissButton = { TextButton({ show = false }) { Text(s(R.string.reminder_cancel)) } }
    )
}
