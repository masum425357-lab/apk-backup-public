package com.masum.apkbackup

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.os.Handler
import android.os.Looper
import java.io.File

object ApkBackupManager {

    @Volatile
    var lastError: String? = null
        private set

    fun backup(context: Context, app: AppInfo, onResult: (String?) -> Unit) {
        Thread { onResult(backupSync(context, app)) }.start()
    }

    fun backupAll(
        context: Context,
        apps: List<AppInfo>,
        onProgress: (index: Int, total: Int, label: String) -> Unit,
        onFinish: (success: Int, failed: Int) -> Unit
    ) {
        Thread {
            var success = 0
            var failed = 0
            apps.forEachIndexed { index, app ->
                Handler(Looper.getMainLooper()).post { onProgress(index, apps.size, app.label) }
                val path = backupSync(context, app)
                if (path != null) success++ else failed++
            }
            Handler(Looper.getMainLooper()).post { onFinish(success, failed) }
        }.start()
    }

    fun backupSync(context: Context, app: AppInfo): String? {
        lastError = null
        return try {
            val outDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "APKBackup"
            )
            if (!outDir.exists() && !outDir.mkdirs()) {
                error("Backup directory could not be created")
            }

            val safeName = app.label.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outFile = File(outDir, "$safeName.apk")

            if (!app.isSplit) {
                val src = File(app.sourceDir)
                require(src.isFile && src.length() > 0) {
                    "Source APK is missing or empty"
                }
                src.copyTo(outFile, overwrite = true)
                require(outFile.isFile && outFile.length() == src.length()) {
                    "APK copy verification failed"
                }
            } else {
                require(app.splitSourceDirs.isNotEmpty()) {
                    "Split APK list is empty"
                }
                val mergedTmp = File(context.cacheDir, "merged_${System.currentTimeMillis()}.apk")
                try {
                    ApkMergerUtil.merge(context, app.sourceDir, app.splitSourceDirs, mergedTmp)
                    require(mergedTmp.isFile && mergedTmp.length() > 0) {
                        "Merged APK is missing or empty"
                    }
                    ApkSignerUtil.sign(context, mergedTmp, outFile)
                } finally {
                    mergedTmp.delete()
                }
                require(outFile.isFile && outFile.length() > 0) {
                    "Signed APK is missing or empty"
                }
            }

            scanFile(context, outFile)
            outFile.absolutePath
        } catch (t: Throwable) {
            lastError = "${t.javaClass.simpleName}: ${t.message ?: "Unknown error"}"
            t.printStackTrace()
            null
        }
    }

    private fun scanFile(context: Context, file: File) {
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
    }
}
