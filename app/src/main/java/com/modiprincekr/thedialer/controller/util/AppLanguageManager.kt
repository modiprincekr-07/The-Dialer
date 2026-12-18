package com.modiprincekr.thedialer.controller.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.text.TextUtilsCompat
import androidx.core.view.ViewCompat
import java.util.Locale

enum class LanguageRegionGroup(val title: String) {
    DEFAULT("Default"),
    SOUTH_ASIA("South Asia"),
    EAST_SOUTHEAST_ASIA("East & Southeast Asia"),
    MIDDLE_EAST("Middle East"),
    EUROPE_AMERICAS("Europe & Americas")
}

data class AppLanguage(
    val code: String,
    val title: String,
    val nativeTitle: String,
    val subtitle: String,
    val regionGroup: LanguageRegionGroup = LanguageRegionGroup.DEFAULT,
    val isRtl: Boolean = false
)

object AppLanguageManager {

    private val RTL_LANGUAGE_CODES = setOf("ar", "ur", "fa", "he", "iw")

    val SUPPORTED_LANGUAGES = listOf(
        // Default
        AppLanguage(
            code = PreferenceManager.LANGUAGE_SYSTEM,
            title = "System default",
            nativeTitle = "System default",
            subtitle = "Follow System",
            regionGroup = LanguageRegionGroup.DEFAULT
        ),
        AppLanguage(
            code = PreferenceManager.LANGUAGE_ENGLISH,
            title = "English",
            nativeTitle = "English",
            subtitle = "United States / International",
            regionGroup = LanguageRegionGroup.DEFAULT
        ),

        // South Asia
        AppLanguage(
            code = PreferenceManager.LANGUAGE_HINDI,
            title = "Hindi",
            nativeTitle = "हिन्दी",
            subtitle = "India",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),
        AppLanguage(
            code = "bn",
            title = "Bengali",
            nativeTitle = "বাংলা",
            subtitle = "Bangladesh / India",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),
        AppLanguage(
            code = "mr",
            title = "Marathi",
            nativeTitle = "मराठी",
            subtitle = "India",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),
        AppLanguage(
            code = "ur",
            title = "Urdu",
            nativeTitle = "اردو",
            subtitle = "Pakistan / India • RTL",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA,
            isRtl = true
        ),
        AppLanguage(
            code = PreferenceManager.LANGUAGE_TAMIL,
            title = "Tamil",
            nativeTitle = "தமிழ்",
            subtitle = "India / Sri Lanka / Singapore / Malaysia",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),
        AppLanguage(
            code = "te",
            title = "Telugu",
            nativeTitle = "తెలుగు",
            subtitle = "India",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),
        AppLanguage(
            code = "gu",
            title = "Gujarati",
            nativeTitle = "ગુજરાતી",
            subtitle = "India",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),
        AppLanguage(
            code = "ml",
            title = "Malayalam",
            nativeTitle = "മലയാളം",
            subtitle = "India",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),
        AppLanguage(
            code = "pa",
            title = "Punjabi",
            nativeTitle = "ਪੰਜਾਬੀ",
            subtitle = "India / Pakistan",
            regionGroup = LanguageRegionGroup.SOUTH_ASIA
        ),

        // East & Southeast Asia
        AppLanguage(
            code = "zh",
            title = "Chinese",
            nativeTitle = "简体中文",
            subtitle = "China / Singapore",
            regionGroup = LanguageRegionGroup.EAST_SOUTHEAST_ASIA
        ),
        AppLanguage(
            code = "ja",
            title = "Japanese",
            nativeTitle = "日本語",
            subtitle = "Japan",
            regionGroup = LanguageRegionGroup.EAST_SOUTHEAST_ASIA
        ),
        AppLanguage(
            code = "ko",
            title = "Korean",
            nativeTitle = "한국어",
            subtitle = "South Korea",
            regionGroup = LanguageRegionGroup.EAST_SOUTHEAST_ASIA
        ),
        AppLanguage(
            code = "th",
            title = "Thai",
            nativeTitle = "ไทย",
            subtitle = "Thailand",
            regionGroup = LanguageRegionGroup.EAST_SOUTHEAST_ASIA
        ),
        AppLanguage(
            code = "vi",
            title = "Vietnamese",
            nativeTitle = "Tiếng Việt",
            subtitle = "Vietnam",
            regionGroup = LanguageRegionGroup.EAST_SOUTHEAST_ASIA
        ),

        // Middle East
        AppLanguage(
            code = PreferenceManager.LANGUAGE_ARABIC,
            title = "Arabic",
            nativeTitle = "العربية",
            subtitle = "Middle East / North Africa • RTL",
            regionGroup = LanguageRegionGroup.MIDDLE_EAST,
            isRtl = true
        ),
        AppLanguage(
            code = "fa",
            title = "Persian",
            nativeTitle = "فارسی",
            subtitle = "Iran / Afghanistan / Tajikistan • RTL",
            regionGroup = LanguageRegionGroup.MIDDLE_EAST,
            isRtl = true
        ),
        AppLanguage(
            code = "tr",
            title = "Turkish",
            nativeTitle = "Türkçe",
            subtitle = "Turkey",
            regionGroup = LanguageRegionGroup.MIDDLE_EAST
        ),
        AppLanguage(
            code = "he",
            title = "Hebrew",
            nativeTitle = "עברית",
            subtitle = "Israel / Middle East • RTL",
            regionGroup = LanguageRegionGroup.MIDDLE_EAST,
            isRtl = true
        ),

        // Europe & Americas
        AppLanguage(
            code = "es",
            title = "Spanish",
            nativeTitle = "Español",
            subtitle = "Spain / Latin America",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        ),
        AppLanguage(
            code = "pt",
            title = "Portuguese",
            nativeTitle = "Português",
            subtitle = "Brazil / Portugal",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        ),
        AppLanguage(
            code = "fr",
            title = "French",
            nativeTitle = "Français",
            subtitle = "France / Canada / Africa",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        ),
        AppLanguage(
            code = "de",
            title = "German",
            nativeTitle = "Deutsch",
            subtitle = "Germany / Austria / Switzerland",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        ),
        AppLanguage(
            code = "it",
            title = "Italian",
            nativeTitle = "Italiano",
            subtitle = "Italy",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        ),
        AppLanguage(
            code = "ru",
            title = "Russian",
            nativeTitle = "Русский",
            subtitle = "Russia / Eastern Europe",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        ),
        AppLanguage(
            code = "nl",
            title = "Dutch",
            nativeTitle = "Nederlands",
            subtitle = "Netherlands / Belgium",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        ),
        AppLanguage(
            code = "id",
            title = "Indonesian",
            nativeTitle = "Bahasa Indonesia",
            subtitle = "Indonesia",
            regionGroup = LanguageRegionGroup.EUROPE_AMERICAS
        )
    )

