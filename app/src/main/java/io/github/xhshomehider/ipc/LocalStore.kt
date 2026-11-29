package io.github.xhshomehider.ipc

import android.content.Context
import android.content.SharedPreferences
import io.github.xhshomehider.core.logic.DisciplineEngine
import io.github.xhshomehider.core.model.AppLanguage
import io.github.xhshomehider.core.model.DailyUsageRecord
import io.github.xhshomehider.core.model.FloatingPillMode
import io.github.xhshomehider.core.model.HeartbeatInfo
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.SessionLogEntry
import io.github.xhshomehider.core.model.TimerSnapshot
import io.github.xhshomehider.core.model.UsageSummary
import org.json.JSONArray
import org.json.JSONObject

class LocalStore(context: Context) {

    private val appContext = context.applicationContext
    private val configPrefs: SharedPreferences =
        appContext.getSharedPreferences(ModuleConfig.PREFS_NAME, Context.MODE_PRIVATE)
    private val statsPrefs: SharedPreferences =
        appContext.getSharedPreferences(STATS_PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun readConfig(): ModuleConfig = ModuleConfig(
        masterEnabled = configPrefs.getBoolean(BridgeContract.KEY_MASTER_ENABLED, ModuleConfig.DEFAULT_MASTER_ENABLED),
        mutePlayer = configPrefs.getBoolean(BridgeContract.KEY_MUTE_PLAYER, ModuleConfig.DEFAULT_MUTE_PLAYER),
        allowFollowTab = configPrefs.getBoolean(BridgeContract.KEY_ALLOW_FOLLOW_TAB, ModuleConfig.DEFAULT_ALLOW_FOLLOW_TAB),
        adaptiveOverlayTheme = configPrefs.getBoolean(BridgeContract.KEY_ADAPTIVE_OVERLAY_THEME, ModuleConfig.DEFAULT_ADAPTIVE_OVERLAY_THEME),
        hideMarketTab = configPrefs.getBoolean(BridgeContract.KEY_HIDE_MARKET_TAB, ModuleConfig.DEFAULT_HIDE_MARKET_TAB),
        hidePostButton = configPrefs.getBoolean(BridgeContract.KEY_HIDE_POST_BUTTON, ModuleConfig.DEFAULT_HIDE_POST_BUTTON),
        hideMessagesTab = configPrefs.getBoolean(BridgeContract.KEY_HIDE_MESSAGES_TAB, ModuleConfig.DEFAULT_HIDE_MESSAGES_TAB),
        showHint = configPrefs.getBoolean(BridgeContract.KEY_SHOW_HINT, ModuleConfig.DEFAULT_SHOW_HINT),
        customQuote = configPrefs.getString(BridgeContract.KEY_CUSTOM_QUOTE, ModuleConfig.DEFAULT_QUOTE) ?: ModuleConfig.DEFAULT_QUOTE,
        showQuotaOnOverlay = configPrefs.getBoolean(BridgeContract.KEY_SHOW_QUOTA_ON_OVERLAY, ModuleConfig.DEFAULT_SHOW_QUOTA_ON_OVERLAY),

        timerEnabled = configPrefs.getBoolean(BridgeContract.KEY_TIMER_ENABLED, ModuleConfig.DEFAULT_TIMER_ENABLED),
        defaultSessionMinutes = configPrefs.getInt(BridgeContract.KEY_DEFAULT_SESSION_MIN, ModuleConfig.DEFAULT_SESSION_MIN),
        maxSessionMinutes = configPrefs.getInt(BridgeContract.KEY_MAX_SESSION_MIN, ModuleConfig.DEFAULT_MAX_SESSION_MIN),
        cooldownMinutes = configPrefs.getInt(BridgeContract.KEY_COOLDOWN_MIN, ModuleConfig.DEFAULT_COOLDOWN_MIN),
        remindEnabled = configPrefs.getBoolean(BridgeContract.KEY_REMIND_ENABLED, ModuleConfig.DEFAULT_REMIND_ENABLED),
        floatingPillMode = FloatingPillMode.fromId(configPrefs.getString(BridgeContract.KEY_FLOATING_PILL_MODE, null)),

        dailyLimitEnabled = configPrefs.getBoolean(BridgeContract.KEY_DAILY_LIMIT_ENABLED, ModuleConfig.DEFAULT_DAILY_LIMIT_ENABLED),
        dailyMaxMinutes = configPrefs.getInt(BridgeContract.KEY_DAILY_MAX_MIN, ModuleConfig.DEFAULT_DAILY_MAX_MIN),
        dailyMaxSessions = configPrefs.getInt(BridgeContract.KEY_DAILY_MAX_SESSIONS, ModuleConfig.DEFAULT_DAILY_MAX_SESSIONS),
        dayResetHour = configPrefs.getInt(BridgeContract.KEY_DAY_RESET_HOUR, ModuleConfig.DEFAULT_DAY_RESET_HOUR),

        curfewEnabled = configPrefs.getBoolean(BridgeContract.KEY_CURFEW_ENABLED, ModuleConfig.DEFAULT_CURFEW_ENABLED),
        curfewStartMinute = configPrefs.getInt(BridgeContract.KEY_CURFEW_START_MIN, ModuleConfig.DEFAULT_CURFEW_START_MIN),
        curfewEndMinute = configPrefs.getInt(BridgeContract.KEY_CURFEW_END_MIN, ModuleConfig.DEFAULT_CURFEW_END_MIN),

        language = AppLanguage.fromId(configPrefs.getString(BridgeContract.KEY_APP_LANGUAGE, null)),
        diagnosticEnabled = configPrefs.getBoolean(BridgeContract.KEY_DIAGNOSTIC, ModuleConfig.DEFAULT_DIAGNOSTIC),
        forceLockRequestedAtMs = configPrefs.getLong(BridgeContract.KEY_FORCE_LOCK_AT_MS, 0L),
        configVersion = configPrefs.getLong(BridgeContract.KEY_CONFIG_VERSION, 1L)
    ).sanitized()

    @Synchronized
    fun readConfigVersion(): Long = configPrefs.getLong(BridgeContract.KEY_CONFIG_VERSION, 1L)

    @Synchronized
    fun writeConfig(updated: ModuleConfig): ModuleConfig {
        val nextVersion = readConfigVersion() + 1L
        val clean = updated.sanitized().copy(configVersion = nextVersion)
        configPrefs.edit()
            .putBoolean(BridgeContract.KEY_MASTER_ENABLED, clean.masterEnabled)
            .putBoolean(BridgeContract.KEY_MUTE_PLAYER, clean.mutePlayer)
            .putBoolean(BridgeContract.KEY_ALLOW_FOLLOW_TAB, clean.allowFollowTab)
            .putBoolean(BridgeContract.KEY_ADAPTIVE_OVERLAY_THEME, clean.adaptiveOverlayTheme)
            .putBoolean(BridgeContract.KEY_HIDE_MARKET_TAB, clean.hideMarketTab)
            .putBoolean(BridgeContract.KEY_HIDE_POST_BUTTON, clean.hidePostButton)
            .putBoolean(BridgeContract.KEY_HIDE_MESSAGES_TAB, clean.hideMessagesTab)
            .putBoolean(BridgeContract.KEY_SHOW_HINT, clean.showHint)
            .putString(BridgeContract.KEY_CUSTOM_QUOTE, clean.customQuote)
            .putBoolean(BridgeContract.KEY_SHOW_QUOTA_ON_OVERLAY, clean.showQuotaOnOverlay)
            .putBoolean(BridgeContract.KEY_TIMER_ENABLED, clean.timerEnabled)
            .putInt(BridgeContract.KEY_DEFAULT_SESSION_MIN, clean.defaultSessionMinutes)
            .putInt(BridgeContract.KEY_MAX_SESSION_MIN, clean.maxSessionMinutes)
            .putInt(BridgeContract.KEY_COOLDOWN_MIN, clean.cooldownMinutes)
            .putBoolean(BridgeContract.KEY_REMIND_ENABLED, clean.remindEnabled)
            .putString(BridgeContract.KEY_FLOATING_PILL_MODE, clean.floatingPillMode.id)
            .putBoolean(BridgeContract.KEY_DAILY_LIMIT_ENABLED, clean.dailyLimitEnabled)
            .putInt(BridgeContract.KEY_DAILY_MAX_MIN, clean.dailyMaxMinutes)
            .putInt(BridgeContract.KEY_DAILY_MAX_SESSIONS, clean.dailyMaxSessions)
            .putInt(BridgeContract.KEY_DAY_RESET_HOUR, clean.dayResetHour)
            .putBoolean(BridgeContract.KEY_CURFEW_ENABLED, clean.curfewEnabled)
            .putInt(BridgeContract.KEY_CURFEW_START_MIN, clean.curfewStartMinute)
            .putInt(BridgeContract.KEY_CURFEW_END_MIN, clean.curfewEndMinute)
            .putString(BridgeContract.KEY_APP_LANGUAGE, clean.language.id)
            .putBoolean(BridgeContract.KEY_DIAGNOSTIC, clean.diagnosticEnabled)
            .putLong(BridgeContract.KEY_FORCE_LOCK_AT_MS, clean.forceLockRequestedAtMs)
            .putLong(BridgeContract.KEY_CONFIG_VERSION, clean.configVersion)
            .commit()
        return clean
    }

    @Synchronized
    fun requestEarlyEndFromApp(nowWallMs: Long, nowElapsedMs: Long): Pair<ModuleConfig, TimerSnapshot> {
        val cfg = readConfig()
        val snap = readMirroredTimer()
        val updatedCfg = writeConfig(cfg.copy(forceLockRequestedAtMs = nowWallMs))
        val settlement = DisciplineEngine.settleSession(updatedCfg, snap, nowWallMs, nowElapsedMs, endedEarly = true)
        writeMirroredTimer(settlement.updatedSnapshot)
        return updatedCfg to settlement.updatedSnapshot
    }

    @Synchronized
    fun recordHeartbeat(info: HeartbeatInfo) {
        statsPrefs.edit()
            .putString(KEY_HB_VER_NAME, info.hostVersionName)
            .putLong(KEY_HB_VER_CODE, info.hostVersionCode)
            .putLong(KEY_HB_LAST_SEEN, info.lastSeenWallMs)
            .putInt(KEY_HB_PID, info.processPid)
            .apply()
    }

    @Synchronized
    fun readHeartbeat(): HeartbeatInfo = HeartbeatInfo(
        hostVersionName = statsPrefs.getString(KEY_HB_VER_NAME, "") ?: "",
        hostVersionCode = statsPrefs.getLong(KEY_HB_VER_CODE, 0L),
        lastSeenWallMs = statsPrefs.getLong(KEY_HB_LAST_SEEN, 0L),
        processPid = statsPrefs.getInt(KEY_HB_PID, 0)
    )

    @Synchronized
    fun writeMirroredTimer(snapshot: TimerSnapshot) {
        statsPrefs.edit()
            .putLong(KEY_TM_START_WALL, snapshot.sessionStartedWallMs)
            .putLong(KEY_TM_START_MONO, snapshot.sessionStartedElapsedMs)
            .putLong(KEY_TM_BROWSE_WALL, snapshot.browseUntilWallMs)
            .putLong(KEY_TM_BROWSE_MONO, snapshot.browseUntilElapsedMs)
            .putLong(KEY_TM_CD_WALL, snapshot.cooldownUntilWallMs)
            .putLong(KEY_TM_CD_MONO, snapshot.cooldownUntilElapsedMs)
            .putInt(KEY_TM_PLANNED, snapshot.plannedMinutes)
            .putBoolean(KEY_TM_SETTLED, snapshot.settled)
            .apply()
    }

    @Synchronized
    fun readMirroredTimer(): TimerSnapshot = TimerSnapshot(
        sessionStartedWallMs = statsPrefs.getLong(KEY_TM_START_WALL, 0L),
        sessionStartedElapsedMs = statsPrefs.getLong(KEY_TM_START_MONO, 0L),
        browseUntilWallMs = statsPrefs.getLong(KEY_TM_BROWSE_WALL, 0L),
        browseUntilElapsedMs = statsPrefs.getLong(KEY_TM_BROWSE_MONO, 0L),
        cooldownUntilWallMs = statsPrefs.getLong(KEY_TM_CD_WALL, 0L),
        cooldownUntilElapsedMs = statsPrefs.getLong(KEY_TM_CD_MONO, 0L),
        plannedMinutes = statsPrefs.getInt(KEY_TM_PLANNED, 0),
        settled = statsPrefs.getBoolean(KEY_TM_SETTLED, true)
    )

    @Synchronized
    fun recordIntercept(nowWallMs: Long): DailyUsageRecord {
        val cfg = readConfig()
        val dayKey = DisciplineEngine.computeDayKey(nowWallMs, cfg.dayResetHour)
        val map = loadDailyMap()
        val cur = map[dayKey] ?: DailyUsageRecord(dayKey)
        val updated = cur.copy(interceptedCount = cur.interceptedCount + 1)
        map[dayKey] = updated
        saveDailyMap(map)
        return updated
    }

    @Synchronized
    fun recordSessionStart(nowWallMs: Long, snapshot: TimerSnapshot): DailyUsageRecord {
        val cfg = readConfig()
        val dayKey = DisciplineEngine.computeDayKey(nowWallMs, cfg.dayResetHour)
        val map = loadDailyMap()
        val cur = map[dayKey] ?: DailyUsageRecord(dayKey)
        val updated = cur.copy(sessionsCount = cur.sessionsCount + 1)
        map[dayKey] = updated
        saveDailyMap(map)
        writeMirroredTimer(snapshot)
        return updated
    }

    @Synchronized
    fun recordSessionSettle(
        nowWallMs: Long,
        startedAtMs: Long,
        plannedMinutes: Int,
        actualMinutes: Int,
        endedEarly: Boolean,
        snapshot: TimerSnapshot
    ): DailyUsageRecord {
        val cfg = readConfig()
        val dayKey = DisciplineEngine.computeDayKey(nowWallMs, cfg.dayResetHour)
        val map = loadDailyMap()
        val cur = map[dayKey] ?: DailyUsageRecord(dayKey)
        val updated = cur.copy(
            browsedMinutes = cur.browsedMinutes + actualMinutes.coerceAtLeast(0),
            earlyEndedCount = cur.earlyEndedCount + if (endedEarly) 1 else 0
        )
        map[dayKey] = updated
        saveDailyMap(map)
        writeMirroredTimer(snapshot)

        val logs = loadSessionLogs().toMutableList()
        logs.add(
            0,
            SessionLogEntry(
                startedAtMs = if (startedAtMs > 0L) startedAtMs else nowWallMs,
                plannedMinutes = plannedMinutes,
                actualMinutes = actualMinutes,
                endedEarly = endedEarly
            )
        )
        saveSessionLogs(logs.take(MAX_SESSION_LOGS))
        return updated
    }

    @Synchronized
    fun readTodayUsage(nowWallMs: Long = System.currentTimeMillis()): DailyUsageRecord {
        val cfg = readConfig()
        val dayKey = DisciplineEngine.computeDayKey(nowWallMs, cfg.dayResetHour)
        return loadDailyMap()[dayKey] ?: DailyUsageRecord(dayKey)
    }

    @Synchronized
    fun readUsageSummary(nowWallMs: Long = System.currentTimeMillis()): UsageSummary {
        val cfg = readConfig()
        val map = loadDailyMap()
        val dayKeys = (6 downTo 0).map { offset ->
            DisciplineEngine.computeDayKey(nowWallMs - offset * 86_400_000L, cfg.dayResetHour)
        }
        val last7 = dayKeys.map { k -> map[k] ?: DailyUsageRecord(k) }
        val today = last7.last()
        val streak = DisciplineEngine.computeStreakDays(last7.reversed(), cfg)
        return UsageSummary(
            today = today,
            last7Days = last7,
            recentSessions = loadSessionLogs(),
            heartbeat = readHeartbeat(),
            streakDays = streak
        )
    }

    @Synchronized
    fun clearStats() {
        statsPrefs.edit()
            .remove(KEY_DAILY_JSON)
            .remove(KEY_SESSIONS_JSON)
            .apply()
    }

    private fun loadDailyMap(): MutableMap<String, DailyUsageRecord> {
        val out = LinkedHashMap<String, DailyUsageRecord>()
        val raw = statsPrefs.getString(KEY_DAILY_JSON, null) ?: return out
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val key = obj.optString("d", "")
                if (key.isNotEmpty()) {
                    out[key] = DailyUsageRecord(
                        dayKey = key,
                        interceptedCount = obj.optInt("i", 0),
                        sessionsCount = obj.optInt("s", 0),
                        browsedMinutes = obj.optInt("m", 0),
                        earlyEndedCount = obj.optInt("e", 0)
                    )
                }
            }
        } catch (_: Throwable) {}
        return out
    }

    private fun saveDailyMap(map: Map<String, DailyUsageRecord>) {
        val sorted = map.values.sortedByDescending { it.dayKey }.take(MAX_DAYS_KEPT)
        val arr = JSONArray()
        for (rec in sorted) {
            arr.put(
                JSONObject()
                    .put("d", rec.dayKey)
                    .put("i", rec.interceptedCount)
                    .put("s", rec.sessionsCount)
                    .put("m", rec.browsedMinutes)
                    .put("e", rec.earlyEndedCount)
            )
        }
        statsPrefs.edit().putString(KEY_DAILY_JSON, arr.toString()).apply()
    }

    private fun loadSessionLogs(): List<SessionLogEntry> {
        val raw = statsPrefs.getString(KEY_SESSIONS_JSON, null) ?: return emptyList()
        val out = ArrayList<SessionLogEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(
                    SessionLogEntry(
                        startedAtMs = obj.optLong("t", 0L),
                        plannedMinutes = obj.optInt("p", 0),
                        actualMinutes = obj.optInt("a", 0),
                        endedEarly = obj.optBoolean("e", false)
                    )
                )
            }
        } catch (_: Throwable) {}
        return out
    }

    private fun saveSessionLogs(logs: List<SessionLogEntry>) {
        val arr = JSONArray()
        for (item in logs) {
            arr.put(
                JSONObject()
                    .put("t", item.startedAtMs)
                    .put("p", item.plannedMinutes)
                    .put("a", item.actualMinutes)
                    .put("e", item.endedEarly)
            )
        }
        statsPrefs.edit().putString(KEY_SESSIONS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val STATS_PREFS_NAME = "xhs_home_hider_stats"
        private const val MAX_DAYS_KEPT = 30
        private const val MAX_SESSION_LOGS = 20

        private const val KEY_DAILY_JSON = "daily_json"
        private const val KEY_SESSIONS_JSON = "sessions_json"

        private const val KEY_HB_VER_NAME = "hb_ver_name"
        private const val KEY_HB_VER_CODE = "hb_ver_code"
        private const val KEY_HB_LAST_SEEN = "hb_last_seen"
        private const val KEY_HB_PID = "hb_pid"

        private const val KEY_TM_START_WALL = "tm_start_wall"
        private const val KEY_TM_START_MONO = "tm_start_mono"
        private const val KEY_TM_BROWSE_WALL = "tm_browse_wall"
        private const val KEY_TM_BROWSE_MONO = "tm_browse_mono"
        private const val KEY_TM_CD_WALL = "tm_cd_wall"
        private const val KEY_TM_CD_MONO = "tm_cd_mono"
        private const val KEY_TM_PLANNED = "tm_planned"
        private const val KEY_TM_SETTLED = "tm_settled"
    }
}
