package io.github.mohtasimijaz.routinefitness.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.mohtasimijaz.routinefitness.MainActivity
import io.github.mohtasimijaz.routinefitness.R
import io.github.mohtasimijaz.routinefitness.data.profile.ProfileRepository
import io.github.mohtasimijaz.routinefitness.data.settings.SettingsRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * The daily workout reminder, using Android's own alarm system (no extra library).
 * The alarm is not exact to the minute, which saves battery and needs no special permission.
 */
object Reminders {

    private const val CHANNEL_ID = "workout_reminders"
    private const val NOTIFICATION_ID = 1001
    private const val REQUEST_CODE = 2001

    /** Sets the next reminder at [time], or cancels it when [time] is null. */
    fun schedule(context: Context, time: LocalTime?) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.cancel(intent)
        if (time == null) return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger(time, LocalDateTime.now()), intent)
    }

    /** Epoch milliseconds of the next [time]: today if still ahead, otherwise tomorrow. */
    fun nextTrigger(time: LocalTime, now: LocalDateTime): Long {
        var at = now.toLocalDate().atTime(time)
        if (!at.isAfter(now)) at = at.plusDays(1)
        return at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Posts today's reminder, written in the app's chosen language. */
    internal fun show(context: Context) {
        if (!canNotify(context)) return
        val language = SettingsRepository(context).settings.value.language
        val config = Configuration(context.resources.configuration).apply { setLocale(language.locale) }
        val text = context.createConfigurationContext(config)

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, text.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setColor(ContextCompat.getColor(context, R.color.rf_primary))
            .setContentTitle(text.getString(R.string.reminder_title_notification))
            .setContentText(text.getString(R.string.reminder_text_notification))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Permission was taken away in the phone's settings: nothing to show.
        }
    }
}

/** Fires at the reminder time: reminds on training days, then sets tomorrow's reminder. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val profile = ProfileRepository(context).profile.value ?: return
        if (!profile.planActive) return
        val time = profile.reminderTime ?: return
        val today = LocalDate.now()
        val inPlan = !today.isBefore(profile.startDate) && !today.isAfter(profile.endDate)
        if (inPlan && today.dayOfWeek in profile.trainingDays) Reminders.show(context)
        Reminders.schedule(context, time)
    }
}

/** Alarms are cleared when the phone restarts or the clock changes, so set the reminder again. */
class ReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Only the system events listed in the manifest; ignore anything else sent to this receiver.
        if (intent.action !in RESTORE_ACTIONS) return
        val profile = ProfileRepository(context).profile.value
        Reminders.schedule(context, profile?.reminderTime?.takeIf { profile.planActive })
    }

    private companion object {
        val RESTORE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