    fun groupedLanguages(): List<Pair<LanguageRegionGroup, List<AppLanguage>>> {
        val grouped = SUPPORTED_LANGUAGES.groupBy { it.regionGroup }
        return LanguageRegionGroup.entries.mapNotNull { group ->
            grouped[group]?.takeIf { it.isNotEmpty() }?.let { group to it }
        }
    }

    fun getLanguageByCode(code: String): AppLanguage {
        val normalized = if (code.equals("iw", ignoreCase = true)) "he" else code
        return SUPPORTED_LANGUAGES.firstOrNull { it.code.equals(normalized, ignoreCase = true) }
            ?: SUPPORTED_LANGUAGES.first()
    }

    /**
     * Determines whether the given [langCode] requires Right-to-Left (RTL) layout.
     * Supports Arabic (`ar`), Urdu (`ur`), Persian (`fa`), and Hebrew (`he`/`iw`), plus System default.
     */
    fun isRtl(context: Context? = null, langCode: String): Boolean {
        val clean = langCode.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
        if (clean == PreferenceManager.LANGUAGE_SYSTEM || clean.isBlank()) {
            val locale = Locale.getDefault()
            return TextUtilsCompat.getLayoutDirectionFromLocale(locale) == ViewCompat.LAYOUT_DIRECTION_RTL
        }
        return clean in RTL_LANGUAGE_CODES
    }

    /**
     * Wraps a base [Context] with the configuration for [langCode].
     * Useful in [Activity.attachBaseContext].
     */
    fun wrapContext(baseContext: Context, langCode: String): Context {
        if (langCode == PreferenceManager.LANGUAGE_SYSTEM || langCode.isBlank()) {
            return baseContext
        }
        return try {
            val locale = Locale.forLanguageTag(langCode)
            Locale.setDefault(locale)
            val config = Configuration(baseContext.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            baseContext.createConfigurationContext(config)
        } catch (_: Throwable) {
            baseContext
        }
    }

    /**
     * Applies the desired app language across both Android OS level (Android 13+ LocaleManager
     * and AppCompatDelegate) and the current Activity/Context.
     */
    fun applyLocale(context: Context, langCode: String, recreateActivity: Boolean = true) {
        try {
            if (langCode == PreferenceManager.LANGUAGE_SYSTEM) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    try {
                        context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                            LocaleList.getEmptyLocaleList()
                    } catch (_: Throwable) {}
                }
            } else {
                val locale = Locale.forLanguageTag(langCode)
                Locale.setDefault(locale)
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(langCode))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    try {
                        context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                            LocaleList.forLanguageTags(langCode)
                    } catch (_: Throwable) {}
                }
            }
        } catch (_: Throwable) {}

        if (recreateActivity && context is Activity) {
            try {
                context.recreate()
            } catch (_: Throwable) {}
        }
    }
}
