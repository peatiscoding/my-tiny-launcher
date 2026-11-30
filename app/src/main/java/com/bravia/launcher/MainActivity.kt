package com.bravia.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.PaintDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {

    private lateinit var clockText: TextView
    private lateinit var castStatus: TextView
    private lateinit var appsRow: RecyclerView
    private lateinit var utilsRow: RecyclerView
    private val clockHandler = Handler(Looper.getMainLooper())
    private var mediaRouter: MediaRouter? = null

    // Favorite apps — package names in display order
    private val favoritePackages = listOf(
        "com.netflix.ninja",
        "com.google.android.youtube.tv",
        "com.plexapp.android",
        "com.truevisions.android",
        "com.truevisions.android.stg",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        clockText = findViewById(R.id.clockText)
        castStatus = findViewById(R.id.castStatus)
        appsRow = findViewById(R.id.appsRow)
        utilsRow = findViewById(R.id.utilsRow)

        applyRandomGradient()
        setupAppRow()
        setupCastMonitor()

        // Listen for app install/uninstall to refresh
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter)
    }

    override fun onResume() {
        super.onResume()
        startClock()
        setupAppRow() // refresh in case apps changed
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacksAndMessages(null)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(packageReceiver) } catch (_: Exception) {}
        mediaRouter?.removeCallback(castCallback)
    }

    private fun startClock() {
        clockHandler.removeCallbacksAndMessages(null)
        val updater = object : Runnable {
            override fun run() {
                val fmt = SimpleDateFormat("EEE, d MMM  HH:mm", Locale.getDefault())
                clockText.text = fmt.format(Date())
                clockHandler.postDelayed(this, 15_000)
            }
        }
        updater.run()
    }

    private fun setupAppRow() {
        val pm = packageManager
        val apps = mutableListOf<AppModel>()

        // Row 1: Main apps
        for (pkg in favoritePackages) {
            resolveApp(pm, pkg)?.let { apps.add(it) }
        }

        appsRow.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        appsRow.adapter = AppAdapter(apps) { app ->
            app.launchIntent?.let { startActivity(it) }
        }

        // Row 2: Utilities
        val utils = listOf(
            AppModel(
                label = getString(R.string.all_apps),
                packageName = "all_apps",
                icon = getDrawable(R.drawable.ic_all_apps) ?: getDefaultIcon(),
                launchIntent = Intent(this, AllAppsActivity::class.java)
            ),
            AppModel(
                label = getString(R.string.settings),
                packageName = "settings",
                icon = getDrawable(R.drawable.ic_settings) ?: getDefaultIcon(),
                launchIntent = Intent(Settings.ACTION_SETTINGS)
            )
        )

        utilsRow.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        utilsRow.adapter = SmallAppAdapter(utils) { app ->
            app.launchIntent?.let { startActivity(it) }
        }

        // Focus first item
        appsRow.post {
            appsRow.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
        }
    }

    private fun resolveApp(pm: PackageManager, packageName: String): AppModel? {
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return null
        return try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            AppModel(
                label = pm.getApplicationLabel(appInfo).toString(),
                packageName = packageName,
                icon = pm.getApplicationIcon(appInfo),
                launchIntent = intent
            )
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun applyRandomGradient() {
        val palettes = arrayOf(
            intArrayOf(0xFF0F2027.toInt(), 0xFF203A43.toInt(), 0xFF2C5364.toInt()), // deep ocean
            intArrayOf(0xFF141E30.toInt(), 0xFF243B55.toInt(), 0xFF141E30.toInt()), // midnight
            intArrayOf(0xFF1A1A2E.toInt(), 0xFF16213E.toInt(), 0xFF0F3460.toInt()), // dark navy
            intArrayOf(0xFF0D0D0D.toInt(), 0xFF1A1A2E.toInt(), 0xFF2D132C.toInt()), // dark purple
            intArrayOf(0xFF0D0D0D.toInt(), 0xFF1B2838.toInt(), 0xFF0D0D0D.toInt()), // steam dark
            intArrayOf(0xFF0F0C29.toInt(), 0xFF302B63.toInt(), 0xFF24243E.toInt()), // deep space
            intArrayOf(0xFF0D0D0D.toInt(), 0xFF232526.toInt(), 0xFF414345.toInt()), // charcoal
        )
        val colors = palettes.random()
        val bg = PaintDrawable()
        bg.shape = RectShape()
        bg.shaderFactory = object : ShapeDrawable.ShaderFactory() {
            override fun resize(width: Int, height: Int): Shader {
                return LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    colors, null, Shader.TileMode.CLAMP
                )
            }
        }
        findViewById<android.widget.FrameLayout>(R.id.rootLayout).background = bg
    }

    private fun getDefaultIcon(): Drawable {
        return packageManager.defaultActivityIcon
    }

    private fun setupCastMonitor() {
        mediaRouter = MediaRouter.getInstance(this)
        val selector = MediaRouteSelector.Builder()
            .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
            .build()
        mediaRouter?.addCallback(selector, castCallback, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY)
    }

    private val castCallback = object : MediaRouter.Callback() {
        override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) {
            updateCastStatus(router)
        }

        override fun onRouteUnselected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) {
            updateCastStatus(router)
        }

        override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) {
            updateCastStatus(router)
        }
    }

    private fun updateCastStatus(router: MediaRouter) {
        val route = router.selectedRoute
        val isCasting = route.isEnabled && !route.isDefault
        runOnUiThread {
            castStatus.visibility = if (isCasting) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            setupAppRow()
        }
    }
}
