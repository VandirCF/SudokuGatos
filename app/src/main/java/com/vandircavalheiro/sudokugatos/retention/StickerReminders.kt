package com.vandircavalheiro.sudokugatos.retention

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vandircavalheiro.sudokugatos.MainActivity
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.IsoFields
import java.util.concurrent.TimeUnit

/**
 * Lembretes opcionais da figurinha do mês (B9.8): desligados por padrão, desativáveis e com limite de
 * [GameConfig.STICKER_NOTIFICATIONS_MAX_PER_WEEK] por semana. Só avisam quando faltam poucas patinhas
 * e nunca usam tom de culpa. A regra de quando avisar fica em [ReminderPolicy], testável sem Android.
 */
object ReminderPolicy {
    /** Semana ISO no formato `2026-W44`, para contar os avisos da semana. */
    fun weekKey(day: LocalDate): String =
        "${day.get(IsoFields.WEEK_BASED_YEAR)}-W${day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"

    /**
     * Quantas patinhas faltam para a figurinha, se vale avisar agora; nulo caso contrário.
     * Avisa só com a opção ligada, figurinha cadastrada, mês fora de aquecimento, figurinha ainda não
     * conquistada, faltando de 1 a [GameConfig.NOTIFICATION_NEAR_PAWS] patinhas e dentro do limite semanal.
     */
    fun missingPaws(
        state: RetentionState,
        goals: MonthGoals,
        paws: Int,
        hasStickerForMonth: Boolean,
        alreadyHasSticker: Boolean,
        today: LocalDate,
        maxPerWeek: Int = GameConfig.STICKER_NOTIFICATIONS_MAX_PER_WEEK
    ): Int? {
        if (!state.notificationsEnabled || !hasStickerForMonth || alreadyHasSticker || goals.warmUp) return null
        val missing = goals.stickerGoal - paws
        if (missing !in 1..GameConfig.NOTIFICATION_NEAR_PAWS) return null
        val sentThisWeek = if (state.notificationWeek == weekKey(today)) state.notificationsThisWeek else 0
        if (sentThisWeek >= maxPerWeek) return null
        return missing
    }
}

object StickerReminderScheduler {
    private const val WORK_NAME = "sticker_reminder"

    fun apply(context: Context, enabled: Boolean) {
        val work = WorkManager.getInstance(context)
        if (!enabled) {
            work.cancelUniqueWork(WORK_NAME)
            return
        }
        val now = ZonedDateTime.now()
        var next = now.withHour(GameConfig.NOTIFICATION_HOUR).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val request = PeriodicWorkRequestBuilder<StickerReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
            .build()
        work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}

@HiltWorker
class StickerReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val store: RetentionStore,
    private val paws: PawSealManager,
    private val storage: com.vandircavalheiro.sudokugatos.data.storage.StorageManager,
    private val timeGuard: TimeGuard,
    private val settings: com.vandircavalheiro.sudokugatos.config.GameSettings
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val state = store.read()
        if (!state.notificationsEnabled || !StickerReminderScheduler.hasPermission(context)) return Result.success()
        val month = YearMonth.from(timeGuard.today())
        val sticker = StickerCatalog.forMonth(month)
        val missing = ReminderPolicy.missingPaws(
            state = state,
            goals = paws.goals(month),
            paws = storage.pawCount(month),
            hasStickerForMonth = sticker != null,
            alreadyHasSticker = sticker != null && storage.stickers().any { it.stickerId == sticker.id },
            today = timeGuard.today(),
            maxPerWeek = settings.value.stickerNotificationsMaxPerWeek
        ) ?: return Result.success()
        val definition = sticker ?: return Result.success()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val name = definition.name(context)
        val text = if (missing == 1) context.getString(R.string.notif_text_one, name)
        else context.getString(R.string.notif_text_other, missing, name)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_paw)
            .setContentTitle(context.getString(R.string.notif_title))
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }

        val week = ReminderPolicy.weekKey(timeGuard.today())
        store.update {
            it.copy(
                notificationWeek = week,
                notificationsThisWeek = (if (it.notificationWeek == week) it.notificationsThisWeek else 0) + 1
            )
        }
        return Result.success()
    }

    private companion object {
        const val CHANNEL_ID = "sticker_reminders"
        const val NOTIFICATION_ID = 6001
    }
}
