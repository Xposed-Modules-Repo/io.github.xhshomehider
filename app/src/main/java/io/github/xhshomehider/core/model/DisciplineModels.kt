package io.github.xhshomehider.core.model

data class TimerSnapshot(
    val sessionStartedWallMs: Long = 0L,
    val sessionStartedElapsedMs: Long = 0L,
    val browseUntilWallMs: Long = 0L,
    val browseUntilElapsedMs: Long = 0L,
    val cooldownUntilWallMs: Long = 0L,
    val cooldownUntilElapsedMs: Long = 0L,
    val plannedMinutes: Int = 0,
    val settled: Boolean = true
)

enum class BlockReason {
    READY_TO_BROWSE,
    TIMER_DISABLED,
    COOLDOWN,
    CURFEW,
    DAILY_MINUTES_EXCEEDED,
    DAILY_SESSIONS_EXCEEDED
}

sealed interface GateDecision {
    data class Allow(
        val browseRemainingMs: Long,
        val isFromTimer: Boolean
    ) : GateDecision

    data class Block(
        val reason: BlockReason,
        val cooldownRemainingMs: Long = 0L,
        val allowedMaxMinutes: Int = 0,
        val curfewWindowText: String? = null,
        val dailyUsedMinutes: Int = 0,
        val dailyMaxMinutes: Int = 0,
        val dailySessionsUsed: Int = 0,
        val dailyMaxSessions: Int = 0,
        val interceptedToday: Int = 0
    ) : GateDecision {
        val canStartBrowse: Boolean
            get() = reason == BlockReason.READY_TO_BROWSE && allowedMaxMinutes > 0
    }
}

data class DailyUsageRecord(
    val dayKey: String,
    val interceptedCount: Int = 0,
    val sessionsCount: Int = 0,
    val browsedMinutes: Int = 0,
    val earlyEndedCount: Int = 0
)

data class SessionLogEntry(
    val startedAtMs: Long,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val endedEarly: Boolean
)

data class HeartbeatInfo(
    val hostVersionName: String = "",
    val hostVersionCode: Long = 0L,
    val lastSeenWallMs: Long = 0L,
    val processPid: Int = 0
) {
    fun isActiveRecently(nowWallMs: Long, windowMs: Long = 24L * 3600_000L): Boolean =
        lastSeenWallMs > 0L && (nowWallMs - lastSeenWallMs) in -60_000L..windowMs
}

data class UsageSummary(
    val today: DailyUsageRecord,
    val last7Days: List<DailyUsageRecord>,
    val recentSessions: List<SessionLogEntry>,
    val heartbeat: HeartbeatInfo,
    val streakDays: Int
)
