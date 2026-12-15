package com.goldsilver.livecalc.util

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
data class SupportedLanguageOption(
    val tag: String,
    val endonym: String,
    val englishName: String,
    val isIndianOrDefault: Boolean
)

/**
 * Provides localized [Context] instances for background workers, notifications, share helpers,
 * and Compose dynamic configuration updates (pre-API 33 compatible) plus supported language metadata.
 */
object LocalizedContextProvider {

    val SUPPORTED_LANGUAGES: List<SupportedLanguageOption> = listOf(
        SupportedLanguageOption("en", "English", "English", isIndianOrDefault = true),
        SupportedLanguageOption("hi", "हिन्दी", "Hindi", isIndianOrDefault = true),
        SupportedLanguageOption("gu", "ગુજરાતી", "Gujarati", isIndianOrDefault = true),
        SupportedLanguageOption("mr", "मराठी", "Marathi", isIndianOrDefault = true),
        SupportedLanguageOption("bn", "বাংলা", "Bengali", isIndianOrDefault = true),
        SupportedLanguageOption("pa", "ਪੰਜਾਬੀ", "Punjabi", isIndianOrDefault = true),
        SupportedLanguageOption("ar", "العربية", "Arabic", isIndianOrDefault = false)
    )

    val INDIAN_AND_DEFAULT_LANGUAGES: List<SupportedLanguageOption> =
        SUPPORTED_LANGUAGES.filter { it.isIndianOrDefault }

    val GLOBAL_LANGUAGES: List<SupportedLanguageOption> =
        SUPPORTED_LANGUAGES.filter { !it.isIndianOrDefault }

    fun normalizeTag(input: String?): String {
        if (input.isNullOrBlank()) return "en"
        val base = input.trim().substringBefore('-').substringBefore('_').lowercase(Locale.US)
        return when (base) {
            "hindi", "hi" -> "hi"
            "gujarati", "gu" -> "gu"
            "marathi", "mr" -> "mr"
            "bengali", "bn" -> "bn"
            "punjabi", "pa" -> "pa"
            "arabic", "ar" -> "ar"
            else -> "en"
        }
    }

    fun optionForTag(tagOrName: String?): SupportedLanguageOption {
        val tag = normalizeTag(tagOrName)
        return SUPPORTED_LANGUAGES.firstOrNull { it.tag == tag } ?: SUPPORTED_LANGUAGES.first()
    }

    fun isRtl(tagOrName: String?): Boolean = normalizeTag(tagOrName) == "ar"

    fun localeForTag(tagOrName: String?): Locale {
        return when (normalizeTag(tagOrName)) {
            "hi" -> Locale.Builder().setLanguage("hi").setRegion("IN").build()
            "gu" -> Locale.Builder().setLanguage("gu").setRegion("IN").build()
            "mr" -> Locale.Builder().setLanguage("mr").setRegion("IN").build()
            "bn" -> Locale.Builder().setLanguage("bn").setRegion("IN").build()
            "pa" -> Locale.Builder().setLanguage("pa").setRegion("IN").build()
            "ar" -> Locale.Builder().setLanguage("ar").setRegion("AE").build()
            else -> Locale.Builder().setLanguage("en").setRegion("IN").build()
        }
    }

    fun createLocalizedContext(base: Context, languageTag: String): Context {
        val targetLocale = localeForTag(languageTag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        config.setLayoutDirection(targetLocale)
        return base.createConfigurationContext(config)
    }
}
