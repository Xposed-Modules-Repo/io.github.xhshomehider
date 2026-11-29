package io.github.xhshomehider.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.xhshomehider.core.logic.TimeFormatter
import io.github.xhshomehider.core.model.BlockReason
import io.github.xhshomehider.core.model.FloatingPillMode
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.ui.LocalStrings
import io.github.xhshomehider.ui.components.OverlayMockCard
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesTab(
    config: ModuleConfig,
    onUpdateConfig: (ModuleConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    var quoteDraft by remember(config.customQuote, s.isEnglish) {
        mutableStateOf(s.resolveQuote(config.customQuote))
    }
    var editingCurfewStart by remember { mutableStateOf<Boolean?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 卡片 1：放风与冷静期核心规则
        item {
            SectionCard(
                title = s.sectionBrowseCooldownTitle,
                subtitle = s.sectionBrowseCooldownSubtitle
            ) {
                SwitchRow(
                    title = s.togglePermanentBlockTitle,
                    subtitle = s.togglePermanentBlockSubtitle,
                    checked = config.permanentBlockMode,
                    onCheckedChange = { onUpdateConfig(config.copy(timerEnabled = !it)) }
                )

                AnimatedVisibility(visible = config.timerEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // 默认放风时长（5 / 10 / 15）
                        Column {
                            Text(
                                text = s.defaultDurationTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = s.defaultDurationSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModuleConfig.QUICK_DURATIONS_MIN.forEach { mins ->
                                    FilterChip(
                                        selected = config.defaultSessionMinutes == mins,
                                        onClick = { onUpdateConfig(config.copy(defaultSessionMinutes = mins)) },
                                        label = { Text(s.minutesLabel(mins)) }
                                    )
                                }
                            }
                        }

                        // 自定义单次上限
                        SliderBlock(
                            label = s.maxCustomDurationLabel,
                            valueText = s.minutesLabel(config.maxSessionMinutes),
                            value = config.maxSessionMinutes.toFloat(),
                            valueRange = 15f..180f,
                            steps = 0,
                            onValueChange = { raw ->
                                val stepped = ((raw / 5f).roundToInt() * 5).coerceIn(15, 180)
                                onUpdateConfig(config.copy(maxSessionMinutes = stepped))
                            }
                        )

                        // 冷静期快捷选择 + 滑块
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = s.cooldownAfterBrowseLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = s.formatDuration(config.cooldownMinutes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            val cooldownPresets = listOf(0, 10, 30, 60, 120, 240)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                cooldownPresets.forEach { preset ->
                                    FilterChip(
                                        selected = config.cooldownMinutes == preset,
                                        onClick = { onUpdateConfig(config.copy(cooldownMinutes = preset)) },
                                        label = { Text(if (preset == 0) s.presetOff else s.formatDuration(preset)) }
                                    )
                                }
                            }
                            Slider(
                                value = config.cooldownMinutes.coerceAtMost(360).toFloat(),
                                onValueChange = { raw ->
                                    val stepped = ((raw / 10f).roundToInt() * 10).coerceIn(0, 360)
                                    onUpdateConfig(config.copy(cooldownMinutes = stepped))
                                },
                                valueRange = 0f..360f
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Column {
                            Text(
                                text = s.floatingPillTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = s.pillModeSubtitle(config.floatingPillMode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FloatingPillMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = config.floatingPillMode == mode,
                                        onClick = { onUpdateConfig(config.copy(floatingPillMode = mode)) },
                                        label = { Text(s.pillModeLabel(mode)) }
                                    )
                                }
                            }
                        }

                        SwitchRow(
                            title = s.toggleRemindTitle,
                            subtitle = s.toggleRemindSubtitle,
                            checked = config.remindEnabled,
                            onCheckedChange = { onUpdateConfig(config.copy(remindEnabled = it)) }
                        )
                    }
                }
            }
        }

        // 卡片 2：每日总配额上限（默认关闭）
        item {
            SectionCard(
                title = s.sectionDailyLimitTitle,
                subtitle = s.sectionDailyLimitSubtitle
            ) {
                SwitchRow(
                    title = s.toggleDailyLimitTitle,
                    subtitle = s.toggleDailyLimitSubtitle,
                    checked = config.dailyLimitEnabled,
                    onCheckedChange = { onUpdateConfig(config.copy(dailyLimitEnabled = it)) }
                )

                AnimatedVisibility(visible = config.dailyLimitEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        SliderBlock(
                            label = s.dailyMaxMinutesLabel,
                            valueText = s.minutesLabel(config.dailyMaxMinutes),
                            value = config.dailyMaxMinutes.toFloat(),
                            valueRange = 15f..180f,
                            steps = 0,
                            onValueChange = { raw ->
                                val v = ((raw / 5f).roundToInt() * 5).coerceIn(15, 180)
                                onUpdateConfig(config.copy(dailyMaxMinutes = v))
                            }
                        )

                        SliderBlock(
                            label = s.dailyMaxSessionsLabel,
                            valueText = s.sessionsCountLabel(config.dailyMaxSessions),
                            value = config.dailyMaxSessions.toFloat(),
                            valueRange = 1f..10f,
                            steps = 8,
                            onValueChange = { raw ->
                                onUpdateConfig(config.copy(dailyMaxSessions = raw.roundToInt().coerceIn(1, 10)))
                            }
                        )

                        Column {
                            Text(
                                text = s.dailyResetHourLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0, 3, 4, 5).forEach { hour ->
                                    FilterChip(
                                        selected = config.dayResetHour == hour,
                                        onClick = { onUpdateConfig(config.copy(dayResetHour = hour)) },
                                        label = { Text(TimeFormatter.formatClockMinute(hour * 60)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 卡片 3：夜间 / 专注宵禁（默认关闭）
        item {
            SectionCard(
                title = s.sectionCurfewTitle,
                subtitle = s.sectionCurfewSubtitle
            ) {
                SwitchRow(
                    title = s.toggleCurfewTitle,
                    subtitle = s.toggleCurfewSubtitle,
                    checked = config.curfewEnabled,
                    onCheckedChange = { onUpdateConfig(config.copy(curfewEnabled = it)) }
                )

                AnimatedVisibility(visible = config.curfewEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingCurfewStart = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(s.curfewStartBtn(TimeFormatter.formatClockMinute(config.curfewStartMinute)))
                            }
                            OutlinedButton(
                                onClick = { editingCurfewStart = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(s.curfewEndBtn(TimeFormatter.formatClockMinute(config.curfewEndMinute)))
                            }
                        }
                        Text(
                            text = s.curfewWindowHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 卡片 4：底部导航栏精简（默认全部关闭）
        item {
            SectionCard(
                title = s.sectionBottomBarTitle,
                subtitle = s.sectionBottomBarSubtitle
            ) {
                SwitchRow(
                    title = s.toggleHideMarketTitle,
                    subtitle = s.toggleHideMarketSubtitle,
                    checked = config.hideMarketTab,
                    onCheckedChange = { onUpdateConfig(config.copy(hideMarketTab = it)) }
                )

                SwitchRow(
                    title = s.toggleHidePostTitle,
                    subtitle = s.toggleHidePostSubtitle,
                    checked = config.hidePostButton,
                    onCheckedChange = { onUpdateConfig(config.copy(hidePostButton = it)) }
                )

                SwitchRow(
                    title = s.toggleHideMessagesTitle,
                    subtitle = s.toggleHideMessagesSubtitle,
                    checked = config.hideMessagesTab,
                    onCheckedChange = { onUpdateConfig(config.copy(hideMessagesTab = it)) }
                )
            }
        }

        // 卡片 5：范围、外观与静音 + 实时缩略预览
        item {
            SectionCard(
                title = s.sectionOverlayTitle,
                subtitle = s.sectionOverlaySubtitle
            ) {
                SwitchRow(
                    title = s.toggleAllowFollowTitle,
                    subtitle = s.toggleAllowFollowSubtitle,
                    checked = config.allowFollowTab,
                    onCheckedChange = { onUpdateConfig(config.copy(allowFollowTab = it)) }
                )

                SwitchRow(
                    title = s.toggleAdaptiveThemeTitle,
                    subtitle = s.toggleAdaptiveThemeSubtitle,
                    checked = config.adaptiveOverlayTheme,
                    onCheckedChange = { onUpdateConfig(config.copy(adaptiveOverlayTheme = it)) }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                SwitchRow(
                    title = s.toggleMuteTitle,
                    subtitle = s.toggleMuteSubtitle,
                    checked = config.mutePlayer,
                    onCheckedChange = { onUpdateConfig(config.copy(mutePlayer = it)) }
                )

                SwitchRow(
                    title = s.toggleShowHintTitle,
                    subtitle = s.toggleShowHintSubtitle,
                    checked = config.showHint,
                    onCheckedChange = { onUpdateConfig(config.copy(showHint = it)) }
                )

                AnimatedVisibility(visible = config.showHint) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = quoteDraft,
                            onValueChange = { quoteDraft = it.take(60) },
                            label = { Text(s.customQuoteLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        TextButton(
                            onClick = { onUpdateConfig(config.copy(customQuote = quoteDraft)) },
                            enabled = quoteDraft.trim() != s.resolveQuote(config.customQuote)
                        ) {
                            Text(s.applyAction)
                        }
                    }
                }

                SwitchRow(
                    title = s.toggleShowQuotaTitle,
                    subtitle = s.toggleShowQuotaSubtitle,
                    checked = config.showQuotaOnOverlay,
                    onCheckedChange = { onUpdateConfig(config.copy(showQuotaOnOverlay = it)) }
                )

                Spacer(Modifier.height(4.dp))
                OverlayMockCard(
                    config = config.copy(customQuote = quoteDraft.ifBlank { ModuleConfig.DEFAULT_QUOTE }),
                    decision = GateDecision.Block(
                        reason = if (config.timerEnabled) BlockReason.READY_TO_BROWSE else BlockReason.TIMER_DISABLED,
                        allowedMaxMinutes = config.maxSessionMinutes,
                        dailyUsedMinutes = 15,
                        dailyMaxMinutes = if (config.dailyLimitEnabled) config.dailyMaxMinutes else 0,
                        interceptedToday = 6
                    ),
                    compact = true
                )
            }
        }
    }

    editingCurfewStart?.let { isStart ->
        val currentMinute = if (isStart) config.curfewStartMinute else config.curfewEndMinute
        ClockTimePickerDialog(
            title = if (isStart) s.curfewDialogStartTitle else s.curfewDialogEndTitle,
            initialMinute = currentMinute,
            onDismiss = { editingCurfewStart = null },
            onConfirm = { picked ->
                onUpdateConfig(
                    if (isStart) config.copy(curfewStartMinute = picked)
                    else config.copy(curfewEndMinute = picked)
                )
                editingCurfewStart = null
            }
        )
    }
}

@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SliderBlock(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
private fun ClockTimePickerDialog(
    title: String,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val s = LocalStrings.current
    var hour by remember { mutableIntStateOf((initialMinute / 60).coerceIn(0, 23)) }
    var minute by remember { mutableIntStateOf(((initialMinute % 60) / 15) * 15) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = TimeFormatter.formatClockMinute(hour * 60 + minute),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(s.hourLabel(hour), style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = hour.toFloat(),
                    onValueChange = { hour = it.roundToInt().coerceIn(0, 23) },
                    valueRange = 0f..23f,
                    steps = 22
                )
                Text(s.minuteLabel(minute), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 15, 30, 45).forEach { m ->
                        FilterChip(
                            selected = minute == m,
                            onClick = { minute = m },
                            label = { Text(String.format(Locale.US, ":%02d", m)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(hour * 60 + minute) }) {
                Text(s.confirmAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelAction)
            }
        }
    )
}
