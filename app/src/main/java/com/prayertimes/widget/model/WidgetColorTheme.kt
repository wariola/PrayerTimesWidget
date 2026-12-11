package com.prayertimes.widget.model

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.prayertimes.widget.R

/**
 * Curated color palettes for both the home-screen widget and companion app.
 * Every theme automatically adapts to Android Light and Dark mode via `values-night/colors.xml`.
 */
enum class WidgetColorTheme(
    val displayName: String,
    val displayNameMs: String,
    @DrawableRes val widgetBgRes: Int,
    @DrawableRes val heroBgRes: Int,
    @DrawableRes val itemBgRes: Int,
    @DrawableRes val activePillRes: Int,
    @ColorRes val appBgColorRes: Int,
    @ColorRes val appCardColorRes: Int,
    @ColorRes val borderColorRes: Int,
    @ColorRes val heroTextColorRes: Int,
    @ColorRes val heroSubtextColorRes: Int,
    @ColorRes val heroGoldColorRes: Int,
    @ColorRes val pillBgColorRes: Int,
    @ColorRes val pillTextColorRes: Int,
    @ColorRes val textPrimaryColorRes: Int,
    @ColorRes val textSecondaryColorRes: Int,
    @ColorRes val textPassedColorRes: Int,
    @ColorRes val iconTintColorRes: Int
) {
    EMERALD(
        displayName = "Emerald & Gold",
        displayNameMs = "Zamrud & Emas",
        widgetBgRes = R.drawable.widget_background,
        heroBgRes = R.drawable.widget_hero_bg,
        itemBgRes = R.drawable.widget_prayer_item_bg,
        activePillRes = R.drawable.widget_prayer_active_bg,
        appBgColorRes = R.color.surface_bg,
        appCardColorRes = R.color.surface_card,
        borderColorRes = R.color.widget_border,
        heroTextColorRes = R.color.widget_hero_text,
        heroSubtextColorRes = R.color.widget_hero_subtext,
        heroGoldColorRes = R.color.widget_hero_gold,
        pillBgColorRes = R.color.widget_accent_pill,
        pillTextColorRes = R.color.widget_accent_on_pill,
        textPrimaryColorRes = R.color.widget_text_primary,
        textSecondaryColorRes = R.color.widget_text_secondary,
        textPassedColorRes = R.color.widget_text_passed,
        iconTintColorRes = R.color.widget_icon_tint
    ),
    SAPPHIRE(
        displayName = "Midnight Sapphire",
        displayNameMs = "Nilam Malam",
        widgetBgRes = R.drawable.widget_bg_sapphire,
        heroBgRes = R.drawable.widget_hero_bg_sapphire,
        itemBgRes = R.drawable.widget_item_bg_sapphire,
        activePillRes = R.drawable.widget_active_bg_sapphire,
        appBgColorRes = R.color.sapphire_app_bg,
        appCardColorRes = R.color.sapphire_app_card,
        borderColorRes = R.color.sapphire_border,
        heroTextColorRes = R.color.sapphire_hero_text,
        heroSubtextColorRes = R.color.sapphire_hero_subtext,
        heroGoldColorRes = R.color.sapphire_hero_gold,
        pillBgColorRes = R.color.sapphire_accent_pill,
        pillTextColorRes = R.color.sapphire_accent_on_pill,
        textPrimaryColorRes = R.color.sapphire_text_primary,
        textSecondaryColorRes = R.color.sapphire_text_secondary,
        textPassedColorRes = R.color.sapphire_text_passed,
        iconTintColorRes = R.color.sapphire_icon_tint
    ),
    OBSIDIAN(
        displayName = "Obsidian & Gold",
        displayNameMs = "Kaabah & Emas",
        widgetBgRes = R.drawable.widget_bg_obsidian,
        heroBgRes = R.drawable.widget_hero_bg_obsidian,
        itemBgRes = R.drawable.widget_item_bg_obsidian,
        activePillRes = R.drawable.widget_active_bg_obsidian,
        appBgColorRes = R.color.obsidian_app_bg,
        appCardColorRes = R.color.obsidian_app_card,
        borderColorRes = R.color.obsidian_border,
        heroTextColorRes = R.color.obsidian_hero_text,
        heroSubtextColorRes = R.color.obsidian_hero_subtext,
        heroGoldColorRes = R.color.obsidian_hero_gold,
        pillBgColorRes = R.color.obsidian_accent_pill,
        pillTextColorRes = R.color.obsidian_accent_on_pill,
        textPrimaryColorRes = R.color.obsidian_text_primary,
        textSecondaryColorRes = R.color.obsidian_text_secondary,
        textPassedColorRes = R.color.obsidian_text_passed,
        iconTintColorRes = R.color.obsidian_icon_tint
    ),
    DESERT(
        displayName = "Warm Desert Sand",
        displayNameMs = "Pasir & Gangsa",
        widgetBgRes = R.drawable.widget_bg_desert,
        heroBgRes = R.drawable.widget_hero_bg_desert,
        itemBgRes = R.drawable.widget_item_bg_desert,
        activePillRes = R.drawable.widget_active_bg_desert,
        appBgColorRes = R.color.desert_app_bg,
        appCardColorRes = R.color.desert_app_card,
        borderColorRes = R.color.desert_border,
        heroTextColorRes = R.color.desert_hero_text,
        heroSubtextColorRes = R.color.desert_hero_subtext,
        heroGoldColorRes = R.color.desert_hero_gold,
        pillBgColorRes = R.color.desert_accent_pill,
        pillTextColorRes = R.color.desert_accent_on_pill,
        textPrimaryColorRes = R.color.desert_text_primary,
        textSecondaryColorRes = R.color.desert_text_secondary,
        textPassedColorRes = R.color.desert_text_passed,
        iconTintColorRes = R.color.desert_icon_tint
    ),
    ANDALUSIA(
        displayName = "Andalusian Teal",
        displayNameMs = "Turquoise Andalusia",
        widgetBgRes = R.drawable.widget_bg_andalusia,
        heroBgRes = R.drawable.widget_hero_bg_andalusia,
        itemBgRes = R.drawable.widget_item_bg_andalusia,
        activePillRes = R.drawable.widget_active_bg_andalusia,
        appBgColorRes = R.color.andalusia_app_bg,
        appCardColorRes = R.color.andalusia_app_card,
        borderColorRes = R.color.andalusia_border,
        heroTextColorRes = R.color.andalusia_hero_text,
        heroSubtextColorRes = R.color.andalusia_hero_subtext,
        heroGoldColorRes = R.color.andalusia_hero_gold,
        pillBgColorRes = R.color.andalusia_accent_pill,
        pillTextColorRes = R.color.andalusia_accent_on_pill,
        textPrimaryColorRes = R.color.andalusia_text_primary,
        textSecondaryColorRes = R.color.andalusia_text_secondary,
        textPassedColorRes = R.color.andalusia_text_passed,
        iconTintColorRes = R.color.andalusia_icon_tint
    ),
    GLASS(
        displayName = "Transparent Glass",
        displayNameMs = "Kaca Lutsinar",
        widgetBgRes = R.drawable.widget_bg_glass,
        heroBgRes = R.drawable.widget_hero_bg_glass,
        itemBgRes = R.drawable.widget_item_bg_glass,
        activePillRes = R.drawable.widget_active_bg_glass,
        appBgColorRes = R.color.glass_app_bg,
        appCardColorRes = R.color.glass_app_card,
        borderColorRes = R.color.glass_border,
        heroTextColorRes = R.color.glass_hero_text,
        heroSubtextColorRes = R.color.glass_hero_subtext,
        heroGoldColorRes = R.color.glass_hero_gold,
        pillBgColorRes = R.color.glass_accent_pill,
        pillTextColorRes = R.color.glass_accent_on_pill,
        textPrimaryColorRes = R.color.glass_text_primary,
        textSecondaryColorRes = R.color.glass_text_secondary,
        textPassedColorRes = R.color.glass_text_passed,
        iconTintColorRes = R.color.glass_icon_tint
    ),
    AUNI_IZZAH(
        displayName = "Auni Izzah",
        displayNameMs = "Auni Izzah",
        widgetBgRes = R.drawable.widget_bg_auni,
        heroBgRes = R.drawable.widget_hero_bg_auni,
        itemBgRes = R.drawable.widget_item_bg_auni,
        activePillRes = R.drawable.widget_active_bg_auni,
        appBgColorRes = R.color.auni_app_bg,
        appCardColorRes = R.color.auni_app_card,
        borderColorRes = R.color.auni_border,
        heroTextColorRes = R.color.auni_hero_text,
        heroSubtextColorRes = R.color.auni_hero_subtext,
        heroGoldColorRes = R.color.auni_hero_gold,
        pillBgColorRes = R.color.auni_accent_pill,
        pillTextColorRes = R.color.auni_accent_on_pill,
        textPrimaryColorRes = R.color.auni_text_primary,
        textSecondaryColorRes = R.color.auni_text_secondary,
        textPassedColorRes = R.color.auni_text_passed,
        iconTintColorRes = R.color.auni_icon_tint
    ),
    CRIMSON_NOIR(
        displayName = "Manchester United",
        displayNameMs = "Manchester United",
        widgetBgRes = R.drawable.widget_bg_crimson,
        heroBgRes = R.drawable.widget_hero_bg_crimson,
        itemBgRes = R.drawable.widget_item_bg_crimson,
        activePillRes = R.drawable.widget_active_bg_crimson,
        appBgColorRes = R.color.crimson_app_bg,
        appCardColorRes = R.color.crimson_app_card,
        borderColorRes = R.color.crimson_border,
        heroTextColorRes = R.color.crimson_hero_text,
        heroSubtextColorRes = R.color.crimson_hero_subtext,
        heroGoldColorRes = R.color.crimson_hero_gold,
        pillBgColorRes = R.color.crimson_accent_pill,
        pillTextColorRes = R.color.crimson_accent_on_pill,
        textPrimaryColorRes = R.color.crimson_text_primary,
        textSecondaryColorRes = R.color.crimson_text_secondary,
        textPassedColorRes = R.color.crimson_text_passed,
        iconTintColorRes = R.color.crimson_icon_tint
    );

    fun labelFor(language: AppLanguage): String = when (language) {
        AppLanguage.MALAY -> displayNameMs
        AppLanguage.ENGLISH -> displayName
    }

    fun editionName(): String = if (this == AUNI_IZZAH) "Wardah Edition" else "Iwani Edition"

    @StringRes
    fun editionLabelRes(): Int = if (this == AUNI_IZZAH) {
        R.string.edition_label_wardah
    } else {
        R.string.edition_label
    }

    companion object {
        fun fromNameOrDefault(name: String?, default: WidgetColorTheme = EMERALD): WidgetColorTheme {
            if (name.isNullOrBlank()) return default
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
        }
    }
}
