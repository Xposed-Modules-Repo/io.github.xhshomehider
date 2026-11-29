package io.github.xhshomehider.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.xhshomehider.BuildConfig
import io.github.xhshomehider.core.model.AppLanguage
import io.github.xhshomehider.core.model.DailyUsageRecord
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.UsageSummary
import io.github.xhshomehider.ui.LocalStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsTab(
    config: ModuleConfig,
    summary: UsageSummary,
    installedHostVersion: String?,
    launcherIconHidden: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleLauncherIconHidden: (Boolean) -> Unit,
    onToggleDiagnostic: (Boolean) -> Unit,
    onClearStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 近 7 天自律柱状图
        run {
            val totalWeekMin = summary.last7Days.sumOf { it.browsedMinutes }
            val totalWeekIntercepts = summary.last7Days.sumOf { it.interceptedCount }
            SectionCard(
                title = s.sectionWeeklyTrendTitle,
                subtitle = s.sectionWeeklyTrendSubtitle(totalWeekIntercepts, totalWeekMin)
            ) {
                SevenDayBarChart(
                    records = summary.last7Days,
                    dailyLimitMinutes = if (config.dailyLimitEnabled) config.dailyMaxMinutes else null,
                    todayLabel = s.todayShort
                )
            }
        }

        // 2. 最近放风记录
        run {
            SectionCard(
                title = s.sectionRecentSessionsTitle,
                subtitle = s.sectionRecentSessionsSubtitle
            ) {
                if (summary.recentSessions.isEmpty()) {
                    Text(
                        text = s.noRecentSessions,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    val fmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.US) }
                    summary.recentSessions.take(8).forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = fmt.format(Date(entry.startedAtMs)),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = s.sessionDetail(entry.plannedMinutes, entry.actualMinutes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (entry.endedEarly) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = s.endedEarlyTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. 系统、语言、入口与诊断
        run {
            SectionCard(
                title = s.sectionAppEntryTitle,
                subtitle = s.sectionAppEntrySubtitle
            ) {
                // 语言切换（跟随系统 / 简体中文 / English）
                Column {
                    Text(
                        text = s.languageTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = s.languageSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val langOptions = listOf(
                            AppLanguage.SYSTEM to s.languageSystem,
                            AppLanguage.ZH to s.languageZh,
                            AppLanguage.EN to s.languageEn
                        )
                        langOptions.forEach { (lang, label) ->
                            FilterChip(
                                selected = config.language == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                SwitchRow(
                    title = s.toggleHideLauncherTitle,
                    subtitle = s.toggleHideLauncherSubtitle,
                    checked = launcherIconHidden,
                    onCheckedChange = onToggleLauncherIconHidden
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                SwitchRow(
                    title = s.toggleDiagnosticTitle,
                    subtitle = s.toggleDiagnosticSubtitle,
                    checked = config.diagnosticEnabled,
                    onCheckedChange = onToggleDiagnostic
                )

                if (config.diagnosticEnabled) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = s.diagnosticCmdHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                InfoRow(s.infoModuleVersion, "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                InfoRow(s.infoConfigSyncVersion, "v${config.configVersion}")
                InfoRow(s.infoHostVersion, installedHostVersion ?: s.notDetected)

                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.clearStatsButton)
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(s.clearStatsDialogTitle) },
            text = { Text(s.clearStatsDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearStats()
                    }
                ) {
                    Text(s.clearStatsConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(s.cancelAction)
                }
            }
        )
    }
}

@Composable
private fun SevenDayBarChart(
    records: List<DailyUsageRecord>,
    dailyLimitMinutes: Int?,
    todayLabel: String
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryMuted = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val limitLineColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
    val maxVal = maxOf(
        records.maxOfOrNull { it.browsedMinutes } ?: 0,
        dailyLimitMinutes ?: 0,
        30
    ).toFloat()

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val count = records.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.48f).coerceAtMost(28.dp.toPx())
            val chartH = size.height - 8.dp.toPx()

            records.forEachIndexed { idx, rec ->
                val cx = slotW * idx + slotW / 2f
                val left = cx - barW / 2f
                drawRoundRect(
                    color = track,
                    topLeft = Offset(left, 4.dp.toPx()),
                    size = Size(barW, chartH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
                if (rec.browsedMinutes > 0) {
                    val h = (rec.browsedMinutes / maxVal * chartH).coerceAtLeast(6.dp.toPx())
                    val isToday = idx == records.lastIndex
                    drawRoundRect(
                        color = if (isToday) primary else primaryMuted,
                        topLeft = Offset(left, 4.dp.toPx() + chartH - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            if (dailyLimitMinutes != null && dailyLimitMinutes > 0) {
                val y = 4.dp.toPx() + chartH * (1f - (dailyLimitMinutes / maxVal).coerceIn(0f, 1f))
                drawLine(
                    color = limitLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            records.forEachIndexed { idx, rec ->
                val shortDay = if (idx == records.lastIndex) todayLabel else rec.dayKey.takeLast(5)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${rec.browsedMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = shortDay,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
