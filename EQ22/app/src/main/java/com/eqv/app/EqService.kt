package com.eqv.app

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/** Keeps the app process, and so the effect, alive while EQv is on. */
class EqService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("eq", "Equalizer", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, EqService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, "eq")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("EQ22 is on")
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "Turn off", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
        if (intent?.action == "stop") {
            EqState.on = false
            AudioEngine.apply(false, EqState.boost, EqState.preamp, EqState.gains)
            stopSelf()
        }
        return START_NOT_STICKY
    }
}
