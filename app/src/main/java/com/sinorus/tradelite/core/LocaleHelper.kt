package com.sinorus.tradelite.core

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

object LocaleHelper {
    private const val PREFS_NAME = "tradelite_prefs"
    private const val KEY_LANG = "app_language"

    private val _currentLang = MutableStateFlow("zh")
    val currentLang: StateFlow<String> = _currentLang.asStateFlow()

    fun init(context: Context) {
        val saved = getSavedLanguage(context)
        _currentLang.value = saved
    }

    fun getSavedLanguage(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG, "zh") ?: "zh"

    fun setLanguage(context: Context, langTag: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, langTag)
            .apply()
        val locale = Locale.forLanguageTag(langTag)
        Locale.setDefault(locale)
        _currentLang.value = langTag
    }

    fun createLocalizedContext(base: Context, langTag: String): Context {
        val locale = Locale.forLanguageTag(langTag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }

    fun wrapContext(base: Context): Context {
        val saved = getSavedLanguage(base)
        _currentLang.value = saved
        return createLocalizedContext(base, saved)
    }
}
