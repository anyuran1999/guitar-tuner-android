package com.xtgxiso.guitartuner.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.xtgxiso.guitartuner.MainActivity
import com.xtgxiso.guitartuner.R
import com.xtgxiso.guitartuner.audio.TuningEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 调音前台服务：持有调音引擎生命周期，息屏时持续采集不被系统误杀。
 * 音频焦点丢失时自动暂停、恢复后自动继续（逻辑在 TuningEngine 内）。
 */
class TunerForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "tuner_channel"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.xtgxiso.guitartuner.action.START"
        const val ACTION_STOP = "com.xtgxiso.guitartuner.action.STOP"

        fun startIntent(context: Context): Intent =
            Intent(context, TunerForegroundService::class.java).setAction(ACTION_START)

        fun stopIntent(context: Context): Intent =
            Intent(context, TunerForegroundService::class.java).setAction(ACTION_STOP)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(null, false))

        // 读数变化时刷新通知，息屏也能从通知看到当前弦与偏差
        scope.launch {
            TuningEngine.readings.collectLatest { reading ->
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(
                    NOTIFICATION_ID,
                    buildNotification(reading, TuningEngine.state.value == TuningEngine.EngineState.PAUSED)
                )
            }
        }
        scope.launch {
            TuningEngine.state.collectLatest { state ->
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(NOTIFICATION_ID, buildNotification(TuningEngine.readings.value, state == TuningEngine.EngineState.PAUSED))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            else -> TuningEngine.start(this)
        }
        // 被系统回收后不自动重建：符合"关闭应用无后台残留"，避免违规自启动
        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_desc)
                setSound(null, null)
                enableVibration(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(reading: com.xtgxiso.guitartuner.data.TunerReading?, paused: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1, stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (paused) getString(R.string.notification_paused)
            else getString(R.string.notification_title)
        val text = reading?.let {
            val status = when {
                it.isInTune -> getString(R.string.status_in_tune)
                it.isFlat -> getString(R.string.status_too_low)
                else -> getString(R.string.status_too_high)
            }
            "${it.stringNote} · ${it.cents.toInt()} ${getString(R.string.cent_unit)} · $status"
        } ?: getString(R.string.status_listening)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tuner)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_media_pause, getString(R.string.stop_tuning), stopIntent)
            .build()
    }

    override fun onDestroy() {
        TuningEngine.stop()
        scope.cancel()
        super.onDestroy()
    }
}
