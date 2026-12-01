package iecxiv.meshfabric.update

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import iecxiv.meshfabric.MainActivity
import iecxiv.meshfabric.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object UpdateScheduler {
    private const val CHANNEL = "app_updates"
    private const val NOTIFICATION_ID = 7301
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun currentVersionCode(ctx: Context): Int = try {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt()
        else @Suppress("DEPRECATION") info.versionCode
    } catch (_: Exception) {
        0
    }

    /** No-op unless the user opted in and at least 24 h passed since the last check. */
    fun checkIfDue(app: Application) {
        val prefs = UpdatePrefs(app)
        if (!prefs.due()) return
        scope.launch {
            runCatching {
                val release = UpdateChecker.fetchLatest()
                prefs.lastCheck = System.currentTimeMillis()
                if (release != null && UpdateChecker.isNewer(release, currentVersionCode(app)) &&
                    prefs.notifiedTag != release.tag
                ) {
                    prefs.notifiedTag = release.tag
                    notifyAvailable(app, release)
                }
            }
        }
    }

    private fun notifyAvailable(app: Application, release: ReleaseInfo) {
        if (Build.VERSION.SDK_INT >= 33 &&
            app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = app.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, app.getString(R.string.upd_channel), NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            app, 0, Intent(app, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = Notification.Builder(app, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(app.getString(R.string.upd_notif_title))
            .setContentText(app.getString(R.string.upd_notif_text, release.tag))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }
}
