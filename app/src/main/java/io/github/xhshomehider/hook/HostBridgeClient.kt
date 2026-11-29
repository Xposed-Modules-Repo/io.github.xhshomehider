package io.github.xhshomehider.hook

import android.content.Context
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import io.github.xhshomehider.XLog
import io.github.xhshomehider.core.logic.DisciplineEngine
import io.github.xhshomehider.core.model.DailyUsageRecord
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.TimerSnapshot
import io.github.xhshomehider.ipc.BridgeContract

object HostBridgeClient {

    private const val HOST_TIMER_PREFS = "xhs_focus_timer_v2"
    private const val K_STARTED_WALL = "sw"
    private const val K_STARTED_MONO = "sm"
    private const val K_BROWSE_WALL = "bw"
    private const val K_BROWSE_MONO = "bm"
    private const val K_CD_WALL = "cw"
    private const val K_CD_MONO = "cm"
    private const val K_PLANNED = "pm"
    private const val K_SETTLED = "st"

    private const val VERSION_POLL_INTERVAL_MS = 1_500L
    private const val HEARTBEAT_INTERVAL_MS = 15_000L
    private const val INTERCEPT_THROTTLE_MS = 3_000L

    @Volatile var appContext: Context? = null
        private set
    @Volatile var config: ModuleConfig = ModuleConfig()
        private set
    @Volatile var timerSnapshot: TimerSnapshot = TimerSnapshot()
        private set
    @Volatile var todayUsage: DailyUsageRecord = DailyUsageRecord("")
        private set

    @Volatile private var lastLoadedVersion: Long = -1L
    @Volatile private var lastVersionPollMono: Long = 0L
    @Volatile private var lastHeartbeatMono: Long = 0L
    @Volatile private var lastInterceptReportMono: Long = 0L
    @Volatile private var timerLoadedFromDisk: Boolean = false

    fun attachContext(ctx: Context?) {
        if (ctx == null) return
        val app = ctx.applicationContext ?: ctx
        if (appContext == null) {
            appContext = app
            loadTimerFromHostPrefs(app)
            refreshConfigIfNeeded(force = true)
            reportHeartbeatIfDue(force = true)
        }
    }

    fun refreshConfigIfNeeded(force: Boolean = false): Boolean {
        val ctx = appContext ?: return false
        val nowMono = SystemClock.elapsedRealtime()
        if (!force && lastLoadedVersion >= 0L && nowMono - lastVersionPollMono < VERSION_POLL_INTERVAL_MS) {
            return false
        }
        lastVersionPollMono = nowMono
        reportHeartbeatIfDue(force = false)

        return try {
            val cr = ctx.contentResolver
            if (!force && lastLoadedVersion >= 0L) {
                val verRes = cr.call(BridgeContract.AUTHORITY_URI, BridgeContract.METHOD_GET_VERSION, null, null)
                val remoteVer = verRes?.getLong(BridgeContract.KEY_CONFIG_VERSION, -1L) ?: -1L
                if (remoteVer == lastLoadedVersion) {
                    return false
                }
            }

            val cfgBundle = cr.call(BridgeContract.AUTHORITY_URI, BridgeContract.METHOD_GET_CONFIG, null, null)
            if (cfgBundle != null) {
                val parsed = BridgeContract.bundleToConfig(cfgBundle)
                val changed = parsed != config || parsed.configVersion != lastLoadedVersion
                config = parsed
                lastLoadedVersion = parsed.configVersion
                refreshTodayUsageLocked(ctx)
                if (changed) {
                    XLog.i("配置同步完成 ver=${parsed.configVersion} master=${parsed.masterEnabled} allowFollow=${parsed.allowFollowTab} adaptive=${parsed.adaptiveOverlayTheme} hideBottom=${parsed.hideMarketTab}/${parsed.hidePostButton}/${parsed.hideMessagesTab}")
                }
                changed
            } else {
                false
            }
        } catch (t: Throwable) {
            if (force) XLog.d("拉取配置失败（将使用默认配置）: ${t.message}")
            false
        }
    }

    fun saveTimerOnSessionStart(snapshot: TimerSnapshot) {
        timerSnapshot = snapshot
        val ctx = appContext ?: return
        persistTimerToHostPrefs(ctx, snapshot)
        try {
            val res = ctx.contentResolver.call(
                BridgeContract.AUTHORITY_URI,
                BridgeContract.METHOD_REPORT_SESSION_START,
                null,
                BridgeContract.timerToBundle(snapshot)
            )
            if (res != null) {
                val dayKey = DisciplineEngine.computeDayKey(System.currentTimeMillis(), config.dayResetHour)
                todayUsage = BridgeContract.bundleToUsage(res, dayKey)
            }
        } catch (_: Throwable) {}
    }

