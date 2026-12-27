package com.masum.apkbackup

data class AppInfo(
    val label: String,
    val packageName: String,
    val sourceDir: String,
    val splitSourceDirs: List<String>,
    val isSplit: Boolean
)
