package com.masum.apkbackup

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.util.concurrent.atomic.AtomicBoolean

class BackupService : Service() {

    private val running = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!running.compareAndSet(false, true)) return START_NOT_STICKY
        val label = intent?.getStringExtra(EXTRA_LABEL).orEmpty().ifBlank { "APK" }
        val pkg = intent?.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val sourceDir = intent?.getStringExtra(EXTRA_SOURCE_DIR).orEmpty()
        val splits = intent?.getStringArrayListExtra(EXTRA_SPLITS) ?: arrayListOf()

        if (sourceDir.isBlank()) {
            running.set(false)
            stopSelf()
            return START_NOT_STICKY
        }

        createChannel()
        startInForeground(buildNotification("$label ব্যাকআপ হচ্ছে…", true, null))

        Thread {
            val app = AppInfo(label, pkg, sourceDir, splits, splits.isNotEmpty())
            val path = ApkBackupManager.backupSync(applicationContext, app)
            val title = if (path != null) "সেভ হয়েছে: ${app.label}" else "ব্যাকআপ ব্যর্থ: ${app.label}"
            val detail = path ?: ApkBackupManager.lastError ?: "ফাইল তৈরি করা যায়নি"
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIF_ID, buildNotification(title, false, detail))

            val result = Intent(ACTION_BACKUP_FINISHED).apply {
                setPackage(packageName)
                putExtra(EXTRA_RESULT_LABEL, app.label)
                putExtra(EXTRA_RESULT_PATH, path)
            }
            sendBroadcast(result)

            running.set(false)
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }.start()

        return START_NOT_STICKY
    }

    private fun startInForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "APK Backup", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
    }

    private fun buildNotification(title: String, ongoing: Boolean, detail: String?): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (detail != null) builder.setContentText(detail)
        return builder.build()
    }

    companion object {
        private const val CHANNEL_ID = "apk_backup"
        private const val NOTIF_ID = 1001

        const val EXTRA_LABEL = "label"
        const val EXTRA_PACKAGE = "package"
        const val EXTRA_SOURCE_DIR = "sourceDir"
        const val EXTRA_SPLITS = "splits"

        const val ACTION_BACKUP_FINISHED = "com.masum.apkbackup.action.BACKUP_FINISHED"
        const val EXTRA_RESULT_LABEL = "resultLabel"
        const val EXTRA_RESULT_PATH = "resultPath"

        fun start(context: Context, app: AppInfo) {
            val intent = Intent(context, BackupService::class.java).apply {
                putExtra(EXTRA_LABEL, app.label)
                putExtra(EXTRA_PACKAGE, app.packageName)
                putExtra(EXTRA_SOURCE_DIR, app.sourceDir)
                putStringArrayListExtra(EXTRA_SPLITS, ArrayList(app.splitSourceDirs))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
