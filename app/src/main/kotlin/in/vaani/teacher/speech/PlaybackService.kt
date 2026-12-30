package `in`.vaani.teacher.speech

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import `in`.vaani.teacher.MainActivity
import `in`.vaani.teacher.R
import `in`.vaani.teacher.VaaniApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Keeps the app alive while a document is read with the screen off. */
class PlaybackService : Service() {
    private var watch: Job? = null
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = (application as VaaniApp).player
        show()
        if (intent?.action == STOP) player.pause()
        if (lock == null) {
            lock = (getSystemService(POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vaani:reading").apply { acquire(6 * 60 * 60 * 1000L) }
        }
        watch?.cancel()
        watch = CoroutineScope(Dispatchers.Main).launch {
            var idle = 0
            // Allow a few seconds of silence while the next page or file is loaded.
            while (idle < 6) {
                delay(500)
                idle = if (player.playback.value.playing) 0 else idle + 1
            }
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun show() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Reading", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, PlaybackService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Vaani Teacher")
            .setContentText("Reading / पढ़ रही हूँ")
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "Stop / रोकें", stop).build())
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(1, notification)
    }

    override fun onDestroy() {
        watch?.cancel()
        lock?.takeIf { it.isHeld }?.release()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "reading"
        const val STOP = "stop"
    }
}
