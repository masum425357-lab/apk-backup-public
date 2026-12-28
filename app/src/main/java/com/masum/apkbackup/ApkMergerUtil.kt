package com.masum.apkbackup

import android.content.Context
import com.reandroid.apk.ApkBundle
import java.io.File

object ApkMergerUtil {

    fun merge(context: Context, baseApk: String, splits: List<String>, output: File) {
        require(splits.isNotEmpty()) { "Split APK list is empty" }
        val workDir = File(context.cacheDir, "splits_${System.currentTimeMillis()}")
        if (!workDir.mkdirs()) error("Temp split directory could not be created")

        try {
            val baseFile = File(baseApk)
            require(baseFile.isFile && baseFile.length() > 0) {
                "Base APK is missing or empty"
            }
            copyVerified(baseFile, File(workDir, "base.apk"))

            val copiedNames = mutableSetOf("base.apk")
            splits.sorted().forEachIndexed { index, path ->
                val src = File(path)
                require(src.isFile && src.length() > 0) {
                    "Split APK is missing or empty: $path"
                }
                val originalName = src.name.ifBlank { "split_$index.apk" }
                require(originalName.endsWith(".apk", ignoreCase = true)) {
                    "Invalid split file name: $originalName"
                }
                require(copiedNames.add(originalName)) {
                    "Duplicate split file name: $originalName"
                }
                copyVerified(src, File(workDir, originalName))
            }

            val bundle = ApkBundle()
            bundle.loadApkDirectory(workDir, false)
            val merged = bundle.mergeModules(true)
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
