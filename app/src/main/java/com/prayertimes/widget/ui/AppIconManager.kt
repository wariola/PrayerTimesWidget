package com.prayertimes.widget.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.prayertimes.widget.model.WidgetColorTheme
import com.prayertimes.widget.shortcut.AppShortcutManager

/**
 * Switches the active launcher `<activity-alias>` in `AndroidManifest.xml` so the home-screen
 * and app-drawer icon matches the user's selected [WidgetColorTheme].
 */
object AppIconManager {

    internal fun resolveAliasClassName(
        theme: WidgetColorTheme,
        dynamicIconEnabled: Boolean
    ): String {
        return if (dynamicIconEnabled) {
            theme.launcherAliasName
        } else {
            WidgetColorTheme.EMERALD.launcherAliasName
        }
    }

    fun resolveActiveLauncherComponent(
        context: Context,
        theme: WidgetColorTheme,
        dynamicIconEnabled: Boolean
    ): ComponentName = ComponentName(
        context.applicationContext.packageName,
        resolveAliasClassName(theme, dynamicIconEnabled)
    )

    fun syncLauncherIcon(
        context: Context,
        targetTheme: WidgetColorTheme,
        enabled: Boolean
    ) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkg = appContext.packageName
        val desiredAlias = resolveAliasClassName(targetTheme, enabled)

        val desiredDefaultEnabled = desiredAlias == WidgetColorTheme.EMERALD.launcherAliasName
        val alreadySynced = isComponentEnabled(pm, pkg, desiredAlias, desiredDefaultEnabled) &&
            WidgetColorTheme.entries.none { theme ->
                theme.launcherAliasName != desiredAlias &&
                    isComponentEnabled(pm, pkg, theme.launcherAliasName, theme == WidgetColorTheme.EMERALD)
            }
        if (alreadySynced) return

        runCatching {
            // Enable the target alias first so Android never leaves zero active launcher entries.
            pm.setComponentEnabledSetting(
                ComponentName(pkg, desiredAlias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            for (theme in WidgetColorTheme.entries) {
                val alias = theme.launcherAliasName
                if (alias != desiredAlias) {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, alias),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            AppShortcutManager.syncShortcuts(appContext)
        }
    }

    private fun isComponentEnabled(
        pm: PackageManager,
        pkg: String,
        className: String,
        isManifestDefaultEnabled: Boolean
    ): Boolean {
        return when (pm.getComponentEnabledSetting(ComponentName(pkg, className))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> isManifestDefaultEnabled
        }
    }
}