    fun saveTimerOnSessionSettle(
        snapshot: TimerSnapshot,
        startedAtMs: Long,
        plannedMinutes: Int,
        actualMinutes: Int,
        endedEarly: Boolean
    ) {
        timerSnapshot = snapshot
        val ctx = appContext ?: return
        persistTimerToHostPrefs(ctx, snapshot)
        try {
            val extras = BridgeContract.timerToBundle(snapshot).apply {
                putLong(BridgeContract.KEY_STARTED_WALL_MS, startedAtMs)
                putInt(BridgeContract.KEY_PLANNED_MIN, plannedMinutes)
                putInt(BridgeContract.KEY_ACTUAL_MIN, actualMinutes)
                putBoolean(BridgeContract.KEY_ENDED_EARLY, endedEarly)
            }
            val res = ctx.contentResolver.call(
                BridgeContract.AUTHORITY_URI,
                BridgeContract.METHOD_REPORT_SESSION_SETTLE,
                null,
                extras
            )
            if (res != null) {
                val dayKey = DisciplineEngine.computeDayKey(System.currentTimeMillis(), config.dayResetHour)
                todayUsage = BridgeContract.bundleToUsage(res, dayKey)
            }
        } catch (_: Throwable) {}
    }

    fun reportInterceptIfDue() {
        val ctx = appContext ?: return
        val nowMono = SystemClock.elapsedRealtime()
        if (nowMono - lastInterceptReportMono < INTERCEPT_THROTTLE_MS) return
        lastInterceptReportMono = nowMono
        try {
            val res = ctx.contentResolver.call(
                BridgeContract.AUTHORITY_URI,
                BridgeContract.METHOD_REPORT_INTERCEPT,
                null,
                null
            )
            if (res != null) {
                val dayKey = DisciplineEngine.computeDayKey(System.currentTimeMillis(), config.dayResetHour)
                todayUsage = BridgeContract.bundleToUsage(res, dayKey)
            }
        } catch (_: Throwable) {}
    }

    private fun refreshTodayUsageLocked(ctx: Context) {
        try {
            val res = ctx.contentResolver.call(
                BridgeContract.AUTHORITY_URI,
                BridgeContract.METHOD_GET_TODAY_USAGE,
                null,
                null
            )
            if (res != null) {
                val dayKey = DisciplineEngine.computeDayKey(System.currentTimeMillis(), config.dayResetHour)
                todayUsage = BridgeContract.bundleToUsage(res, dayKey)
            }
        } catch (_: Throwable) {}
    }

    private fun reportHeartbeatIfDue(force: Boolean) {
        val ctx = appContext ?: return
        val nowMono = SystemClock.elapsedRealtime()
        if (!force && nowMono - lastHeartbeatMono < HEARTBEAT_INTERVAL_MS) return
        lastHeartbeatMono = nowMono
        try {
            val pm = ctx.packageManager
            val pInfo = pm.getPackageInfo(ctx.packageName, 0)
            val verName = pInfo.versionName ?: ""
            val verCode = pInfo.longVersionCode
            val extras = Bundle().apply {
                putString(BridgeContract.KEY_HOST_VERSION_NAME, verName)
                putLong(BridgeContract.KEY_HOST_VERSION_CODE, verCode)
                putInt(BridgeContract.KEY_HOST_PID, Process.myPid())
                putLong(BridgeContract.KEY_TIMESTAMP_MS, System.currentTimeMillis())
            }
            ctx.contentResolver.call(
                BridgeContract.AUTHORITY_URI,
                BridgeContract.METHOD_REPORT_HEARTBEAT,
                null,
                extras
            )
        } catch (_: Throwable) {}
    }

    private fun loadTimerFromHostPrefs(ctx: Context) {
        if (timerLoadedFromDisk) return
        timerLoadedFromDisk = true
        try {
            val sp = ctx.getSharedPreferences(HOST_TIMER_PREFS, Context.MODE_PRIVATE)
            timerSnapshot = TimerSnapshot(
                sessionStartedWallMs = sp.getLong(K_STARTED_WALL, 0L),
                sessionStartedElapsedMs = sp.getLong(K_STARTED_MONO, 0L),
                browseUntilWallMs = sp.getLong(K_BROWSE_WALL, 0L),
                browseUntilElapsedMs = sp.getLong(K_BROWSE_MONO, 0L),
                cooldownUntilWallMs = sp.getLong(K_CD_WALL, 0L),
                cooldownUntilElapsedMs = sp.getLong(K_CD_MONO, 0L),
                plannedMinutes = sp.getInt(K_PLANNED, 0),
                settled = sp.getBoolean(K_SETTLED, true)
            )
        } catch (_: Throwable) {}
    }

    private fun persistTimerToHostPrefs(ctx: Context, s: TimerSnapshot) {
        try {
            ctx.getSharedPreferences(HOST_TIMER_PREFS, Context.MODE_PRIVATE).edit()
                .putLong(K_STARTED_WALL, s.sessionStartedWallMs)
                .putLong(K_STARTED_MONO, s.sessionStartedElapsedMs)
                .putLong(K_BROWSE_WALL, s.browseUntilWallMs)
                .putLong(K_BROWSE_MONO, s.browseUntilElapsedMs)
                .putLong(K_CD_WALL, s.cooldownUntilWallMs)
                .putLong(K_CD_MONO, s.cooldownUntilElapsedMs)
                .putInt(K_PLANNED, s.plannedMinutes)
                .putBoolean(K_SETTLED, s.settled)
                .apply()
        } catch (_: Throwable) {}
    }
}
