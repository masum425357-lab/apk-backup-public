package com.masum.apkbackup

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var adapter: AppAdapter
    private lateinit var statusText: TextView
    private var loading = false

    private val backupReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BackupService.ACTION_BACKUP_FINISHED) return
            if (!::statusText.isInitialized || isFinishing || isDestroyed) return

            val label = intent.getStringExtra(BackupService.EXTRA_RESULT_LABEL).orEmpty()
            val path = intent.getStringExtra(BackupService.EXTRA_RESULT_PATH)
            if (path != null) {
                statusText.text = "সেভ হয়েছে: $label"
                Toast.makeText(this@MainActivity, "Backup successful", Toast.LENGTH_SHORT).show()
            } else {
                statusText.text = "ব্যাকআপ ব্যর্থ হয়েছে: $label"
                Toast.makeText(this@MainActivity, "Backup failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
        if (!safeInitialize()) return
        if (!hasStoragePermission()) requestStoragePermission() else loadApps()
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            backupReceiver,
            IntentFilter(BackupService.ACTION_BACKUP_FINISHED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStop() {
        super.onStop()
        try {
            unregisterReceiver(backupReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        }
    }

    private fun safeInitialize(): Boolean = try {
        setContentView(R.layout.activity_main)
        statusText = findViewById(R.id.statusText)
        val recyclerView = findViewById<RecyclerView>(R.id.appList)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = AppAdapter { app -> showBackupDialog(app) }
        recyclerView.adapter = adapter
        true
    } catch (t: Throwable) {
        showStartupError(t)
        false
    }

    private fun showStartupError(t: Throwable) {
        val message = "অ্যাপ চালু করা যায়নি।\n\n${t.javaClass.simpleName}: ${t.message ?: "অজানা ত্রুটি"}"
        val view = TextView(this).apply {
            text = message
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF121212.toInt())
            setPadding(32, 64, 32, 32)
        }
        try { setContentView(view) } catch (_: Throwable) { finish() }
    }

    private fun hasStoragePermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQ_STORAGE)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_STORAGE) {
            if (hasStoragePermission()) loadApps()
            else if (::statusText.isInitialized) statusText.text = "সেভ করার জন্য স্টোরেজ পারমিশন দরকার।"
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasStoragePermission() && ::adapter.isInitialized && adapter.itemCount == 0) loadApps()
    }

    private fun loadApps() {
        if (loading || !::statusText.isInitialized || !::adapter.isInitialized) return
        loading = true
        statusText.text = "অ্যাপ লোড হচ্ছে..."
        Thread {
            try {
                val pm = packageManager
                val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledApplications(0)
                }
                val accessibilityPackages = try {
                    getSystemService(AccessibilityManager::class.java)
                        .getInstalledAccessibilityServiceList()
                        .mapNotNull { it.resolveInfo?.serviceInfo?.applicationInfo?.packageName }
                        .toSet()
                } catch (_: Throwable) {
                    emptySet<String>()
                }
                val list = installedApps.asSequence()
                    .filter { it.packageName != packageName }
                    .filter { info ->
                        val isUserApp = (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                        val isUpdatedSystemApp = (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                        val hasLauncher = pm.getLaunchIntentForPackage(info.packageName) != null
                        isUserApp || isUpdatedSystemApp || hasLauncher || info.packageName in accessibilityPackages
                    }
                    .distinctBy { it.packageName }
                    .mapNotNull { info ->
                        try {
                            val base = readableBasePath(info) ?: return@mapNotNull null
                            val splits = readableSplitPaths(info)
                            AppInfo(
                                pm.getApplicationLabel(info).toString(),
                                info.packageName,
                                base,
                                splits,
                                splits.isNotEmpty()
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    .sortedBy { it.label.lowercase() }
                    .toList()
                Handler(Looper.getMainLooper()).post {
                    loading = false
                    if (isFinishing || isDestroyed) return@post
                    try {
                        adapter.submit(list)
                        statusText.text = "${list.size}টি অ্যাপ পাওয়া গেছে"
                    } catch (t: Throwable) { showStartupError(t) }
                }
            } catch (t: Throwable) {
                Handler(Looper.getMainLooper()).post {
                    loading = false
                    if (isFinishing || isDestroyed || !::statusText.isInitialized) return@post
                    statusText.text = "অ্যাপ তালিকা লোড করা যায়নি: ${t.javaClass.simpleName}"
                }
            }
        }.start()
    }

    private fun readableBasePath(info: ApplicationInfo): String? {
        return listOf(info.publicSourceDir, info.sourceDir).firstOrNull { isReadable(it) }
    }

    private fun readableSplitPaths(info: ApplicationInfo): List<String> {
        val all = buildList {
            info.splitSourceDirs?.forEach { add(it) }
            info.splitPublicSourceDirs?.forEach { add(it) }
        }
        return all.distinct().filter { isReadable(it) }
    }

    private fun isReadable(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            val file = File(path)
            file.isFile && file.length() > 0 && file.canRead()
        } catch (_: Throwable) {
            false
        }
    }

    private fun showBackupDialog(app: AppInfo) {
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setMessage("এই অ্যাপের APK সেভ করবেন?")
            .setPositiveButton("Backup") { _, _ -> startBackup(app) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startBackup(app: AppInfo) {
        if (!::statusText.isInitialized) return
        statusText.text = "${app.label} ব্যাকআপ হচ্ছে… (নোটিফিকেশন দেখুন)"
        BackupService.start(this, app)
        Toast.makeText(this, "Backup started", Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val REQ_STORAGE = 100
        private const val REQ_NOTIF = 101
    }
}
