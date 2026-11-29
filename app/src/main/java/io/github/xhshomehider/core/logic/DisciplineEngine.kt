package io.github.xhshomehider.core.logic

import io.github.xhshomehider.core.model.BlockReason
import io.github.xhshomehider.core.model.DailyUsageRecord
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.TimerSnapshot
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * 纯 Kotlin 自律决策与时间引擎（无 Android 依赖，可完整覆盖 JVM 单元测试）。
 *
 * 抗绕过双时钟策略：
 * - 同一次开机内同时核对墙钟与系统单调时钟：
 *   - 放风剩余时间取 min(墙钟剩余, 单调时钟剩余) —— 往回调系统时间无法延长放风；
 *   - 冷静期剩余时间取 max(墙钟剩余, 单调时钟剩余) —— 往前调系统时间无法跳过冷静期。
 * - 重启后自动回退墙钟，保证重开设备也不丢失冷静期。
 */
object DisciplineEngine {

    data class SessionSettlement(
        val updatedSnapshot: TimerSnapshot,
        val actualMinutes: Int,
        val endedEarly: Boolean
    )

    fun computeDayKey(
        wallMs: Long,
        dayResetHour: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val safeHour = dayResetHour.coerceIn(0, 23)
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = wallMs - safeHour * 3_600_000L
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun currentMinuteOfDay(
        wallMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = wallMs }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun isInCurfew(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean {
        val cur = ((minuteOfDay % 1440) + 1440) % 1440
        val start = startMinute.coerceIn(0, 1439)
        val end = endMinute.coerceIn(0, 1439)
        if (start == end) return false
        return if (start < end) {
            cur in start until end
        } else {
            cur >= start || cur < end
        }
    }

    fun browseRemainingMs(snapshot: TimerSnapshot, nowWallMs: Long, nowElapsedMs: Long): Long {
        if (snapshot.browseUntilWallMs <= 0L) return 0L
        val wallLeft = (snapshot.browseUntilWallMs - nowWallMs).coerceAtLeast(0L)
        val sameBoot = snapshot.sessionStartedElapsedMs > 0L &&
            nowElapsedMs >= snapshot.sessionStartedElapsedMs &&
            snapshot.browseUntilElapsedMs > 0L
        return if (sameBoot) {
            val monoLeft = (snapshot.browseUntilElapsedMs - nowElapsedMs).coerceAtLeast(0L)
            minOf(wallLeft, monoLeft)
        } else {
            wallLeft
        }
    }

    fun cooldownRemainingMs(snapshot: TimerSnapshot, nowWallMs: Long, nowElapsedMs: Long): Long {
        if (snapshot.cooldownUntilWallMs <= 0L) return 0L
        val wallLeft = (snapshot.cooldownUntilWallMs - nowWallMs).coerceAtLeast(0L)
        val sameBoot = snapshot.sessionStartedElapsedMs > 0L &&
            nowElapsedMs >= snapshot.sessionStartedElapsedMs &&
            snapshot.cooldownUntilElapsedMs > 0L
        return if (sameBoot) {
            val monoLeft = (snapshot.cooldownUntilElapsedMs - nowElapsedMs).coerceAtLeast(0L)
            maxOf(wallLeft, monoLeft)
        } else {
            wallLeft
        }
    }

    fun evaluateGate(
        rawConfig: ModuleConfig,
        snapshot: TimerSnapshot,
        todayUsage: DailyUsageRecord,
        nowWallMs: Long,
        nowElapsedMs: Long,
        minuteOfDay: Int
    ): GateDecision {
        val config = rawConfig.sanitized()
        if (!config.masterEnabled) {
            return GateDecision.Allow(browseRemainingMs = 0L, isFromTimer = false)
        }

        val dailyMaxMin = if (config.dailyLimitEnabled) config.dailyMaxMinutes else 0
        val dailyMaxSessions = if (config.dailyLimitEnabled) config.dailyMaxSessions else 0

        // 永久屏蔽模式拥有最高优先级：即使之前正在放风，开启后也立刻锁定且不提供放风入口
        if (config.permanentBlockMode) {
            return GateDecision.Block(
                reason = BlockReason.TIMER_DISABLED,
                dailyUsedMinutes = todayUsage.browsedMinutes,
                dailyMaxMinutes = dailyMaxMin,
                dailySessionsUsed = todayUsage.sessionsCount,
                dailyMaxSessions = dailyMaxSessions,
                interceptedToday = todayUsage.interceptedCount
            )
        }

        val browseLeft = browseRemainingMs(snapshot, nowWallMs, nowElapsedMs)
        if (browseLeft > 0L) {
            return GateDecision.Allow(browseRemainingMs = browseLeft, isFromTimer = true)
        }

        val cdLeft = cooldownRemainingMs(snapshot, nowWallMs, nowElapsedMs)
        val curfewWindow = "${TimeFormatter.formatClockMinute(config.curfewStartMinute)} - ${TimeFormatter.formatClockMinute(config.curfewEndMinute)}"

        if (config.curfewEnabled && isInCurfew(minuteOfDay, config.curfewStartMinute, config.curfewEndMinute)) {
            return GateDecision.Block(
                reason = BlockReason.CURFEW,
                curfewWindowText = curfewWindow,
                dailyUsedMinutes = todayUsage.browsedMinutes,
                dailyMaxMinutes = dailyMaxMin,
                dailySessionsUsed = todayUsage.sessionsCount,
                dailyMaxSessions = dailyMaxSessions,
                interceptedToday = todayUsage.interceptedCount
            )
        }

        if (config.dailyLimitEnabled) {
            if (todayUsage.sessionsCount >= config.dailyMaxSessions) {
                return GateDecision.Block(
                    reason = BlockReason.DAILY_SESSIONS_EXCEEDED,
                    dailyUsedMinutes = todayUsage.browsedMinutes,
                    dailyMaxMinutes = dailyMaxMin,
                    dailySessionsUsed = todayUsage.sessionsCount,
                    dailyMaxSessions = dailyMaxSessions,
                    interceptedToday = todayUsage.interceptedCount
                )
            }
            if (todayUsage.browsedMinutes >= config.dailyMaxMinutes) {
                return GateDecision.Block(
                    reason = BlockReason.DAILY_MINUTES_EXCEEDED,
                    dailyUsedMinutes = todayUsage.browsedMinutes,
                    dailyMaxMinutes = dailyMaxMin,
                    dailySessionsUsed = todayUsage.sessionsCount,
                    dailyMaxSessions = dailyMaxSessions,
                    interceptedToday = todayUsage.interceptedCount
                )
            }
        }

        if (cdLeft > 0L) {
            return GateDecision.Block(
                reason = BlockReason.COOLDOWN,
                cooldownRemainingMs = cdLeft,
                dailyUsedMinutes = todayUsage.browsedMinutes,
                dailyMaxMinutes = dailyMaxMin,
                dailySessionsUsed = todayUsage.sessionsCount,
                dailyMaxSessions = dailyMaxSessions,
                interceptedToday = todayUsage.interceptedCount
            )
        }

        val allowedMax = if (config.dailyLimitEnabled) {
            minOf(config.maxSessionMinutes, (config.dailyMaxMinutes - todayUsage.browsedMinutes).coerceAtLeast(1))
        } else {
            config.maxSessionMinutes
        }

        return GateDecision.Block(
            reason = BlockReason.READY_TO_BROWSE,
            allowedMaxMinutes = allowedMax,
            dailyUsedMinutes = todayUsage.browsedMinutes,
            dailyMaxMinutes = dailyMaxMin,
            dailySessionsUsed = todayUsage.sessionsCount,
            dailyMaxSessions = dailyMaxSessions,
            interceptedToday = todayUsage.interceptedCount
        )
    }

    fun startSession(
        rawConfig: ModuleConfig,
        requestedMinutes: Int,
        todayUsage: DailyUsageRecord,
        nowWallMs: Long,
        nowElapsedMs: Long
    ): Pair<TimerSnapshot, Int> {
        val config = rawConfig.sanitized()
        val allowedMax = if (config.dailyLimitEnabled) {
            minOf(config.maxSessionMinutes, (config.dailyMaxMinutes - todayUsage.browsedMinutes).coerceAtLeast(1))
        } else {
            config.maxSessionMinutes
        }
        val granted = requestedMinutes.coerceIn(1, allowedMax)
        val browseDurMs = granted * 60_000L
        val cooldownDurMs = config.cooldownMinutes * 60_000L

        val snapshot = TimerSnapshot(
            sessionStartedWallMs = nowWallMs,
            sessionStartedElapsedMs = nowElapsedMs,
            browseUntilWallMs = nowWallMs + browseDurMs,
            browseUntilElapsedMs = nowElapsedMs + browseDurMs,
            cooldownUntilWallMs = nowWallMs + browseDurMs + cooldownDurMs,
            cooldownUntilElapsedMs = nowElapsedMs + browseDurMs + cooldownDurMs,
            plannedMinutes = granted,
            settled = false
        )
        return snapshot to granted
    }

    fun settleSession(
        rawConfig: ModuleConfig,
        snapshot: TimerSnapshot,
        nowWallMs: Long,
        nowElapsedMs: Long,
        endedEarly: Boolean
    ): SessionSettlement {
        val config = rawConfig.sanitized()
        val sameBoot = snapshot.sessionStartedElapsedMs > 0L && nowElapsedMs >= snapshot.sessionStartedElapsedMs
        val actualElapsedMs = when {
            sameBoot -> (nowElapsedMs - snapshot.sessionStartedElapsedMs).coerceAtLeast(0L)
            snapshot.sessionStartedWallMs > 0L -> (nowWallMs - snapshot.sessionStartedWallMs).coerceAtLeast(0L)
            else -> snapshot.plannedMinutes * 60_000L
        }

        val actualMinutes = if (endedEarly) {
            if (actualElapsedMs < 15_000L) 0
            else ((actualElapsedMs + 30_000L) / 60_000L).toInt().coerceIn(1, snapshot.plannedMinutes.coerceAtLeast(1))
        } else {
            snapshot.plannedMinutes.coerceAtLeast(1)
        }

        val cooldownDurMs = config.cooldownMinutes * 60_000L
        val updated = if (endedEarly) {
            snapshot.copy(
                browseUntilWallMs = nowWallMs,
                browseUntilElapsedMs = nowElapsedMs,
                cooldownUntilWallMs = nowWallMs + cooldownDurMs,
                cooldownUntilElapsedMs = nowElapsedMs + cooldownDurMs,
                settled = true
            )
        } else {
            snapshot.copy(settled = true)
        }

        return SessionSettlement(
            updatedSnapshot = updated,
            actualMinutes = actualMinutes,
            endedEarly = endedEarly
        )
    }

    fun computeStreakDays(recordsNewestFirst: List<DailyUsageRecord>, config: ModuleConfig): Int {
        val threshold = if (config.dailyLimitEnabled) config.dailyMaxMinutes else 30
        var streak = 0
        for (rec in recordsNewestFirst) {
            val hasActivity = rec.interceptedCount > 0 || rec.sessionsCount > 0
            if (!hasActivity) {
                if (streak == 0) continue else break
            }
            if (rec.browsedMinutes <= threshold) {
                streak++
            } else {
                break
            }
        }
        return streak
    }
}

object TimeFormatter {

    fun formatCountdown(remainingMs: Long): String {
        val totalSec = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        val seconds = totalSec % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationZh(minutes: Int): String = when {
        minutes <= 0 -> "无冷静期"
        minutes % 60 == 0 -> "${minutes / 60} 小时"
        minutes > 60 -> "${minutes / 60} 小时 ${minutes % 60} 分钟"
        else -> "$minutes 分钟"
    }

    fun formatClockMinute(minuteOfDay: Int): String {
        val safe = ((minuteOfDay % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
    }
}
