package io.github.xhshomehider.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xhshomehider.core.i18n.AppStrings
import io.github.xhshomehider.core.logic.TimeFormatter
import io.github.xhshomehider.core.model.BlockReason
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig

/**
 * 与小红书宿主进程内 XhsOverlayRenderer 1:1 对应的 Compose 实时视觉预览组件：
 * - 自动匹配浅色极简纸白 (#FFFFFF / #FF2442) 与深色 AMOLED 纯黑 (#000000 / #FF7A8C)；
 * - 嵌入规则页中实时联动所有开关与文案，并供 Compose Preview 直接渲染验收。
 */
@Composable
fun OverlayMockCard(
    config: ModuleConfig,
    decision: GateDecision.Block,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    darkModePreview: Boolean = isSystemInDarkTheme()
) {
    val s = AppStrings.of(config.language)
    val isDark = !config.adaptiveOverlayTheme || darkModePreview

    val bg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0x1FFFFFFF) else Color(0x18000000)
    val navBg = if (isDark) Color(0xFF0A0A0A) else Color(0xFFFAFAFA)
    val topTabsColor = if (isDark) Color(0x99FFFFFF) else Color(0xFF757C87)
    val topSearchColor = if (isDark) Color(0xCCFFFFFF) else Color(0xFF1A1D24)
    val titleColor = if (isDark) Color(0xFFF1F4F8) else Color(0xFF1A1D24)
    val quoteColor = if (isDark) Color(0xFF9AA3B0) else Color(0xFF5C6470)
    val statsBg = if (isDark) Color(0x14FFFFFF) else Color(0xFFF3F4F6)
    val statsFg = if (isDark) Color(0xFF8A95A5) else Color(0xFF616A77)
    val captionColor = if (isDark) Color(0xFF6D7785) else Color(0xFF7D8592)
    val footerColor = if (isDark) Color(0xFF545D6A) else Color(0xFF9AA1AD)
    val navActive = if (isDark) Color(0xFFFFFFFF) else Color(0xFF1A1D24)
    val navInactive = if (isDark) Color(0x99FFFFFF) else Color(0xFF6E7682)
    val navPlusBg = Color(0xFFFF2442)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
    ) {
        // 模拟小红书顶部导航栏（保留搜索）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.mockTopTabs, color = topTabsColor, fontSize = 11.sp)
            Text(s.mockSearch, color = topSearchColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }

        // 中央遮罩主体
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 16.dp else 22.dp, vertical = if (compact) 18.dp else 30.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val (badgeText, badgeBg, badgeFg, badgeStroke) = when (decision.reason) {
                    BlockReason.READY_TO_BROWSE -> if (isDark) {
                        Quad(s.badgeFocus, Color(0xFF2E161B), Color(0xFFFF8A9A), Color(0x44FF8A9A))
                    } else {
                        Quad(s.badgeFocus, Color(0xFFFFF0F2), Color(0xFFE02441), Color(0x2EE02441))
                    }
                    BlockReason.TIMER_DISABLED -> if (isDark) {
                        Quad(s.badgeHardcore, Color(0xFF1D2228), Color(0xFFB0BEC5), Color(0x2AFFFFFF))
                    } else {
                        Quad(s.badgeHardcore, Color(0xFFF1F3F5), Color(0xFF555E6B), Color(0x1F000000))
                    }
                    BlockReason.COOLDOWN -> if (isDark) {
                        Quad(s.badgeCooldown, Color(0xFF2E2314), Color(0xFFFFCC80), Color(0x44FFCC80))
                    } else {
                        Quad(s.badgeCooldown, Color(0xFFFFF5E6), Color(0xFFB86B00), Color(0x33B86B00))
                    }
                    BlockReason.CURFEW -> if (isDark) {
                        Quad(s.badgeCurfew, Color(0xFF281D30), Color(0xFFCE93D8), Color(0x44CE93D8))
                    } else {
                        Quad(s.badgeCurfew, Color(0xFFF5EEFA), Color(0xFF7B3FA0), Color(0x337B3FA0))
                    }
                    BlockReason.DAILY_MINUTES_EXCEEDED, BlockReason.DAILY_SESSIONS_EXCEEDED -> if (isDark) {
                        Quad(s.badgeQuotaFull, Color(0xFF2F1B1D), Color(0xFFEF9A9A), Color(0x44EF9A9A))
                    } else {
                        Quad(s.badgeQuotaFull, Color(0xFFFDEEEF), Color(0xFFC6283D), Color(0x33C6283D))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeStroke)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeFg,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = s.overlayTitle,
                    color = titleColor,
                    fontSize = if (compact) 17.sp else 20.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )

                if (config.showHint) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = s.resolveQuote(config.customQuote),
                        color = quoteColor,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                if (config.showQuotaOnOverlay) {
                    val caption = buildList {
                        if (decision.interceptedToday > 0) add(s.overlayStatIntercepted(decision.interceptedToday))
                        if (config.dailyLimitEnabled) {
                            add(s.overlayStatBrowsedOf(decision.dailyUsedMinutes, decision.dailyMaxMinutes))
                        } else if (decision.dailyUsedMinutes > 0) {
                            add(s.overlayStatBrowsed(decision.dailyUsedMinutes))
                        }
                    }.joinToString("  |  ")
                    if (caption.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statsBg
                        ) {
                            Text(
                                text = caption,
                                color = statsFg,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (config.timerEnabled) {
                    Spacer(Modifier.height(18.dp))
                    val (pillText, pillBg, pillFg, pillStroke, subText) = when (decision.reason) {
                        BlockReason.READY_TO_BROWSE -> {
                            val cd = s.formatDuration(config.cooldownMinutes)
                            val cap = if (config.cooldownMinutes > 0) {
                                s.overlayBrowseCaptionWithCooldown(config.defaultSessionMinutes, cd)
                            } else {
                                s.overlayBrowseCaptionNoCooldown(config.defaultSessionMinutes)
                            }
                            if (isDark) {
                                Penta(s.overlayBrowseButton, Color(0xFFFF7A8C), Color(0xFF33060E), Color.Transparent, cap)
                            } else {
                                Penta(s.overlayBrowseButton, Color(0xFFFF2442), Color.White, Color.Transparent, cap)
                            }
                        }
                        BlockReason.COOLDOWN -> if (isDark) {
                            Penta(
                                s.overlayCooldownButton(TimeFormatter.formatCountdown(decision.cooldownRemainingMs)),
                                Color(0xFF191D24), Color(0xFFC2C9D2), Color(0x30FFFFFF),
                                s.overlayCooldownCaption
                            )
                        } else {
                            Penta(
                                s.overlayCooldownButton(TimeFormatter.formatCountdown(decision.cooldownRemainingMs)),
                                Color(0xFFF4F5F7), Color(0xFF555E6B), Color(0x1A000000),
                                s.overlayCooldownCaption
                            )
                        }
                        BlockReason.CURFEW -> if (isDark) {
                            Penta(
                                s.overlayCurfewButton(decision.curfewWindowText ?: ""),
                                Color(0xFF1D1924), Color(0xFFC5B4CC), Color(0x30CE93D8),
                                s.overlayCurfewCaption
                            )
                        } else {
                            Penta(
                                s.overlayCurfewButton(decision.curfewWindowText ?: ""),
                                Color(0xFFF6F1FA), Color(0xFF6D3A8C), Color(0x267B3FA0),
                                s.overlayCurfewCaption
                            )
                        }
                        BlockReason.DAILY_MINUTES_EXCEEDED -> if (isDark) {
                            Penta(
                                s.overlayDailyMinButton,
                                Color(0xFF24191B), Color(0xFFD9B0B2), Color(0x30EF9A9A),
                                s.overlayDailyMinCaption(TimeFormatter.formatClockMinute(config.dayResetHour * 60))
                            )
                        } else {
                            Penta(
                                s.overlayDailyMinButton,
                                Color(0xFFFDF0F1), Color(0xFFB02B3D), Color(0x26C6283D),
                                s.overlayDailyMinCaption(TimeFormatter.formatClockMinute(config.dayResetHour * 60))
                            )
                        }
                        BlockReason.DAILY_SESSIONS_EXCEEDED -> if (isDark) {
                            Penta(
                                s.overlayDailySessButton,
                                Color(0xFF24191B), Color(0xFFD9B0B2), Color(0x30EF9A9A),
                                s.overlayDailySessCaption(decision.dailySessionsUsed, decision.dailyMaxSessions)
                            )
                        } else {
                            Penta(
                                s.overlayDailySessButton,
                                Color(0xFFFDF0F1), Color(0xFFB02B3D), Color(0x26C6283D),
                                s.overlayDailySessCaption(decision.dailySessionsUsed, decision.dailyMaxSessions)
                            )
                        }
                        BlockReason.TIMER_DISABLED -> Penta("", Color.Transparent, Color.Transparent, Color.Transparent, "")
                    }
                    if (pillText.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = pillBg,
                            border = if (pillStroke != Color.Transparent) BorderStroke(1.dp, pillStroke) else null,
                            modifier = Modifier.widthIn(min = 168.dp)
                        ) {
                            Text(
                                text = pillText,
                                color = pillFg,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 11.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = subText,
                            color = captionColor,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (config.showHint) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = s.overlayFooterHint,
                        color = footerColor,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 模拟小红书底部导航栏（实时联动隐藏市集 / 发布 + / 消息开关）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(navBg)
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.mockNavHome, color = navActive, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            if (!config.hideMarketTab) {
                Text(s.mockNavMarket, color = navInactive, fontSize = 11.sp)
            }
            if (!config.hidePostButton) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = navPlusBg
                ) {
                    Text(
                        text = "+",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 1.dp)
                    )
                }
            }
            if (!config.hideMessagesTab) {
                Text(s.mockNavInbox, color = navInactive, fontSize = 11.sp)
            }
            Text(s.mockNavMe, color = navInactive, fontSize = 11.sp)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
private data class Penta<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
