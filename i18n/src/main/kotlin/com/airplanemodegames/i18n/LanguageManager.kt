package com.airplanemodegames.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val badge: String
) {
    ENGLISH(code = "en", nativeName = "English", englishName = "English", badge = "EN"),
    TURKISH(code = "tr", nativeName = "Türkçe", englishName = "Turkish", badge = "TR"),
    GERMAN(code = "de", nativeName = "Deutsch", englishName = "German", badge = "DE"),
    FRENCH(code = "fr", nativeName = "Français", englishName = "French", badge = "FR"),
    SPANISH(code = "es", nativeName = "Español", englishName = "Spanish", badge = "ES"),
    CHINESE(code = "zh", nativeName = "简体中文", englishName = "Chinese", badge = "中文");

    fun toLocale(): Locale = when (this) {
        CHINESE -> Locale.SIMPLIFIED_CHINESE
        else -> Locale.forLanguageTag(code)
    }

    companion object {
        fun fromCode(code: String?): AppLanguage? {
            if (code.isNullOrBlank()) return null
            val normalized = code.lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
            return entries.firstOrNull { it.code == normalized }
        }
    }
}

object LanguageManager {
    private const val PREFS_NAME = "airplane_mode_games_settings"
    private const val KEY_LANGUAGE = "app_language"

    private val _language = MutableStateFlow(AppLanguage.ENGLISH)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    val current: AppLanguage
        get() = _language.value

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedCode = prefs.getString(KEY_LANGUAGE, null)
            val resolved = AppLanguage.fromCode(savedCode)
                ?: AppLanguage.fromCode(Locale.getDefault().language)
                ?: AppLanguage.ENGLISH
            _language.value = resolved
            Locale.setDefault(resolved.toLocale())
            initialized = true
        }
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _language.value = language
        Locale.setDefault(language.toLocale())
        initialized = true
    }

    fun setLanguageDirect(language: AppLanguage) {
        _language.value = language
    }
}

fun trText(
    en: String,
    tr: String,
    de: String,
    fr: String,
    es: String,
    zh: String,
    lang: AppLanguage = LanguageManager.current
): String = when (lang) {
    AppLanguage.ENGLISH -> en
    AppLanguage.TURKISH -> tr
    AppLanguage.GERMAN -> de
    AppLanguage.FRENCH -> fr
    AppLanguage.SPANISH -> es
    AppLanguage.CHINESE -> zh
}

@Composable
fun rememberAppLanguage(): AppLanguage {
    val lang by LanguageManager.language.collectAsState()
    return lang
}

@Composable
fun tr(
    en: String,
    tr: String,
    de: String,
    fr: String,
    es: String,
    zh: String
): String {
    val lang by LanguageManager.language.collectAsState()
    return trText(en = en, tr = tr, de = de, fr = fr, es = es, zh = zh, lang = lang)
}
