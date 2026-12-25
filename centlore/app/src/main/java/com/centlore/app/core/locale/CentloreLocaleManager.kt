package com.centlore.app.core.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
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

/**
 * 全版本（API 26–36）可靠的原生多语言切换管理器：
 * - 同步落盘 SharedPreferences，确保 Activity.attachBaseContext 首帧即可零闪烁加载目标语言
 * - Android 13+ (API 33+) 同步写入系统 LocaleManager.applicationLocales，与系统「应用语言」设置保持一致
 * - 切换后安全重建 Activity（配合 MainActivity 的 rememberSaveable 路由恢复，原地刷新语言且不跳回首页）
 */
object CentloreLocaleManager {
    private const val PREFS_NAME = "centlore_locale_prefs"
    private const val KEY_LANGUAGE = "app_language_mode"

    fun getCurrentMode(context: Context): AppLanguageMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguageMode.SYSTEM.storageKey)
        return AppLanguageMode.fromStorageKey(raw)
    }

    fun wrapContext(base: Context): Context {
        val mode = getCurrentMode(base)
        val targetLocale = resolveTargetLocale(mode)
        Locale.setDefault(targetLocale)

        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        config.setLocales(LocaleList(targetLocale))
        return base.createConfigurationContext(config)
    }

    fun applyLanguage(activity: Activity, mode: AppLanguageMode) {
        val current = getCurrentMode(activity)
        if (current == mode) return

        // 同步 commit 确保重建后 attachBaseContext 立刻读到最新配置
        activity.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, mode.storageKey)
            .commit()

        val targetLocale = resolveTargetLocale(mode)
        Locale.setDefault(targetLocale)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = activity.getSystemService(LocaleManager::class.java)
            if (localeManager != null) {
                val list = when (mode) {
                    AppLanguageMode.SYSTEM -> LocaleList.getEmptyLocaleList()
                    AppLanguageMode.ZH -> LocaleList.forLanguageTags("zh-CN")
                    AppLanguageMode.EN -> LocaleList.forLanguageTags("en")
                }
                localeManager.applicationLocales = list
                return
            }
        }
        activity.recreate()
    }

    private fun resolveTargetLocale(mode: AppLanguageMode): Locale = when (mode) {
        AppLanguageMode.ZH -> Locale.SIMPLIFIED_CHINESE
        AppLanguageMode.EN -> Locale.ENGLISH
        AppLanguageMode.SYSTEM -> {
            val sysLocales = Resources.getSystem().configuration.locales
            if (!sysLocales.isEmpty) sysLocales[0] else Locale.getDefault()
        }
    }
}
