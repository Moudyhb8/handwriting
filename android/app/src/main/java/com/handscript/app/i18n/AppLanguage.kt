package com.handscript.app.i18n

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

// Use the primary language only. A second device language is not a fallback for an unsupported first one.
internal fun uiLanguage(appTag: String?, systemTag: String): String {
    val tag = appTag?.takeIf { it.isNotBlank() } ?: systemTag
    return if (tag.substringBefore('-').substringBefore('_').equals("de", true)) "de" else "en"
}

internal object AppLanguage {
    private const val PREFERENCE = "application_locale"
    @Volatile var current = uiLanguage(null, Locale.getDefault().language)
        private set
    val german get() = current == "de"
    val locale: Locale get() = if (german) Locale.GERMAN else Locale.ENGLISH

    private fun settings(context: Context) = context.getSharedPreferences("entry", Context.MODE_PRIVATE)

    fun preference(context: Context): String {
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = requireNotNull(context.getSystemService(LocaleManager::class.java)).applicationLocales
            return if (locales.isEmpty) "" else uiLanguage(locales[0].language, "en")
        }
        return settings(context).getString(PREFERENCE, "").orEmpty()
    }

    fun resolve(context: Context): String {
        val system = if (Build.VERSION.SDK_INT >= 33)
            requireNotNull(context.getSystemService(LocaleManager::class.java)).systemLocales
        else Resources.getSystem().configuration.locales
        return uiLanguage(preference(context), system[0]?.language.orEmpty())
    }

    fun forActivity(base: Context): Context {
        // On an OS upgrade hand a saved pre-33 preference to Android exactly once.
        if (Build.VERSION.SDK_INT >= 33) {
            val prefs = settings(base)
            if (prefs.contains(PREFERENCE)) {
                val previous = prefs.getString(PREFERENCE, "").orEmpty()
                if (previous in listOf("de", "en") && preference(base).isEmpty())
                    requireNotNull(base.getSystemService(LocaleManager::class.java)).applicationLocales = LocaleList.forLanguageTags(previous)
                prefs.edit().remove(PREFERENCE).apply()
            }
        }
        current = resolve(base)
        val primary = base.resources.configuration.locales[0]
        if (primary.language == current) return base
        // This also keeps Android's layout direction and built-in Compose labels in the fallback language.
        return base.createConfigurationContext(Configuration().apply { setLocale(AppLanguage.locale) })
    }

    fun select(activity: Activity, tag: String) {
        require(tag in listOf("", "de", "en"))
        if (preference(activity) == tag) return
        if (Build.VERSION.SDK_INT >= 33) {
            requireNotNull(activity.getSystemService(LocaleManager::class.java)).applicationLocales = LocaleList.forLanguageTags(tag)
        } else {
            settings(activity).edit().putString(PREFERENCE, tag).apply()
            activity.recreate()
        }
    }
}
