package com.bravia.launcher

import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AllAppsActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_apps)

        val grid = findViewById<RecyclerView>(R.id.allAppsGrid)
        grid.layoutManager = GridLayoutManager(this, 6)

        val apps = loadAllApps()
        grid.adapter = AppAdapter(apps) { app ->
            app.launchIntent?.let { startActivity(it) }
        }

        // Focus first item
        grid.post {
            grid.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
        }
    }

    private fun loadAllApps(): List<AppModel> {
        val pm = packageManager
        val mainIntent = android.content.Intent(android.content.Intent.ACTION_MAIN, null).apply {
            addCategory(android.content.Intent.CATEGORY_LEANBACK_LAUNCHER)
        }
        val leanbackApps = pm.queryIntentActivities(mainIntent, 0)

        // Also get regular launcher apps in case some don't have leanback category
        val regularIntent = android.content.Intent(android.content.Intent.ACTION_MAIN, null).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val regularApps = pm.queryIntentActivities(regularIntent, 0)

        val seen = mutableSetOf<String>()
        val apps = mutableListOf<AppModel>()

        fun addApps(list: List<ResolveInfo>) {
            for (ri in list) {
                val pkg = ri.activityInfo.packageName
                // Skip self
                if (pkg == packageName) continue
                if (!seen.add(pkg)) continue

                val label = ri.loadLabel(pm).toString()
                val icon = ri.loadIcon(pm)
                val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
                    ?: pm.getLaunchIntentForPackage(pkg)
                    ?: continue

                apps.add(AppModel(label, pkg, icon, intent))
            }
        }

        addApps(leanbackApps)
        addApps(regularApps)

        // Pin Play Store first, then alphabetical
        val pinned = listOf("com.android.vending")
        val pinnedApps = pinned.mapNotNull { pkg -> apps.find { it.packageName == pkg } }
        val rest = apps.filter { it.packageName !in pinned }.sortedBy { it.label.lowercase() }
        return pinnedApps + rest
    }
}
