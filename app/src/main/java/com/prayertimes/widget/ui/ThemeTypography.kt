package com.prayertimes.widget.ui

import android.content.Context
import android.graphics.Typeface
import com.prayertimes.widget.model.WidgetColorTheme
import java.util.concurrent.ConcurrentHashMap

/**
 * Provides F-Droid-safe SIL OFL 1.1 variable [Typeface] instances for each OS-inspired theme.
 *
 * Fonts are loaded unmodified from `assets/fonts/` using [Typeface.Builder] (minSdk 26)
 * with explicit `wght` variation settings (`400` regular, `700` bold).
 */
object ThemeTypography {

    private val cache = ConcurrentHashMap<String, Typeface>()

    fun fontAssetPathFor(theme: WidgetColorTheme): String? = when (theme) {
        WidgetColorTheme.HYPER_OS -> "fonts/Figtree-Variable.ttf"
        WidgetColorTheme.UBUNTU_YARU -> "fonts/Rubik-Variable.ttf"
        WidgetColorTheme.FEDORA_ADWAITA -> "fonts/RedHatDisplay-Variable.ttf"
        WidgetColorTheme.HONOR_MAGIC -> "fonts/SpaceGrotesk-Variable.ttf"
        WidgetColorTheme.COLOR_OS -> "fonts/PlusJakartaSans-Variable.ttf"
        WidgetColorTheme.ORIGIN_OS -> "fonts/Outfit-Variable.ttf"
        WidgetColorTheme.ONE_UI -> "fonts/DMSans-Variable.ttf"
        else -> null
    }

    /**
     * Returns `true` for themes whose home-screen widget hero clock is rendered via a bitmap
     * (`UMAR_PASHA` dot-matrix clock, plus the 7 OS themes using SIL OFL 1.1 custom fonts).
     */
    fun usesCustomWidgetClockBitmap(theme: WidgetColorTheme): Boolean =
        theme == WidgetColorTheme.UMAR_PASHA || fontAssetPathFor(theme) != null

    fun regular(context: Context, theme: WidgetColorTheme): Typeface =
        resolve(context, theme, weight = 400, isBold = false)

    fun bold(context: Context, theme: WidgetColorTheme): Typeface =
        resolve(context, theme, weight = 700, isBold = true)

    private fun resolve(
        context: Context,
        theme: WidgetColorTheme,
        weight: Int,
        isBold: Boolean
    ): Typeface {
        if (theme == WidgetColorTheme.UMAR_PASHA) {
            return if (isBold) {
                Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            } else {
                Typeface.MONOSPACE
            }
        }
        val assetPath = fontAssetPathFor(theme)
            ?: return if (isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

        val cacheKey = "$assetPath@$weight"
        cache[cacheKey]?.let { return it }

        val built = runCatching {
            Typeface.Builder(context.applicationContext.assets, assetPath)
                .setFontVariationSettings("'wght' $weight")
                .build()
        }.getOrNull() ?: if (isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

        cache[cacheKey] = built
        return built
    }
}
