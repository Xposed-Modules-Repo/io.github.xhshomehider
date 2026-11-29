package io.github.xhshomehider.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.xhshomehider.core.logic.TimeFormatter
import io.github.xhshomehider.core.model.BlockReason
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.UsageSummary
import io.github.xhshomehider.ui.LocalStrings
import io.github.xhshomehider.ui.components.AppIcons

@Composable
fun HomeTab(
    config: ModuleConfig,
    summary: UsageSummary,
    gateDecision: GateDecision,
    installedHostVersion: String?,
    nowWallMs: Long,
    onToggleMaster: (Boolean) -> Unit,
    onTogglePermanentBlock: (Boolean) -> Unit,
    onEndBrowseEarly: () -> Unit,
    onOpenHost: () -> Unit,
    onGoRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val active = summary.heartbeat.isActiveRecently(nowWallMs)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 模块激活与宿主注入状态条
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (active) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                        contentDescription = null,
                        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        val hostVer = summary.heartbeat.hostVersionName.ifEmpty { installedHostVersion ?: s.notDetected }
                        Text(
                            text = if (active) s.moduleActiveTitle(hostVer) else s.moduleWaitingTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (active) {
                                s.moduleActiveSubtitle
                            } else {
                                s.moduleWaitingSubtitle(installedHostVersion ?: ModuleConfig.TARGET_PACKAGE)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Hero 总开关卡片
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (config.masterEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (config.masterEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Icon(
                                imageVector = AppIcons.Shield,
                                contentDescription = null,
                                tint = if (config.masterEnabled) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.masterCardTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (config.masterEnabled) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = if (config.masterEnabled) s.masterActiveDesc else s.masterPausedDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (config.masterEnabled) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Switch(
                            checked = config.masterEnabled,
                            onCheckedChange = onToggleMaster
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // 当前自律运行态胶囊
                    val stateBadge = when {
                        !config.masterEnabled -> s.statePaused
                        gateDecision is GateDecision.Allow && gateDecision.isFromTimer ->
                            s.stateBrowsing(TimeFormatter.formatCountdown(gateDecision.browseRemainingMs))
                        gateDecision is GateDecision.Block && gateDecision.reason == BlockReason.COOLDOWN ->
                            s.stateCooldown(TimeFormatter.formatCountdown(gateDecision.cooldownRemainingMs))
                        gateDecision is GateDecision.Block && gateDecision.reason == BlockReason.CURFEW ->
                            s.stateCurfew(gateDecision.curfewWindowText ?: "")
                        gateDecision is GateDecision.Block &&
                            (gateDecision.reason == BlockReason.DAILY_MINUTES_EXCEEDED || gateDecision.reason == BlockReason.DAILY_SESSIONS_EXCEEDED) ->
                            s.stateDailyQuotaExhausted
                        !config.timerEnabled -> s.stateHardcore
                        config.cooldownMinutes > 0 ->
                            s.stateDefaultRule(config.defaultSessionMinutes, s.formatDuration(config.cooldownMinutes))
                        else -> s.stateDefaultRuleNoCooldown(config.defaultSessionMinutes)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (config.masterEnabled) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        val isBrowsingNow = config.masterEnabled && gateDecision is GateDecision.Allow && gateDecision.isFromTimer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = if (isBrowsingNow) 4.dp else 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stateBadge,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isBrowsingNow) {
                                TextButton(
                                    onClick = onEndBrowseEarly,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = s.endEarlyAction,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2.5 永久屏蔽模式快捷开关（默认关闭）
        if (config.masterEnabled) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (config.permanentBlockMode) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        SwitchRow(
                            title = s.togglePermanentBlockTitle,
                            subtitle = s.togglePermanentBlockSubtitle,
                            checked = config.permanentBlockMode,
                            onCheckedChange = onTogglePermanentBlock
                        )
                    }
                }
            }
        }

        // 3. 今日自律数据概览卡片
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.todayOverviewTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (summary.streakDays > 0) {
                            AssistChip(
                                onClick = {},
                                label = { Text(s.streakChip(summary.streakDays)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.StreakFlame,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = s.metricIntercepted,
                            value = "${summary.today.interceptedCount}",
                            unit = s.unitCount,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = s.metricSessions,
                            value = "${summary.today.sessionsCount}",
                            unit = if (config.dailyLimitEnabled) s.unitCountOf(config.dailyMaxSessions) else s.unitCount,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = s.metricBrowsed,
                            value = "${summary.today.browsedMinutes}",
                            unit = if (config.dailyLimitEnabled) s.unitMinOf(config.dailyMaxMinutes) else s.unitMin,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (config.dailyLimitEnabled) {
                        Spacer(Modifier.height(14.dp))
                        val progress = (summary.today.browsedMinutes.toFloat() / config.dailyMaxMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = s.dailyLimitProgressHint(
                                config.dailyMaxMinutes,
                                config.dailyMaxSessions,
                                TimeFormatter.formatClockMinute(config.dayResetHour * 60)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. 快捷动作按钮行
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenHost,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(AppIcons.OpenExternal, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.openHostButton)
                }
                OutlinedButton(
                    onClick = onGoRules,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(AppIcons.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.editRulesButton)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}
