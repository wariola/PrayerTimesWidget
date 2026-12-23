package com.prayertimes.widget.model

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.prayertimes.widget.R

/**
 * Curated color palettes for both the home-screen widget and companion app.
 *
 * Every theme automatically adapts to Android Light and Dark mode via `values-night/colors.xml`.
 * Keeps both Play-Safe classic names ([classicDisplayName] / [classicDisplayNameMs]) and
 * club/OS display names ([clubDisplayName] / [clubDisplayNameMs]); flip
 * [USE_CLUB_THEME_NAMES] to `false` to revert all theme names cleanly in one line.
 */
enum class WidgetColorTheme(
    val clubDisplayName: String,
    val clubDisplayNameMs: String,
    val classicDisplayName: String,
    val classicDisplayNameMs: String,
    @DrawableRes val widgetBgRes: Int,
    @DrawableRes val heroBgRes: Int,
    @DrawableRes val itemBgRes: Int,
    @DrawableRes val activePillRes: Int,
    @DrawableRes val appIconBgRes: Int,
    @DrawableRes val appIconFgRes: Int,
    val launcherAliasName: String,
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
    @ColorRes val iconTintColorRes: Int,
    val usesLiveBlur: Boolean = false,
    val cardCornerRadiusDp: Float = 16f
) {
    DYNAMIC(
        clubDisplayName = "Dynamic (Material You)",
        clubDisplayNameMs = "Dinamik (Material You)",
        classicDisplayName = "Dynamic (Material You)",
        classicDisplayNameMs = "Dinamik (Material You)",
        widgetBgRes = R.drawable.widget_bg_dynamic,
        heroBgRes = R.drawable.widget_hero_bg_dynamic,
        itemBgRes = R.drawable.widget_item_bg_dynamic,
        activePillRes = R.drawable.widget_active_bg_dynamic,
        appIconBgRes = R.drawable.ic_launcher_bg_dynamic,
        appIconFgRes = R.drawable.ic_launcher_fg_dynamic,
        launcherAliasName = "com.prayertimes.widget.LauncherDynamic",
        appBgColorRes = R.color.dynamic_app_bg,
        appCardColorRes = R.color.dynamic_app_card,
        borderColorRes = R.color.dynamic_border,
        heroTextColorRes = R.color.dynamic_hero_text,
        heroSubtextColorRes = R.color.dynamic_hero_subtext,
        heroGoldColorRes = R.color.dynamic_hero_gold,
        pillBgColorRes = R.color.dynamic_accent_pill,
        pillTextColorRes = R.color.dynamic_accent_on_pill,
        textPrimaryColorRes = R.color.dynamic_text_primary,
        textSecondaryColorRes = R.color.dynamic_text_secondary,
        textPassedColorRes = R.color.dynamic_text_passed,
        iconTintColorRes = R.color.dynamic_icon_tint
    ),
    CRIMSON_NOIR(
        clubDisplayName = "Manchester United",
        clubDisplayNameMs = "Manchester United",
        classicDisplayName = "Crimson Noir",
        classicDisplayNameMs = "Merah & Hitam",
        widgetBgRes = R.drawable.widget_bg_crimson,
        heroBgRes = R.drawable.widget_hero_bg_crimson,
        itemBgRes = R.drawable.widget_item_bg_crimson,
        activePillRes = R.drawable.widget_active_bg_crimson,
        appIconBgRes = R.drawable.ic_launcher_bg_crimson,
        appIconFgRes = R.drawable.ic_launcher_fg_crimson,
        launcherAliasName = "com.prayertimes.widget.LauncherCrimson",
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
    ),
    GLASS(
        clubDisplayName = "Liquid Glass",
        clubDisplayNameMs = "Liquid Glass",
        classicDisplayName = "Liquid Glass",
        classicDisplayNameMs = "Kaca Cecair",
        widgetBgRes = R.drawable.widget_bg_glass,
        heroBgRes = R.drawable.widget_hero_bg_glass,
        itemBgRes = R.drawable.widget_item_bg_glass,
        activePillRes = R.drawable.widget_active_bg_glass,
        appIconBgRes = R.drawable.ic_launcher_bg_glass,
        appIconFgRes = R.drawable.ic_launcher_fg_glass,
        launcherAliasName = "com.prayertimes.widget.LauncherGlass",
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
        iconTintColorRes = R.color.glass_icon_tint,
        usesLiveBlur = true,
        cardCornerRadiusDp = 20f
    ),
    AUNI_IZZAH(
        clubDisplayName = "Auni Izzah",
        clubDisplayNameMs = "Auni Izzah",
        classicDisplayName = "Auni Izzah",
        classicDisplayNameMs = "Auni Izzah",
        widgetBgRes = R.drawable.widget_bg_auni,
        heroBgRes = R.drawable.widget_hero_bg_auni,
        itemBgRes = R.drawable.widget_item_bg_auni,
        activePillRes = R.drawable.widget_active_bg_auni,
        appIconBgRes = R.drawable.ic_launcher_bg_auni,
        appIconFgRes = R.drawable.ic_launcher_foreground,
        launcherAliasName = "com.prayertimes.widget.LauncherAuni",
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
    EMERALD(
        clubDisplayName = "Boston Celtics",
        clubDisplayNameMs = "Boston Celtics",
        classicDisplayName = "Emerald & Gold",
        classicDisplayNameMs = "Zamrud & Emas",
        widgetBgRes = R.drawable.widget_background,
        heroBgRes = R.drawable.widget_hero_bg,
        itemBgRes = R.drawable.widget_prayer_item_bg,
        activePillRes = R.drawable.widget_prayer_active_bg,
        appIconBgRes = R.drawable.ic_launcher_bg_emerald,
        appIconFgRes = R.drawable.ic_launcher_fg_emerald,
        launcherAliasName = "com.prayertimes.widget.LauncherEmerald",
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
    UMAR_PASHA(
        clubDisplayName = "Umar Pasha",
        clubDisplayNameMs = "Umar Pasha",
        classicDisplayName = "Umar Pasha",
        classicDisplayNameMs = "Umar Pasha",
        widgetBgRes = R.drawable.widget_bg_umar,
        heroBgRes = R.drawable.widget_hero_bg_umar,
        itemBgRes = R.drawable.widget_item_bg_umar,
        activePillRes = R.drawable.widget_active_bg_umar,
        appIconBgRes = R.drawable.ic_launcher_bg_umar,
        appIconFgRes = R.drawable.ic_launcher_fg_umar,
        launcherAliasName = "com.prayertimes.widget.LauncherUmar",
        appBgColorRes = R.color.umar_app_bg,
        appCardColorRes = R.color.umar_app_card,
        borderColorRes = R.color.umar_border,
        heroTextColorRes = R.color.umar_hero_text,
        heroSubtextColorRes = R.color.umar_hero_subtext,
        heroGoldColorRes = R.color.umar_hero_gold,
        pillBgColorRes = R.color.umar_accent_pill,
        pillTextColorRes = R.color.umar_accent_on_pill,
        textPrimaryColorRes = R.color.umar_text_primary,
        textSecondaryColorRes = R.color.umar_text_secondary,
        textPassedColorRes = R.color.umar_text_passed,
        iconTintColorRes = R.color.umar_icon_tint,
        cardCornerRadiusDp = 24f
    ),
    IBM_CARBON(
        clubDisplayName = "IBM Carbon",
        clubDisplayNameMs = "IBM Carbon",
        classicDisplayName = "Carbon Grid",
        classicDisplayNameMs = "Grid Karbon",
        widgetBgRes = R.drawable.widget_bg_carbon,
        heroBgRes = R.drawable.widget_hero_bg_carbon,
        itemBgRes = R.drawable.widget_item_bg_carbon,
        activePillRes = R.drawable.widget_active_bg_carbon,
        appIconBgRes = R.drawable.ic_launcher_bg_carbon,
        appIconFgRes = R.drawable.ic_launcher_fg_carbon,
        launcherAliasName = "com.prayertimes.widget.LauncherCarbon",
        appBgColorRes = R.color.carbon_app_bg,
        appCardColorRes = R.color.carbon_app_card,
        borderColorRes = R.color.carbon_border,
        heroTextColorRes = R.color.carbon_hero_text,
        heroSubtextColorRes = R.color.carbon_hero_subtext,
        heroGoldColorRes = R.color.carbon_hero_gold,
        pillBgColorRes = R.color.carbon_accent_pill,
        pillTextColorRes = R.color.carbon_accent_on_pill,
        textPrimaryColorRes = R.color.carbon_text_primary,
        textSecondaryColorRes = R.color.carbon_text_secondary,
        textPassedColorRes = R.color.carbon_text_passed,
        iconTintColorRes = R.color.carbon_icon_tint,
        cardCornerRadiusDp = 2f
    ),
    ONE_UI(
        clubDisplayName = "Samsung One UI",
        clubDisplayNameMs = "Samsung One UI",
        classicDisplayName = "One Slate",
        classicDisplayNameMs = "Batu Satu",
        widgetBgRes = R.drawable.widget_bg_oneui,
        heroBgRes = R.drawable.widget_hero_bg_oneui,
        itemBgRes = R.drawable.widget_item_bg_oneui,
        activePillRes = R.drawable.widget_active_bg_oneui,
        appIconBgRes = R.drawable.ic_launcher_bg_oneui,
        appIconFgRes = R.drawable.ic_launcher_fg_white,
        launcherAliasName = "com.prayertimes.widget.LauncherOneUi",
        appBgColorRes = R.color.oneui_app_bg,
        appCardColorRes = R.color.oneui_app_card,
        borderColorRes = R.color.oneui_border,
        heroTextColorRes = R.color.oneui_hero_text,
        heroSubtextColorRes = R.color.oneui_hero_subtext,
        heroGoldColorRes = R.color.oneui_hero_gold,
        pillBgColorRes = R.color.oneui_accent_pill,
        pillTextColorRes = R.color.oneui_accent_on_pill,
        textPrimaryColorRes = R.color.oneui_text_primary,
        textSecondaryColorRes = R.color.oneui_text_secondary,
        textPassedColorRes = R.color.oneui_text_passed,
        iconTintColorRes = R.color.oneui_icon_tint,
        cardCornerRadiusDp = 26f
    ),
    ORIGIN_OS(
        clubDisplayName = "Vivo OriginOS",
        clubDisplayNameMs = "Vivo OriginOS",
        classicDisplayName = "Atomic Coral",
        classicDisplayNameMs = "Atom Karang",
        widgetBgRes = R.drawable.widget_bg_origin,
        heroBgRes = R.drawable.widget_hero_bg_origin,
        itemBgRes = R.drawable.widget_item_bg_origin,
        activePillRes = R.drawable.widget_active_bg_origin,
        appIconBgRes = R.drawable.ic_launcher_bg_origin,
        appIconFgRes = R.drawable.ic_launcher_fg_origin,
        launcherAliasName = "com.prayertimes.widget.LauncherOrigin",
        appBgColorRes = R.color.origin_app_bg,
        appCardColorRes = R.color.origin_app_card,
        borderColorRes = R.color.origin_border,
        heroTextColorRes = R.color.origin_hero_text,
        heroSubtextColorRes = R.color.origin_hero_subtext,
        heroGoldColorRes = R.color.origin_hero_gold,
        pillBgColorRes = R.color.origin_accent_pill,
        pillTextColorRes = R.color.origin_accent_on_pill,
        textPrimaryColorRes = R.color.origin_text_primary,
        textSecondaryColorRes = R.color.origin_text_secondary,
        textPassedColorRes = R.color.origin_text_passed,
        iconTintColorRes = R.color.origin_icon_tint,
        usesLiveBlur = true,
        cardCornerRadiusDp = 24f
    ),
    COLOR_OS(
        clubDisplayName = "OPPO ColorOS",
        clubDisplayNameMs = "OPPO ColorOS",
        classicDisplayName = "Aquamorphic",
        classicDisplayNameMs = "Akuamorfik",
        widgetBgRes = R.drawable.widget_bg_coloros,
        heroBgRes = R.drawable.widget_hero_bg_coloros,
        itemBgRes = R.drawable.widget_item_bg_coloros,
        activePillRes = R.drawable.widget_active_bg_coloros,
        appIconBgRes = R.drawable.ic_launcher_bg_coloros,
        appIconFgRes = R.drawable.ic_launcher_fg_coloros,
        launcherAliasName = "com.prayertimes.widget.LauncherColorOs",
        appBgColorRes = R.color.coloros_app_bg,
        appCardColorRes = R.color.coloros_app_card,
        borderColorRes = R.color.coloros_border,
        heroTextColorRes = R.color.coloros_hero_text,
        heroSubtextColorRes = R.color.coloros_hero_subtext,
        heroGoldColorRes = R.color.coloros_hero_gold,
        pillBgColorRes = R.color.coloros_accent_pill,
        pillTextColorRes = R.color.coloros_accent_on_pill,
        textPrimaryColorRes = R.color.coloros_text_primary,
        textSecondaryColorRes = R.color.coloros_text_secondary,
        textPassedColorRes = R.color.coloros_text_passed,
        iconTintColorRes = R.color.coloros_icon_tint,
        usesLiveBlur = true,
        cardCornerRadiusDp = 24f
    ),
    HONOR_MAGIC(
        clubDisplayName = "HONOR MagicOS",
        clubDisplayNameMs = "HONOR MagicOS",
        classicDisplayName = "Magic Prism",
        classicDisplayNameMs = "Prisma Magik",
        widgetBgRes = R.drawable.widget_bg_honor,
        heroBgRes = R.drawable.widget_hero_bg_honor,
        itemBgRes = R.drawable.widget_item_bg_honor,
        activePillRes = R.drawable.widget_active_bg_honor,
        appIconBgRes = R.drawable.ic_launcher_bg_honor,
        appIconFgRes = R.drawable.ic_launcher_fg_honor,
        launcherAliasName = "com.prayertimes.widget.LauncherHonor",
        appBgColorRes = R.color.honor_app_bg,
        appCardColorRes = R.color.honor_app_card,
        borderColorRes = R.color.honor_border,
        heroTextColorRes = R.color.honor_hero_text,
        heroSubtextColorRes = R.color.honor_hero_subtext,
        heroGoldColorRes = R.color.honor_hero_gold,
        pillBgColorRes = R.color.honor_accent_pill,
        pillTextColorRes = R.color.honor_accent_on_pill,
        textPrimaryColorRes = R.color.honor_text_primary,
        textSecondaryColorRes = R.color.honor_text_secondary,
        textPassedColorRes = R.color.honor_text_passed,
        iconTintColorRes = R.color.honor_icon_tint,
        usesLiveBlur = true,
        cardCornerRadiusDp = 22f
    ),
    UBUNTU_YARU(
        clubDisplayName = "Ubuntu",
        clubDisplayNameMs = "Ubuntu",
        classicDisplayName = "Aubergine Orange",
        classicDisplayNameMs = "Terung & Oren",
        widgetBgRes = R.drawable.widget_bg_ubuntu,
        heroBgRes = R.drawable.widget_hero_bg_ubuntu,
        itemBgRes = R.drawable.widget_item_bg_ubuntu,
        activePillRes = R.drawable.widget_active_bg_ubuntu,
        appIconBgRes = R.drawable.ic_launcher_bg_ubuntu,
        appIconFgRes = R.drawable.ic_launcher_fg_ubuntu,
        launcherAliasName = "com.prayertimes.widget.LauncherUbuntu",
        appBgColorRes = R.color.ubuntu_app_bg,
        appCardColorRes = R.color.ubuntu_app_card,
        borderColorRes = R.color.ubuntu_border,
        heroTextColorRes = R.color.ubuntu_hero_text,
        heroSubtextColorRes = R.color.ubuntu_hero_subtext,
        heroGoldColorRes = R.color.ubuntu_hero_gold,
        pillBgColorRes = R.color.ubuntu_accent_pill,
        pillTextColorRes = R.color.ubuntu_accent_on_pill,
        textPrimaryColorRes = R.color.ubuntu_text_primary,
        textSecondaryColorRes = R.color.ubuntu_text_secondary,
        textPassedColorRes = R.color.ubuntu_text_passed,
        iconTintColorRes = R.color.ubuntu_icon_tint,
        cardCornerRadiusDp = 14f
    ),
    FEDORA_ADWAITA(
        clubDisplayName = "Fedora",
        clubDisplayNameMs = "Fedora",
        classicDisplayName = "Fedora Cobalt",
        classicDisplayNameMs = "Kobalt Fedora",
        widgetBgRes = R.drawable.widget_bg_fedora,
        heroBgRes = R.drawable.widget_hero_bg_fedora,
        itemBgRes = R.drawable.widget_item_bg_fedora,
        activePillRes = R.drawable.widget_active_bg_fedora,
        appIconBgRes = R.drawable.ic_launcher_bg_fedora,
        appIconFgRes = R.drawable.ic_launcher_fg_fedora,
        launcherAliasName = "com.prayertimes.widget.LauncherFedora",
        appBgColorRes = R.color.fedora_app_bg,
        appCardColorRes = R.color.fedora_app_card,
        borderColorRes = R.color.fedora_border,
        heroTextColorRes = R.color.fedora_hero_text,
        heroSubtextColorRes = R.color.fedora_hero_subtext,
        heroGoldColorRes = R.color.fedora_hero_gold,
        pillBgColorRes = R.color.fedora_accent_pill,
        pillTextColorRes = R.color.fedora_accent_on_pill,
        textPrimaryColorRes = R.color.fedora_text_primary,
        textSecondaryColorRes = R.color.fedora_text_secondary,
        textPassedColorRes = R.color.fedora_text_passed,
        iconTintColorRes = R.color.fedora_icon_tint,
        cardCornerRadiusDp = 16f
    ),
    HYPER_OS(
        clubDisplayName = "Xiaomi HyperOS",
        clubDisplayNameMs = "Xiaomi HyperOS",
        classicDisplayName = "Hyper Glass",
        classicDisplayNameMs = "Kaca Hiper",
        widgetBgRes = R.drawable.widget_bg_hyperos,
        heroBgRes = R.drawable.widget_hero_bg_hyperos,
        itemBgRes = R.drawable.widget_item_bg_hyperos,
        activePillRes = R.drawable.widget_active_bg_hyperos,
        appIconBgRes = R.drawable.ic_launcher_bg_hyperos,
        appIconFgRes = R.drawable.ic_launcher_fg_hyperos,
        launcherAliasName = "com.prayertimes.widget.LauncherHyperOs",
        appBgColorRes = R.color.hyperos_app_bg,
        appCardColorRes = R.color.hyperos_app_card,
        borderColorRes = R.color.hyperos_border,
        heroTextColorRes = R.color.hyperos_hero_text,
        heroSubtextColorRes = R.color.hyperos_hero_subtext,
        heroGoldColorRes = R.color.hyperos_hero_gold,
        pillBgColorRes = R.color.hyperos_accent_pill,
        pillTextColorRes = R.color.hyperos_accent_on_pill,
        textPrimaryColorRes = R.color.hyperos_text_primary,
        textSecondaryColorRes = R.color.hyperos_text_secondary,
        textPassedColorRes = R.color.hyperos_text_passed,
        iconTintColorRes = R.color.hyperos_icon_tint,
        usesLiveBlur = true,
        cardCornerRadiusDp = 24f
    );

    fun labelFor(
        language: AppLanguage,
        useClubNames: Boolean = USE_CLUB_THEME_NAMES
    ): String = when {
        useClubNames && language == AppLanguage.MALAY -> clubDisplayNameMs
        useClubNames -> clubDisplayName
        language == AppLanguage.MALAY -> classicDisplayNameMs
        else -> classicDisplayName
    }

    @ColorRes
    fun blurWindowScrimColorRes(): Int = when (this) {
        GLASS -> R.color.glass_blur_window_scrim
        ORIGIN_OS -> R.color.origin_blur_window_scrim
        COLOR_OS -> R.color.coloros_blur_window_scrim
        HONOR_MAGIC -> R.color.honor_blur_window_scrim
        HYPER_OS -> R.color.hyperos_blur_window_scrim
        else -> appBgColorRes
    }

    @ColorRes
    fun blurCardBgColorRes(): Int = when (this) {
        GLASS -> R.color.glass_blur_card_bg
        ORIGIN_OS -> R.color.origin_blur_card_bg
        COLOR_OS -> R.color.coloros_blur_card_bg
        HONOR_MAGIC -> R.color.honor_blur_card_bg
        HYPER_OS -> R.color.hyperos_blur_card_bg
        else -> appCardColorRes
    }

    companion object {
        /** Flip to `false` to revert all theme labels back to classic Play-Safe color names. */
        const val USE_CLUB_THEME_NAMES: Boolean = true

        fun fromNameOrDefault(name: String?, default: WidgetColorTheme = EMERALD): WidgetColorTheme {
            if (name.isNullOrBlank()) return default
            return when (name.uppercase()) {
                "DESERT" -> HONOR_MAGIC
                "SAPPHIRE" -> FEDORA_ADWAITA
                "OBSIDIAN", "HTC_SENSE" -> HYPER_OS
                "ANDALUSIA" -> UBUNTU_YARU
                else -> entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
            }
        }
    }
}
