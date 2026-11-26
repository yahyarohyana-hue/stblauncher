package com.example.stblauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: AppAdapter

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        adapter = AppAdapter(emptyList(), ::launch, ::showAppInfo)
        findViewById<RecyclerView>(R.id.grid).apply {
            layoutManager = GridLayoutManager(this@MainActivity, 6)
            this.adapter = this@MainActivity.adapter
        }

        registerReceiver(pkgReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        refresh()
    }

    override fun onResume() {
        super.onResume()
        findViewById<TextView>(R.id.date).text =
            SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID")).format(Date())
    }

    override fun onDestroy() {
        unregisterReceiver(pkgReceiver)
        super.onDestroy()
    }

    private fun refresh() {
        val pm = packageManager
        fun query(category: String) = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(category), 0
        )
        var list = query(Intent.CATEGORY_LEANBACK_LAUNCHER)
        list = (list + query(Intent.CATEGORY_LAUNCHER))
        val apps = list
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .map {
                AppEntry(
                    it.loadLabel(pm).toString(),
                    it.activityInfo.packageName,
                    it.activityInfo.loadBanner(pm) ?: it.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase() }
        adapter.submit(apps)
    }

    private fun launch(app: AppEntry) {
        val i = packageManager.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: packageManager.getLaunchIntentForPackage(app.packageName)
        i?.let { startActivity(it) }
    }

    // Tekan lama OK / tombol MENU pada item -> info aplikasi (copot, hapus data, dll.)
    private fun showAppInfo(app: AppEntry) {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))
        )
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_SETTINGS) {
            startActivity(Intent(Settings.ACTION_SETTINGS)); return true
        }
        return super.onKeyDown(keyCode, event)
    }

    // Launcher tidak boleh keluar saat tombol Back ditekan
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { /* no-op */ }
}
