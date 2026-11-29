package io.github.xhshomehider.ui.previews

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.xhshomehider.core.model.AppLanguage
import io.github.xhshomehider.core.model.BlockReason
import io.github.xhshomehider.core.model.DailyUsageRecord
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.HeartbeatInfo
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.SessionLogEntry
import io.github.xhshomehider.core.model.UsageSummary
import io.github.xhshomehider.ui.MainScreen
import io.github.xhshomehider.ui.components.OverlayMockCard
import io.github.xhshomehider.ui.theme.XhsHiderTheme

private const val SAMPLE_NOW = 1_795_970_000_000L

private fun sampleSummary(): UsageSummary {
    val days = listOf(
        DailyUsageRecord("2026-11-23", interceptedCount = 8, sessionsCount = 1, browsedMinutes = 15),
        DailyUsageRecord("2026-11-24", interceptedCount = 12, sessionsCount = 0, browsedMinutes = 0),
        DailyUsageRecord("2026-11-25", interceptedCount = 6, sessionsCount = 2, browsedMinutes = 25),
        DailyUsageRecord("2026-11-26", interceptedCount = 9, sessionsCount = 1, browsedMinutes = 10, earlyEndedCount = 1),
        DailyUsageRecord("2026-11-27", interceptedCount = 5, sessionsCount = 0, browsedMinutes = 0),
        DailyUsageRecord("2026-11-28", interceptedCount = 11, sessionsCount = 1, browsedMinutes = 15),
        DailyUsageRecord("2026-11-29", interceptedCount = 7, sessionsCount = 1, browsedMinutes = 12, earlyEndedCount = 1)
    )
    return UsageSummary(
        today = days.last(),
        last7Days = days,
        recentSessions = listOf(
            SessionLogEntry(SAMPLE_NOW - 3_600_000L, plannedMinutes = 15, actualMinutes = 12, endedEarly = true),
            SessionLogEntry(SAMPLE_NOW - 86_400_000L, plannedMinutes = 15, actualMinutes = 15, endedEarly = false),
            SessionLogEntry(SAMPLE_NOW - 2 * 86_400_000L, plannedMinutes = 10, actualMinutes = 6, endedEarly = true)
        ),
        heartbeat = HeartbeatInfo("9.56.0", 9560805L, SAMPLE_NOW - 60_000L, 23456),
        streakDays = 7
    )
}

@Preview(name = "Home Dark (ZH Browsing)", widthDp = 390, heightDp = 820, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun HomeDarkPreview() {
    XhsHiderTheme(darkTheme = true, dynamicColor = false) {
        MainScreen(
            config = ModuleConfig(language = AppLanguage.ZH),
            summary = sampleSummary(),
            gateDecision = GateDecision.Allow(
                browseRemainingMs = (12 * 60 + 34) * 1000L,
                isFromTimer = true
            ),
            installedHostVersion = "9.56.0",
            launcherIconHidden = false,
            nowWallMs = SAMPLE_NOW,
            onUpdateConfig = {},
            onEndBrowseEarly = {},
            onToggleLauncherIconHidden = {},
            onClearStats = {},
            onOpenHost = {},
            initialTab = 0
        )
    }
}

@Preview(name = "Home Light (English)", widthDp = 390, heightDp = 820, uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Composable
fun HomeLightPreview() {
    XhsHiderTheme(darkTheme = false, dynamicColor = false) {
        MainScreen(
            config = ModuleConfig(language = AppLanguage.EN),
            summary = sampleSummary(),
            gateDecision = GateDecision.Allow(
                browseRemainingMs = (12 * 60 + 34) * 1000L,
                isFromTimer = true
            ),
            installedHostVersion = "9.56.0",
            launcherIconHidden = false,
            nowWallMs = SAMPLE_NOW,
            onUpdateConfig = {},
            onEndBrowseEarly = {},
            onToggleLauncherIconHidden = {},
            onClearStats = {},
            onOpenHost = {},
            initialTab = 0
        )
    }
}

@Preview(name = "Rules Dark (ZH)", widthDp = 390, heightDp = 980, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun RulesDarkPreview() {
    XhsHiderTheme(darkTheme = true, dynamicColor = false) {
        MainScreen(
            config = ModuleConfig(language = AppLanguage.ZH),
            summary = sampleSummary(),
            gateDecision = GateDecision.Block(reason = BlockReason.READY_TO_BROWSE, allowedMaxMinutes = 30),
            installedHostVersion = "9.56.0",
            launcherIconHidden = false,
            nowWallMs = SAMPLE_NOW,
            onUpdateConfig = {},
            onEndBrowseEarly = {},
            onToggleLauncherIconHidden = {},
            onClearStats = {},
            onOpenHost = {},
            initialTab = 1
        )
    }
}

@Preview(name = "Insights Dark (ZH + Language)", widthDp = 390, heightDp = 1120, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun InsightsDarkPreview() {
    XhsHiderTheme(darkTheme = true, dynamicColor = false) {
        MainScreen(
            config = ModuleConfig(language = AppLanguage.ZH),
            summary = sampleSummary(),
            gateDecision = GateDecision.Block(reason = BlockReason.READY_TO_BROWSE, allowedMaxMinutes = 30),
            installedHostVersion = "9.56.0",
            launcherIconHidden = false,
            nowWallMs = SAMPLE_NOW,
            onUpdateConfig = {},
            onEndBrowseEarly = {},
            onToggleLauncherIconHidden = {},
            onClearStats = {},
            onOpenHost = {},
            initialTab = 2
        )
    }
}

@Preview(name = "Overlay States (Light & Dark)", widthDp = 390, heightDp = 980, uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun OverlayStatesPreview() {
    XhsHiderTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = Color(0xFF14171D)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF14171D))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("日间自适应纸白遮罩（默认状态，无提示语）", color = Color(0xFFB4BDC9), style = MaterialTheme.typography.labelMedium)
                OverlayMockCard(
                    config = ModuleConfig(showHint = false, adaptiveOverlayTheme = true, language = AppLanguage.ZH),
                    decision = GateDecision.Block(
                        reason = BlockReason.READY_TO_BROWSE,
                        allowedMaxMinutes = 30,
                        interceptedToday = 5,
                        dailyUsedMinutes = 15
                    ),
                    compact = true,
                    darkModePreview = false
                )

                Text("Dark AMOLED Cooldown (English)", color = Color(0xFFB4BDC9), style = MaterialTheme.typography.labelMedium)
                OverlayMockCard(
                    config = ModuleConfig(showHint = false, adaptiveOverlayTheme = true, language = AppLanguage.EN),
                    decision = GateDecision.Block(
                        reason = BlockReason.COOLDOWN,
                        cooldownRemainingMs = (1 * 3600 + 54 * 60 + 18) * 1000L,
                        interceptedToday = 8,
                        dailyUsedMinutes = 15
                    ),
                    compact = true,
                    darkModePreview = true
                )
            }
        }
    }
}
