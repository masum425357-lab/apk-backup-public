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

    @Volatile
    var lastStage: String = ""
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
        lastStage = "Backup folder তৈরি করা হচ্ছে"
        return try {
            val outDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "APKBackup"
            )
            if (!outDir.exists() && !outDir.mkdirs()) {
                error("Backup directory could not be created")
            }

            val requiredBytes = File(app.sourceDir).length() + app.splitSourceDirs.sumOf { path ->
                runCatching { File(path).length() }.getOrDefault(0L)
            }
            if (requiredBytes > 0 && outDir.usableSpace < requiredBytes * 2) {
                error("Not enough free storage. Need about ${requiredBytes * 2 / (1024 * 1024)} MB")
            }

            val safeLabel = app.label.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val safePackage = app.packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outFile = File(outDir, "${safeLabel}_${safePackage}.apk")

            if (!app.isSplit) {
                lastStage = "একক APK কপি করা হচ্ছে"
                val src = File(app.sourceDir)
                require(src.isFile && src.canRead() && src.length() > 0) {
                    "Source APK is missing, unreadable or empty"
                }
                src.copyTo(outFile, overwrite = true)
                require(outFile.isFile && outFile.length() == src.length()) {
                    "APK copy verification failed"
                }
            } else {
                lastStage = "${app.splitSourceDirs.size}টি split APK যাচাই করা হচ্ছে"
                require(app.splitSourceDirs.isNotEmpty()) {
                    "Split APK list is empty"
                }
                app.splitSourceDirs.forEach { path ->
                    val split = File(path)
                    require(split.isFile && split.canRead() && split.length() > 0) {
                        "Split APK is missing, unreadable or empty: ${split.name}"
                    }
                }

                val mergedTmp = File(context.cacheDir, "merged_${System.currentTimeMillis()}.apk")
                try {
                    lastStage = "${app.splitSourceDirs.size}টি split merge করা হচ্ছে"
                    ApkMergerUtil.merge(context, app.sourceDir, app.splitSourceDirs, mergedTmp)
                    require(mergedTmp.isFile && mergedTmp.length() > 0) {
                        "Merged APK is missing or empty"
                    }
                    lastStage = "একক APK সাইন করা হচ্ছে"
                    ApkSignerUtil.sign(context, mergedTmp, outFile)
                } finally {
                    mergedTmp.delete()
                }
                require(outFile.isFile && outFile.length() > 0) {
                    "Signed APK is missing or empty"
                }
            }

            lastStage = "ফাইল স্ক্যান করা হচ্ছে"
            scanFile(context, outFile)
            outFile.absolutePath
        } catch (t: Throwable) {
            val stage = lastStage.ifBlank { "Backup" }
            lastError = "$stage: ${t.javaClass.simpleName}: ${t.message ?: "Unknown error"}"
            t.printStackTrace()
            null
        }
    }

    private fun scanFile(context: Context, file: File) {
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
    }
}
