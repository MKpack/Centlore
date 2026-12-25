package com.centlore.app.core.locale

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.compositionLocalOf
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLanguageMode(val storageKey: String) {
    SYSTEM("SYSTEM"),
    ZH("ZH"),
    EN("EN"),
    ;

    companion object {
        fun fromStorageKey(raw: String?): AppLanguageMode =
            entries.firstOrNull { it.storageKey == raw } ?: SYSTEM
    }
}

val LocalCentloreLanguageMode = compositionLocalOf { AppLanguageMode.SYSTEM }

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

/**
 * 全版本（API 26–36）零闪烁多语言切换管理器：
 * - 持久化至 SharedPreferences，冷启动在 Activity.attachBaseContext 首帧即加载目标语言
 * - 运行时切换直接通过 Compose CompositionLocal 原地刷新 LocalContext / LocalConfiguration，
 *   不再触发 Activity.recreate() 或系统 LocaleManager 重建，彻底消除切语言时的屏幕闪烁
 */
object CentloreLocaleManager {
    private const val PREFS_NAME = "centlore_locale_prefs"
    private const val KEY_LANGUAGE = "app_language_mode"

    @Volatile
    private var initialized = false

    private val _languageMode = MutableStateFlow(AppLanguageMode.SYSTEM)
    val languageMode: StateFlow<AppLanguageMode> = _languageMode.asStateFlow()

    fun ensureInitialized(context: Context): AppLanguageMode {
        val persisted = getCurrentMode(context)
        if (!initialized || _languageMode.value != persisted) {
            initialized = true
            _languageMode.value = persisted
            Locale.setDefault(resolveTargetLocale(persisted))
        }
        return persisted
    }

    fun getCurrentMode(context: Context): AppLanguageMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguageMode.SYSTEM.storageKey)
        return AppLanguageMode.fromStorageKey(raw)
    }

    fun wrapContext(base: Context): Context {
        val mode = ensureInitialized(base)
        return createLocalizedContext(base, mode)
    }

    fun createLocalizedContext(base: Context, mode: AppLanguageMode): Context {
        val targetLocale = resolveTargetLocale(mode)
        Locale.setDefault(targetLocale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        config.setLocales(LocaleList(targetLocale))
        val configContext = base.createConfigurationContext(config)
        return if (base is Activity) {
            object : ContextWrapper(base) {
                override fun getResources(): Resources = configContext.resources
                override fun getAssets() = configContext.assets
            }
        } else {
            configContext
        }
    }

    fun setLanguageInPlace(context: Context, mode: AppLanguageMode) {
        val appContext = context.applicationContext ?: context
        if (_languageMode.value == mode && getCurrentMode(appContext) == mode) return

        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, mode.storageKey)
            .commit()

        val targetLocale = resolveTargetLocale(mode)
        Locale.setDefault(targetLocale)
        initialized = true
        _languageMode.value = mode
    }

    fun isEnglishNow(): Boolean {
        val locale = resolveTargetLocale(_languageMode.value)
        return locale.language.equals("en", ignoreCase = true)
    }

    fun resolveTargetLocale(mode: AppLanguageMode): Locale = when (mode) {
        AppLanguageMode.ZH -> Locale.SIMPLIFIED_CHINESE
        AppLanguageMode.EN -> Locale.ENGLISH
        AppLanguageMode.SYSTEM -> {
            val sysLocales = Resources.getSystem().configuration.locales
            if (!sysLocales.isEmpty) sysLocales[0] else Locale.getDefault()
        }
    }
}
