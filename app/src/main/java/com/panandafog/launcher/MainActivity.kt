package com.panandafog.launcher

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentCallbacks
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.UserManager
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import java.text.Collator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val preferences by lazy { getSharedPreferences("launcher_preferences", MODE_PRIVATE) }
    private var apps by mutableStateOf<List<LauncherApp>?>(null)
    private var isDefaultHomeRoot by mutableStateOf(false)
    private var showDefaultHomeSuggestion by mutableStateOf(false)
    private var appearance by mutableStateOf(LauncherAppearance())
    private var systemDark by mutableStateOf(false)
    // Read the display area's configuration independently of old per-app night mode overrides.
    private val systemThemeContext by lazy { createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION, null) }
    private val systemThemeCallbacks = object : ComponentCallbacks {
        override fun onConfigurationChanged(newConfig: Configuration) {
            systemDark = newConfig.isNightModeActive
        }

        override fun onLowMemory() = Unit
    }
    private var searchSession by mutableIntStateOf(0)
    private val homeRequests = Channel<Unit>(Channel.CONFLATED)
    private val homeEvents = homeRequests.receiveAsFlow()
    private var refreshJob: Job? = null
    private var refreshOnResume = false
    private var launchingApp = false
    private var managingApp = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        searchSession = savedInstanceState?.getInt(SEARCH_SESSION) ?: 0
        appearance = LauncherAppearance.fromPreferences(
            paletteId = preferences.getString(PALETTE, null),
            modeId = preferences.getString(THEME_MODE, null),
            legacyMonochrome = preferences.getBoolean(MONOCHROME_THEME, false),
            backgroundId = preferences.getString(BACKGROUND, null),
            geometryMotion = preferences.getBoolean(GEOMETRY_MOTION, false),
            showIdleSearchInfo = preferences.getBoolean(IDLE_SEARCH_INFO, false),
            topographyEffectId = preferences.getString(TOPOGRAPHY_EFFECT, null),
            clockStyleId = preferences.getString(CLOCK_STYLE, null),
        )
        systemDark = systemThemeContext.resources.configuration.isNightModeActive
        systemThemeContext.registerComponentCallbacks(systemThemeCallbacks)
        WindowCompat.enableEdgeToEdge(window)
        val systemBars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            val dark = appearance.mode.isDark(systemDark)
            SideEffect {
                systemBars.isAppearanceLightStatusBars = !dark
                systemBars.isAppearanceLightNavigationBars = !dark
            }
            LauncherTheme(palette = appearance.palette, dark = dark) {
                key(searchSession) {
                    LauncherScreen(
                        apps = apps,
                        homeRequests = homeEvents,
                        onLaunchApp = ::openApp,
                        onAppAction = ::openAppAction,
                        isDefaultHomeRoot = isDefaultHomeRoot,
                        showDefaultHomeSuggestion = showDefaultHomeSuggestion,
                        onChooseDefaultHome = ::openHomeSettings,
                        appearance = appearance,
                        onAppearanceChange = ::updateAppearance,
                        onOpenSystemSettings = ::openSystemSettings,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        homeRequests.trySend(Unit)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(SEARCH_SESSION, searchSession)
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        refreshOnResume = true
    }

    override fun onResume() {
        super.onResume()
        // Delivering a new Home intent may pause and resume an already visible activity.
        val refresh = refreshOnResume || managingApp
        refreshOnResume = false
        launchingApp = false
        managingApp = false
        if (!refresh) return

        val roles = getSystemService(RoleManager::class.java)
        val isDefaultHome = roles?.isRoleHeld(RoleManager.ROLE_HOME) == true
        isDefaultHomeRoot = isDefaultHome && isTaskRoot
        showDefaultHomeSuggestion = !isDefaultHome && roles?.isRoleAvailable(RoleManager.ROLE_HOME) == true
        refreshApps()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !managingApp) {
            if (launchingApp) {
                searchSession++
            } else {
                // A system navigation transition can briefly hide the Home screen.
                homeRequests.trySend(Unit)
            }
        }
        launchingApp = false
    }

    override fun onDestroy() {
        systemThemeContext.unregisterComponentCallbacks(systemThemeCallbacks)
        super.onDestroy()
    }

    private fun openHomeSettings() {
        for (action in listOf(Settings.ACTION_HOME_SETTINGS, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) {
            try {
                startActivity(Intent(action))
                refreshOnResume = true
                return
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            }
        }
        Toast.makeText(this, R.string.home_settings_unavailable, Toast.LENGTH_SHORT).show()
    }

    private fun openSystemSettings(): Boolean =
        startAppIntent(Intent(Settings.ACTION_SETTINGS), R.string.system_settings_unavailable)
            .also { if (it) refreshOnResume = true }

    private fun updateAppearance(value: LauncherAppearance) {
        preferences.edit {
            putString(PALETTE, value.palette.id)
            putString(THEME_MODE, value.mode.id)
            putString(BACKGROUND, value.background.id)
            putBoolean(GEOMETRY_MOTION, value.geometryMotion)
            putBoolean(IDLE_SEARCH_INFO, value.showIdleSearchInfo)
            putString(TOPOGRAPHY_EFFECT, value.topographyEffect.id)
            putString(CLOCK_STYLE, value.clockStyle.id)
        }
        appearance = value
    }

    private fun refreshApps() {
        val locale = resources.configuration.locales[0]
        val uninstallAllowed = getSystemService(UserManager::class.java)
            ?.hasUserRestriction(UserManager.DISALLOW_UNINSTALL_APPS) == false
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            apps = withContext(Dispatchers.IO) {
                val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val collator = Collator.getInstance(locale)
                packageManager.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
                    .filter { it.activityInfo.exported && it.activityInfo.packageName != packageName }
                    .map { info ->
                        ensureActive()
                        LauncherApp(
                            label = info.loadLabel(packageManager).toString(),
                            packageName = info.activityInfo.packageName,
                            activityName = info.activityInfo.name,
                            canUninstall = uninstallAllowed &&
                                (info.activityInfo.applicationInfo.flags and SYSTEM_APP_FLAGS) == 0,
                        )
                    }
                    .distinctBy { it.key }
                    .sortedWith { first, second -> collator.compare(first.label, second.label) }
            }
        }
    }

    private fun openApp(app: LauncherApp): Boolean {
        val launchIntent = Intent.makeMainActivity(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return startAppIntent(launchIntent, R.string.app_unavailable).also { launchingApp = it }
    }

    private fun openAppAction(app: LauncherApp, action: AppAction) {
        val packageUri = Uri.fromParts("package", app.packageName, null)
        val intent = when (action) {
            AppAction.Details -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            AppAction.Notifications -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)
            AppAction.Uninstall -> {
                if (!app.canUninstall) return
                Intent(Intent.ACTION_DELETE, packageUri)
            }
        }
        managingApp = startAppIntent(intent, R.string.app_action_unavailable)
    }

    private fun startAppIntent(intent: Intent, @StringRes errorMessage: Int): Boolean {
        try {
            startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Some devices don't provide every app management screen.
        } catch (_: SecurityException) {
            // A device policy can block launching an app or opening its settings.
        }
        Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
        refreshApps()
        return false
    }

    private companion object {
        const val SEARCH_SESSION = "search_session"
        const val MONOCHROME_THEME = "monochrome_theme"
        const val PALETTE = "palette"
        const val THEME_MODE = "theme_mode"
        const val BACKGROUND = "background"
        const val GEOMETRY_MOTION = "geometry_motion"
        const val IDLE_SEARCH_INFO = "idle_search_info"
        const val TOPOGRAPHY_EFFECT = "topography_effect"
        const val CLOCK_STYLE = "clock_style"
        const val SYSTEM_APP_FLAGS = ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
    }
}
