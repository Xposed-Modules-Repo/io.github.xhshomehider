package io.github.xhshomehider.core.model

import java.util.Locale

enum class AppLanguage(val id: String) {
    SYSTEM("system"),
    ZH("zh"),
    EN("en");

    fun resolveIsEnglish(systemLocale: Locale = Locale.getDefault()): Boolean = when (this) {
        ZH -> false
        EN -> true
        SYSTEM -> !systemLocale.language.equals("zh", ignoreCase = true)
    }

    companion object {
        fun fromId(id: String?): AppLanguage =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class FloatingPillMode(val id: String) {
    LAST_MINUTE("last_minute"),
    ALWAYS("always"),
    OFF("off");

    companion object {
        fun fromId(id: String?): FloatingPillMode =
            entries.firstOrNull { it.id == id } ?: LAST_MINUTE
    }
}

data class ModuleConfig(
    val masterEnabled: Boolean = DEFAULT_MASTER_ENABLED,
    val mutePlayer: Boolean = DEFAULT_MUTE_PLAYER,
    val allowFollowTab: Boolean = DEFAULT_ALLOW_FOLLOW_TAB,
    val adaptiveOverlayTheme: Boolean = DEFAULT_ADAPTIVE_OVERLAY_THEME,
    val hideMarketTab: Boolean = DEFAULT_HIDE_MARKET_TAB,
    val hidePostButton: Boolean = DEFAULT_HIDE_POST_BUTTON,
    val hideMessagesTab: Boolean = DEFAULT_HIDE_MESSAGES_TAB,
    val showHint: Boolean = DEFAULT_SHOW_HINT,
    val customQuote: String = DEFAULT_QUOTE,
    val showQuotaOnOverlay: Boolean = DEFAULT_SHOW_QUOTA_ON_OVERLAY,

    val timerEnabled: Boolean = DEFAULT_TIMER_ENABLED,
    val defaultSessionMinutes: Int = DEFAULT_SESSION_MIN,
    val maxSessionMinutes: Int = DEFAULT_MAX_SESSION_MIN,
    val cooldownMinutes: Int = DEFAULT_COOLDOWN_MIN,
    val remindEnabled: Boolean = DEFAULT_REMIND_ENABLED,
    val floatingPillMode: FloatingPillMode = FloatingPillMode.LAST_MINUTE,

    // 每日总配额上限：默认关闭，按需开启调节
    val dailyLimitEnabled: Boolean = DEFAULT_DAILY_LIMIT_ENABLED,
    val dailyMaxMinutes: Int = DEFAULT_DAILY_MAX_MIN,
    val dailyMaxSessions: Int = DEFAULT_DAILY_MAX_SESSIONS,
    val dayResetHour: Int = DEFAULT_DAY_RESET_HOUR,

    // 夜间 / 专注宵禁：默认关闭，按需开启调节
    val curfewEnabled: Boolean = DEFAULT_CURFEW_ENABLED,
    val curfewStartMinute: Int = DEFAULT_CURFEW_START_MIN,
    val curfewEndMinute: Int = DEFAULT_CURFEW_END_MIN,

    val language: AppLanguage = AppLanguage.SYSTEM,
    val diagnosticEnabled: Boolean = DEFAULT_DIAGNOSTIC,
    val forceLockRequestedAtMs: Long = 0L,
    val configVersion: Long = 1L
) {
    /** 永久屏蔽模式：开启后始终锁定首页并彻底移除「刷一会儿」入口（默认关闭）。 */
    val permanentBlockMode: Boolean
        get() = !timerEnabled

    fun sanitized(): ModuleConfig {
        val safeMax = maxSessionMinutes.coerceIn(5, 180)
        val safeDefault = defaultSessionMinutes.coerceIn(1, safeMax)
        return copy(
            customQuote = customQuote.trim().ifEmpty { DEFAULT_QUOTE }.take(60),
            defaultSessionMinutes = safeDefault,
            maxSessionMinutes = safeMax,
            cooldownMinutes = cooldownMinutes.coerceIn(0, 24 * 60),
            dailyMaxMinutes = dailyMaxMinutes.coerceIn(5, 12 * 60),
            dailyMaxSessions = dailyMaxSessions.coerceIn(1, 30),
            dayResetHour = dayResetHour.coerceIn(0, 23),
            curfewStartMinute = curfewStartMinute.coerceIn(0, 24 * 60 - 1),
            curfewEndMinute = curfewEndMinute.coerceIn(0, 24 * 60 - 1)
        )
    }

    companion object {
        const val TARGET_PACKAGE = "com.xingin.xhs"
        const val PROVIDER_AUTHORITY = "io.github.xhshomehider.config"
        const val PREFS_NAME = "xhs_home_hider_prefs"
        const val LOG_TAG = "XHSHomeHider"

        const val DEFAULT_MASTER_ENABLED = true
        const val DEFAULT_MUTE_PLAYER = true
        const val DEFAULT_ALLOW_FOLLOW_TAB = false // 默认连同关注页一并屏蔽，可在规则页放行
        const val DEFAULT_ADAPTIVE_OVERLAY_THEME = true // 默认跟随小红书浅色/深色主题
        const val DEFAULT_HIDE_MARKET_TAB = false // 可选隐藏底部「市集」Tab（默认关闭）
        const val DEFAULT_HIDE_POST_BUTTON = false // 可选隐藏底部「+」发布按钮（默认关闭）
        const val DEFAULT_HIDE_MESSAGES_TAB = false // 可选隐藏底部「消息」Tab（默认关闭）
        const val DEFAULT_SHOW_HINT = false // 默认关闭提示语，极简留白
        const val DEFAULT_QUOTE = "打开小红书，本来想搜什么？"
        const val DEFAULT_SHOW_QUOTA_ON_OVERLAY = true

        const val DEFAULT_TIMER_ENABLED = true
        const val DEFAULT_SESSION_MIN = 15
        const val DEFAULT_MAX_SESSION_MIN = 30
        const val DEFAULT_COOLDOWN_MIN = 120 // 默认每次放风后强制锁定 2 小时
        const val DEFAULT_REMIND_ENABLED = true

        const val DEFAULT_DAILY_LIMIT_ENABLED = false
        const val DEFAULT_DAILY_MAX_MIN = 45
        const val DEFAULT_DAILY_MAX_SESSIONS = 3
        const val DEFAULT_DAY_RESET_HOUR = 4

        const val DEFAULT_CURFEW_ENABLED = false
        const val DEFAULT_CURFEW_START_MIN = 23 * 60
        const val DEFAULT_CURFEW_END_MIN = 7 * 60

        const val DEFAULT_DIAGNOSTIC = false

        val QUICK_DURATIONS_MIN = listOf(5, 10, 15)
        val REMINDER_MINUTES = listOf(10, 5, 2)
        const val LAST_MINUTE_PILL_SECONDS = 60
        const val FINAL_WARNING_SECONDS = 30
    }
}
