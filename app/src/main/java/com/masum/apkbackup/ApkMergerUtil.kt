package com.masum.apkbackup

import android.content.Context
import com.reandroid.apk.ApkBundle
import java.io.File

object ApkMergerUtil {

    fun merge(context: Context, baseApk: String, splits: List<String>, output: File) {
        val workDir = File(context.cacheDir, "splits_${System.currentTimeMillis()}")
        if (!workDir.mkdirs()) error("Temp split directory could not be created")

        try {
            val baseFile = File(baseApk)
            require(baseFile.isFile && baseFile.length() > 0) {
                "Base APK is missing or empty"
            }
            copyVerified(baseFile, File(workDir, "base.apk"))

            splits.forEachIndexed { index, path ->
                val src = File(path)
                require(src.isFile && src.length() > 0) {
                    "Split APK is missing or empty: $path"
                }
                val originalName = src.name.ifBlank { "split_$index.apk" }
                val preferred = File(workDir, originalName)
                val target = if (preferred.exists()) {
                    File(workDir, "split_${index}_$originalName")
                } else {
                    preferred
                }
                copyVerified(src, target)
            }

            val bundle = ApkBundle()
            bundle.loadApkDirectory(workDir, false)
            val merged = bundle.mergeModules(false)
            merged.writeApk(output)

            require(output.isFile && output.length() > 0) {
                "Merged APK was not created"
            }
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun copyVerified(source: File, target: File) {
        source.copyTo(target, overwrite = true)
        require(target.isFile && target.length() == source.length()) {
            "Copy verification failed: ${source.name}"
        }
    }
}
