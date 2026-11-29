package io.github.xhshomehider.hook

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import io.github.xhshomehider.XLog
import io.github.xhshomehider.core.i18n.AppStrings
import io.github.xhshomehider.core.logic.TimeFormatter
import io.github.xhshomehider.core.model.BlockReason
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig

/**
 * 小红书宿主进程内的 Material 3 零依赖自适应渲染器。
 * 支持自动跟随小红书浅色（极简纸白 #FFFFFF）/ 深色（AMOLED 纯黑 #000000）主题，
 * 并兼容 FrameLayout / ConstraintLayout / RelativeLayout / LinearLayout / RefreshLayout 等多种宿主容器。
 */
class XhsOverlayRenderer(
    private val evaluateCurrentGate: () -> GateDecision,
    private val onStartBrowseRequested: (minutes: Int, context: Context) -> Unit,
    private val onEndBrowseEarlyRequested: (context: Context) -> Unit
) {

    private var floatingPill: TextView? = null

    private data class OverlayPalette(
        val isDark: Boolean,
        val bg: Int,
        val title: Int,
        val quote: Int,
        val statsBg: Int,
        val statsText: Int,
        val caption: Int,
        val footer: Int,
        val focusBadgeBg: Int,
        val focusBadgeText: Int,
        val focusBadgeStroke: Int,
        val hardcoreBadgeBg: Int,
        val hardcoreBadgeText: Int,
        val hardcoreBadgeStroke: Int,
        val cooldownBadgeBg: Int,
        val cooldownBadgeText: Int,
        val cooldownBadgeStroke: Int,
        val curfewBadgeBg: Int,
        val curfewBadgeText: Int,
        val curfewBadgeStroke: Int,
        val quotaBadgeBg: Int,
        val quotaBadgeText: Int,
        val quotaBadgeStroke: Int,
        val primaryBtnBg: Int,
        val primaryBtnText: Int,
        val mutedBtnBg: Int,
        val mutedBtnText: Int,
        val mutedBtnStroke: Int,
        val curfewBtnBg: Int,
        val curfewBtnText: Int,
        val curfewBtnStroke: Int,
        val quotaBtnBg: Int,
        val quotaBtnText: Int,
        val quotaBtnStroke: Int,
        val dialogBg: Int,
        val dialogStroke: Int,
        val chipBg: Int,
        val chipText: Int,
        val chipStroke: Int,
        val chipSelectedBg: Int,
        val chipSelectedText: Int,
        val chipSelectedStroke: Int,
        val inputBg: Int,
        val inputStroke: Int,
        val stepperBg: Int
    )

    private val darkPalette = OverlayPalette(
        isDark = true,
        bg = Color.BLACK,
        title = Color.parseColor("#F1F4F8"),
        quote = Color.parseColor("#9AA3B0"),
        statsBg = Color.parseColor("#14FFFFFF"),
        statsText = Color.parseColor("#8A95A5"),
        caption = Color.parseColor("#6D7785"),
        footer = Color.parseColor("#545D6A"),
        focusBadgeBg = Color.parseColor("#2E161B"),
        focusBadgeText = Color.parseColor("#FF8A9A"),
        focusBadgeStroke = Color.parseColor("#44FF8A9A"),
        hardcoreBadgeBg = Color.parseColor("#1D2228"),
        hardcoreBadgeText = Color.parseColor("#B0BEC5"),
        hardcoreBadgeStroke = Color.parseColor("#2AFFFFFF"),
        cooldownBadgeBg = Color.parseColor("#2E2314"),
        cooldownBadgeText = Color.parseColor("#FFCC80"),
        cooldownBadgeStroke = Color.parseColor("#44FFCC80"),
        curfewBadgeBg = Color.parseColor("#281D30"),
        curfewBadgeText = Color.parseColor("#CE93D8"),
        curfewBadgeStroke = Color.parseColor("#44CE93D8"),
        quotaBadgeBg = Color.parseColor("#2F1B1D"),
        quotaBadgeText = Color.parseColor("#EF9A9A"),
        quotaBadgeStroke = Color.parseColor("#44EF9A9A"),
        primaryBtnBg = Color.parseColor("#FF7A8C"),
        primaryBtnText = Color.parseColor("#33060E"),
        mutedBtnBg = Color.parseColor("#191D24"),
        mutedBtnText = Color.parseColor("#C2C9D2"),
        mutedBtnStroke = Color.parseColor("#30FFFFFF"),
        curfewBtnBg = Color.parseColor("#1D1924"),
        curfewBtnText = Color.parseColor("#C5B4CC"),
        curfewBtnStroke = Color.parseColor("#30CE93D8"),
        quotaBtnBg = Color.parseColor("#24191B"),
        quotaBtnText = Color.parseColor("#D9B0B2"),
        quotaBtnStroke = Color.parseColor("#30EF9A9A"),
        dialogBg = Color.parseColor("#1A1E26"),
        dialogStroke = Color.parseColor("#26FFFFFF"),
        chipBg = Color.parseColor("#232833"),
        chipText = Color.parseColor("#C7CFD9"),
        chipStroke = Color.parseColor("#18FFFFFF"),
        chipSelectedBg = Color.parseColor("#381B22"),
        chipSelectedText = Color.parseColor("#FF8A9A"),
        chipSelectedStroke = Color.parseColor("#FF8A9A"),
        inputBg = Color.parseColor("#11151B"),
        inputStroke = Color.parseColor("#24FFFFFF"),
        stepperBg = Color.parseColor("#242A35")
    )

    private val lightPalette = OverlayPalette(
        isDark = false,
        bg = Color.WHITE,
        title = Color.parseColor("#1A1D24"),
        quote = Color.parseColor("#5C6470"),
        statsBg = Color.parseColor("#F3F4F6"),
        statsText = Color.parseColor("#616A77"),
        caption = Color.parseColor("#7D8592"),
        footer = Color.parseColor("#9AA1AD"),
        focusBadgeBg = Color.parseColor("#FFF0F2"),
        focusBadgeText = Color.parseColor("#E02441"),
        focusBadgeStroke = Color.parseColor("#2EE02441"),
        hardcoreBadgeBg = Color.parseColor("#F1F3F5"),
        hardcoreBadgeText = Color.parseColor("#555E6B"),
        hardcoreBadgeStroke = Color.parseColor("#1F000000"),
        cooldownBadgeBg = Color.parseColor("#FFF5E6"),
        cooldownBadgeText = Color.parseColor("#B86B00"),
        cooldownBadgeStroke = Color.parseColor("#33B86B00"),
        curfewBadgeBg = Color.parseColor("#F5EEFA"),
        curfewBadgeText = Color.parseColor("#7B3FA0"),
        curfewBadgeStroke = Color.parseColor("#337B3FA0"),
        quotaBadgeBg = Color.parseColor("#FDEEEF"),
        quotaBadgeText = Color.parseColor("#C6283D"),
        quotaBadgeStroke = Color.parseColor("#33C6283D"),
        primaryBtnBg = Color.parseColor("#FF2442"),
        primaryBtnText = Color.WHITE,
        mutedBtnBg = Color.parseColor("#F4F5F7"),
        mutedBtnText = Color.parseColor("#555E6B"),
        mutedBtnStroke = Color.parseColor("#1A000000"),
        curfewBtnBg = Color.parseColor("#F6F1FA"),
        curfewBtnText = Color.parseColor("#6D3A8C"),
        curfewBtnStroke = Color.parseColor("#267B3FA0"),
        quotaBtnBg = Color.parseColor("#FDF0F1"),
        quotaBtnText = Color.parseColor("#B02B3D"),
        quotaBtnStroke = Color.parseColor("#26C6283D"),
        dialogBg = Color.WHITE,
        dialogStroke = Color.parseColor("#14000000"),
        chipBg = Color.parseColor("#F3F4F6"),
        chipText = Color.parseColor("#38404B"),
        chipStroke = Color.parseColor("#14000000"),
        chipSelectedBg = Color.parseColor("#FFF0F2"),
        chipSelectedText = Color.parseColor("#E02441"),
        chipSelectedStroke = Color.parseColor("#E02441"),
        inputBg = Color.parseColor("#F6F7F9"),
        inputStroke = Color.parseColor("#18000000"),
        stepperBg = Color.parseColor("#E9ECEF")
    )

    private fun resolvePalette(context: Context, config: ModuleConfig): OverlayPalette {
        if (!config.adaptiveOverlayTheme) return darkPalette
        val nightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val hostBgDark = try {
            val act = findActivity(context)
            val bg = act?.window?.decorView?.background as? ColorDrawable
            if (bg != null && Color.alpha(bg.color) > 128) {
                val lum = (0.299 * Color.red(bg.color) + 0.587 * Color.green(bg.color) + 0.114 * Color.blue(bg.color)) / 255.0
                lum < 0.35
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
        val isDark = hostBgDark ?: nightMode
        return if (isDark) darkPalette else lightPalette
    }

    /**
     * 确保遮罩存在且与当前配置及深浅模式匹配；返回 true 表示本次新建或重建了遮罩。
     */
    fun ensureOverlay(root: ViewGroup, config: ModuleConfig, decision: GateDecision.Block): Boolean {
        val host = resolveOverlayHost(root)
        val existing = root.getTag(HookAnchors.KEY_OVERLAY_REF) as? View
        val existingVer = root.getTag(HookAnchors.KEY_OVERLAY_VERSION) as? Long
        val palette = resolvePalette(host.context, config)
        val existingHolder = existing?.getTag(TAG_HOLDER) as? OverlayHolder

        if (existing != null &&
            existing.parent === host &&
            existingVer == config.configVersion &&
            existingHolder?.isDark == palette.isDark
        ) {
            if (existing.visibility != View.VISIBLE) existing.visibility = View.VISIBLE
            if (host.childCount > 0 && host.getChildAt(host.childCount - 1) !== existing) {
                existing.bringToFront()
            }
            refreshOverlayBindings(existing, config, decision, palette)
            return false
        }

        if (existing != null) {
            try { (existing.parent as? ViewGroup)?.removeView(existing) } catch (_: Throwable) {}
        }

        val ctx = host.context
        val d = ctx.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d
        val s = AppStrings.of(config.language)

        val overlay = FrameLayout(ctx).apply {
            tag = HookAnchors.OVERLAY_TAG
            setBackgroundColor(palette.bg)
            isClickable = true
            isFocusable = true
        }

        val contentCol = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }

        val badgeView = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(5), dp(12), dp(5))
        }
        contentCol.addView(badgeView, wrapLp(bottomMargin = dp(18)))

        val titleView = TextView(ctx).apply {
            text = s.overlayTitle
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            setTextColor(palette.title)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        contentCol.addView(titleView, wrapLp(bottomMargin = dp(10)))

        val quoteView = TextView(ctx).apply {
            text = s.resolveQuote(config.customQuote)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.quote)
            gravity = Gravity.CENTER
            setLineSpacing(dpf(4f), 1f)
            visibility = if (config.showHint) View.VISIBLE else View.GONE
        }
        contentCol.addView(quoteView, wrapLp(bottomMargin = dp(16)))

        val statsView = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.statsText)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = roundedRect(
                fillColor = palette.statsBg,
                strokeColor = Color.TRANSPARENT,
                strokePx = 0,
                radiusPx = dpf(12f)
            )
        }
        contentCol.addView(statsView, wrapLp(bottomMargin = dp(24)))

        val actionButton = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            minHeight = dp(48)
            minWidth = dp(188)
            setPadding(dp(26), dp(12), dp(26), dp(12))
            isClickable = true
            isFocusable = true
        }
        contentCol.addView(actionButton, wrapLp(bottomMargin = dp(10)))

        val actionCaption = TextView(ctx).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.caption)
            gravity = Gravity.CENTER
        }
        contentCol.addView(actionCaption, wrapLp(bottomMargin = dp(24)))

        val footerView = TextView(ctx).apply {
            text = s.overlayFooterHint
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.footer)
            gravity = Gravity.CENTER
            visibility = if (config.showHint) View.VISIBLE else View.GONE
        }
        contentCol.addView(footerView, wrapLp())

        val holder = OverlayHolder(
            badgeView = badgeView,
            titleView = titleView,
            quoteView = quoteView,
            statsView = statsView,
            actionButton = actionButton,
            actionCaption = actionCaption,
            footerView = footerView,
            density = d,
            isDark = palette.isDark
        )
        overlay.setTag(TAG_HOLDER, holder)

        actionButton.setOnClickListener { view ->
            onActionPillClicked(view)
        }

        overlay.addView(
            contentCol,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        val hostLp = if (host is LinearLayout) {
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        } else {
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        host.addView(overlay, hostLp)
        overlay.bringToFront()
        root.setTag(HookAnchors.KEY_OVERLAY_REF, overlay)
        root.setTag(HookAnchors.KEY_OVERLAY_VERSION, config.configVersion)

        refreshOverlayBindings(overlay, config, decision, palette)
        startOverlayTicker(overlay)
        return true
    }

    fun removeOverlay(root: ViewGroup) {
        try {
            val ov = root.getTag(HookAnchors.KEY_OVERLAY_REF) as? View ?: return
            (ov.parent as? ViewGroup)?.removeView(ov)
            root.setTag(HookAnchors.KEY_OVERLAY_REF, null)
            root.setTag(HookAnchors.KEY_OVERLAY_VERSION, null)
        } catch (_: Throwable) {}
    }

    /**
     * 针对小红书叶子 Fragment 可能是 RefreshLayout 的情况，优先挑出可自由叠加子视图的容器。
     */
    private fun resolveOverlayHost(root: ViewGroup): ViewGroup {
        val cn = root.javaClass.name.lowercase()
        if (cn.contains("refresh") || cn.contains("swiperefresh")) {
            val parent = root.parent as? ViewGroup
            if (parent != null) {
                val pcn = parent.javaClass.name.lowercase()
                if (pcn.contains("framelayout") || pcn.contains("relativelayout") ||
                    pcn.contains("constraintlayout") || pcn.contains("coordinatorlayout")
                ) {
                    return parent
                }
            }
        }
        return root
    }

    private fun refreshOverlayBindings(
        overlay: View,
        config: ModuleConfig,
        decision: GateDecision.Block,
        palette: OverlayPalette
    ) {
        val holder = overlay.getTag(TAG_HOLDER) as? OverlayHolder ?: return
        val s = AppStrings.of(config.language)
        val statsText = buildStatsCaption(config, decision, s)
        val cooldownSec = if (decision.reason == BlockReason.COOLDOWN) {
            ((decision.cooldownRemainingMs.coerceAtLeast(0L) + 999L) / 1000L)
        } else {
            -1L
        }
        val stateSig = "${palette.isDark}|${s.isEnglish}|${decision.reason}|$cooldownSec|$statsText|${config.timerEnabled}|${config.showQuotaOnOverlay}|${config.defaultSessionMinutes}|${config.cooldownMinutes}|${decision.curfewWindowText}"
        if (holder.lastStateSig == stateSig) return
        holder.lastStateSig = stateSig
        val d = holder.density

        if (holder.lastIsEnglish != s.isEnglish) {
            holder.titleView.text = s.overlayTitle
            holder.quoteView.text = s.resolveQuote(config.customQuote)
            holder.footerView.text = s.overlayFooterHint
        }

        if (holder.lastBadgeReason != decision.reason || holder.lastIsEnglish != s.isEnglish) {
            holder.lastBadgeReason = decision.reason
            holder.lastIsEnglish = s.isEnglish
            when (decision.reason) {
                BlockReason.READY_TO_BROWSE -> {
                    holder.badgeView.text = s.badgeFocus
                    holder.badgeView.setTextColor(palette.focusBadgeText)
                    holder.badgeView.background = roundedRect(palette.focusBadgeBg, palette.focusBadgeStroke, (1 * d).toInt(), 999f)
                }
                BlockReason.TIMER_DISABLED -> {
                    holder.badgeView.text = s.badgeHardcore
                    holder.badgeView.setTextColor(palette.hardcoreBadgeText)
                    holder.badgeView.background = roundedRect(palette.hardcoreBadgeBg, palette.hardcoreBadgeStroke, (1 * d).toInt(), 999f)
                }
                BlockReason.COOLDOWN -> {
                    holder.badgeView.text = s.badgeCooldown
                    holder.badgeView.setTextColor(palette.cooldownBadgeText)
                    holder.badgeView.background = roundedRect(palette.cooldownBadgeBg, palette.cooldownBadgeStroke, (1 * d).toInt(), 999f)
                }
                BlockReason.CURFEW -> {
                    holder.badgeView.text = s.badgeCurfew
                    holder.badgeView.setTextColor(palette.curfewBadgeText)
                    holder.badgeView.background = roundedRect(palette.curfewBadgeBg, palette.curfewBadgeStroke, (1 * d).toInt(), 999f)
                }
                BlockReason.DAILY_MINUTES_EXCEEDED, BlockReason.DAILY_SESSIONS_EXCEEDED -> {
                    holder.badgeView.text = s.badgeQuotaFull
                    holder.badgeView.setTextColor(palette.quotaBadgeText)
                    holder.badgeView.background = roundedRect(palette.quotaBadgeBg, palette.quotaBadgeStroke, (1 * d).toInt(), 999f)
                }
            }
        }

        if (config.showQuotaOnOverlay && statsText != null) {
            if (holder.statsView.text?.toString() != statsText) holder.statsView.text = statsText
            if (holder.statsView.visibility != View.VISIBLE) holder.statsView.visibility = View.VISIBLE
        } else {
            if (holder.statsView.visibility != View.GONE) holder.statsView.visibility = View.GONE
        }

        if (!config.timerEnabled) {
            holder.actionButton.visibility = View.GONE
            holder.actionCaption.visibility = View.GONE
            return
        }

        holder.actionButton.visibility = View.VISIBLE
        when (decision.reason) {
            BlockReason.READY_TO_BROWSE -> {
                holder.actionButton.text = s.overlayBrowseButton
                holder.actionButton.setTextColor(palette.primaryBtnText)
                holder.actionButton.background = roundedRect(palette.primaryBtnBg, Color.TRANSPARENT, 0, 28f * d)
                holder.actionButton.alpha = 1f
                val cdText = s.formatDuration(config.cooldownMinutes)
                holder.actionCaption.text = if (config.cooldownMinutes > 0) {
                    s.overlayBrowseCaptionWithCooldown(config.defaultSessionMinutes, cdText)
                } else {
                    s.overlayBrowseCaptionNoCooldown(config.defaultSessionMinutes)
                }
                holder.actionCaption.visibility = View.VISIBLE
            }
            BlockReason.COOLDOWN -> {
                holder.actionButton.text = s.overlayCooldownButton(TimeFormatter.formatCountdown(decision.cooldownRemainingMs))
                holder.actionButton.setTextColor(palette.mutedBtnText)
                holder.actionButton.background = roundedRect(palette.mutedBtnBg, palette.mutedBtnStroke, (1 * d).toInt(), 28f * d)
                holder.actionButton.alpha = 0.9f
                holder.actionCaption.text = s.overlayCooldownCaption
                holder.actionCaption.visibility = View.VISIBLE
            }
            BlockReason.CURFEW -> {
                holder.actionButton.text = s.overlayCurfewButton(decision.curfewWindowText ?: "")
                holder.actionButton.setTextColor(palette.curfewBtnText)
                holder.actionButton.background = roundedRect(palette.curfewBtnBg, palette.curfewBtnStroke, (1 * d).toInt(), 28f * d)
                holder.actionButton.alpha = 0.9f
                holder.actionCaption.text = s.overlayCurfewCaption
                holder.actionCaption.visibility = View.VISIBLE
            }
            BlockReason.DAILY_MINUTES_EXCEEDED -> {
                holder.actionButton.text = s.overlayDailyMinButton
                holder.actionButton.setTextColor(palette.quotaBtnText)
                holder.actionButton.background = roundedRect(palette.quotaBtnBg, palette.quotaBtnStroke, (1 * d).toInt(), 28f * d)
                holder.actionButton.alpha = 0.9f
                holder.actionCaption.text = s.overlayDailyMinCaption(TimeFormatter.formatClockMinute(config.dayResetHour * 60))
                holder.actionCaption.visibility = View.VISIBLE
            }
            BlockReason.DAILY_SESSIONS_EXCEEDED -> {
                holder.actionButton.text = s.overlayDailySessButton
                holder.actionButton.setTextColor(palette.quotaBtnText)
                holder.actionButton.background = roundedRect(palette.quotaBtnBg, palette.quotaBtnStroke, (1 * d).toInt(), 28f * d)
                holder.actionButton.alpha = 0.9f
                holder.actionCaption.text = s.overlayDailySessCaption(decision.dailySessionsUsed, decision.dailyMaxSessions)
                holder.actionCaption.visibility = View.VISIBLE
            }
            BlockReason.TIMER_DISABLED -> {
                holder.actionButton.visibility = View.GONE
                holder.actionCaption.visibility = View.GONE
            }
        }
    }

    private fun buildStatsCaption(config: ModuleConfig, decision: GateDecision.Block, s: AppStrings): String? {
        val parts = ArrayList<String>()
        if (decision.interceptedToday > 0) {
            parts.add(s.overlayStatIntercepted(decision.interceptedToday))
        }
        if (config.dailyLimitEnabled) {
            parts.add(s.overlayStatBrowsedOf(decision.dailyUsedMinutes, decision.dailyMaxMinutes))
        } else if (decision.dailyUsedMinutes > 0) {
            parts.add(s.overlayStatBrowsed(decision.dailyUsedMinutes))
        }
        return if (parts.isEmpty()) null else parts.joinToString("  |  ")
    }

    private fun startOverlayTicker(overlay: View) {
        val ticker = object : Runnable {
            override fun run() {
                if (!overlay.isAttachedToWindow) return
                val cfg = HostBridgeClient.config
                val decision = evaluateCurrentGate()
                if (decision is GateDecision.Block) {
                    val palette = resolvePalette(overlay.context, cfg)
                    refreshOverlayBindings(overlay, cfg, decision, palette)
                    val interval = if (decision.reason == BlockReason.COOLDOWN) 1000L else 5000L
                    overlay.postDelayed(this, interval)
                }
            }
        }
        overlay.postDelayed(ticker, 1000L)
    }

    private fun onActionPillClicked(view: View) {
        try {
            val cfg = HostBridgeClient.config
            val s = AppStrings.of(cfg.language)
            val decision = evaluateCurrentGate()
            if (decision !is GateDecision.Block) return
            when (decision.reason) {
                BlockReason.READY_TO_BROWSE -> showDurationPickerDialog(view.context, cfg, decision)
                BlockReason.COOLDOWN -> toast(view.context, s.toastCooldownWait(TimeFormatter.formatCountdown(decision.cooldownRemainingMs)))
                BlockReason.CURFEW -> toast(view.context, s.toastCurfewActive(decision.curfewWindowText ?: ""))
                BlockReason.DAILY_MINUTES_EXCEEDED -> toast(view.context, s.toastDailyMinFull)
                BlockReason.DAILY_SESSIONS_EXCEEDED -> toast(view.context, s.toastDailySessFull)
                BlockReason.TIMER_DISABLED -> {}
            }
        } catch (t: Throwable) {
            XLog.e("处理放风按钮点击异常", t)
        }
    }

    private fun showDurationPickerDialog(
        context: Context,
        config: ModuleConfig,
        decision: GateDecision.Block
    ) {
        val s = AppStrings.of(config.language)
        val act = findActivity(context) ?: run {
            toast(context, s.toastDialogFailed)
            return
        }
        val palette = resolvePalette(act, config)
        val d = act.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d

        val allowedMax = decision.allowedMaxMinutes.coerceAtLeast(1)
        val initialMinutes = config.defaultSessionMinutes.coerceIn(1, allowedMax)
        var selectedMinutes = initialMinutes
        var customMode = initialMinutes !in ModuleConfig.QUICK_DURATIONS_MIN

        val dialog = Dialog(act)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val card = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedRect(palette.dialogBg, palette.dialogStroke, dp(1), dpf(28f))
            setPadding(dp(22), dp(22), dp(22), dp(18))
        }

        card.addView(TextView(act).apply {
            text = s.pickerTitle
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(palette.title)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, wrapLp(bottomMargin = dp(6)))

        val cdLabel = if (config.cooldownMinutes > 0) s.formatDuration(config.cooldownMinutes) else null
        val remDaily = if (config.dailyLimitEnabled) allowedMax else null
        card.addView(TextView(act).apply {
            text = s.pickerSubtitle(cdLabel, remDaily)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(palette.quote)
            setLineSpacing(dpf(3f), 1f)
        }, wrapLp(bottomMargin = dp(18)))

        val chipRow = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val customContainer = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedRect(palette.inputBg, palette.inputStroke, dp(1), dpf(16f))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            visibility = if (customMode) View.VISIBLE else View.GONE
        }

        val customEdit = EditText(act).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(selectedMinutes.toString())
            setSelection(text.length)
            setTextColor(palette.title)
            setHintTextColor(palette.caption)
            hint = "1 - $allowedMax"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            gravity = Gravity.CENTER
            background = null
            minWidth = dp(64)
        }

        val chipViews = ArrayList<Pair<Int?, TextView>>()

        fun refreshChips() {
            for ((mins, tv) in chipViews) {
                val enabled = mins == null || mins <= allowedMax
                val isSelected = if (mins == null) customMode else (!customMode && selectedMinutes == mins)
                tv.isEnabled = enabled
                tv.alpha = if (enabled) 1f else 0.35f
                if (isSelected) {
                    tv.setTextColor(palette.chipSelectedText)
                    tv.background = roundedRect(palette.chipSelectedBg, palette.chipSelectedStroke, dp(1), dpf(14f))
                } else {
                    tv.setTextColor(palette.chipText)
                    tv.background = roundedRect(palette.chipBg, palette.chipStroke, dp(1), dpf(14f))
                }
            }
            customContainer.visibility = if (customMode) View.VISIBLE else View.GONE
        }

        val options: List<Pair<Int?, String>> =
            ModuleConfig.QUICK_DURATIONS_MIN.map { it to s.pickerQuickChip(it) } + (null to s.pickerCustomChip)

        options.forEachIndexed { idx, (mins, label) ->
            val chip = TextView(act).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                gravity = Gravity.CENTER
                minHeight = dp(40)
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener {
                    if (mins == null) {
                        customMode = true
                        customEdit.setText(selectedMinutes.toString())
                        customEdit.setSelection(customEdit.text.length)
                    } else if (mins <= allowedMax) {
                        customMode = false
                        selectedMinutes = mins
                    }
                    refreshChips()
                }
            }
            chipViews.add(mins to chip)
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx > 0) leftMargin = dp(8)
            }
            chipRow.addView(chip, lp)
        }
        card.addView(chipRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12)
        })

        fun makeStepper(label: String, delta: Int) = TextView(act).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(palette.title)
            gravity = Gravity.CENTER
            minWidth = dp(40)
            minHeight = dp(36)
            background = roundedRect(palette.stepperBg, Color.TRANSPARENT, 0, dpf(10f))
            setOnClickListener {
                val cur = customEdit.text?.toString()?.trim()?.toIntOrNull() ?: selectedMinutes
                val next = (cur + delta).coerceIn(1, allowedMax)
                selectedMinutes = next
                customEdit.setText(next.toString())
                customEdit.setSelection(customEdit.text.length)
            }
        }
        customContainer.addView(makeStepper("-", -1))
        customContainer.addView(customEdit, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        customContainer.addView(TextView(act).apply {
            text = s.pickerCustomUnit
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(palette.quote)
            setPadding(0, 0, dp(10), 0)
        })
        customContainer.addView(makeStepper("+", 1))

        card.addView(customContainer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(18)
        })
        refreshChips()

        val btnRow = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        val cancelBtn = TextView(act).apply {
            text = s.pickerCancel
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.quote)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { dialog.dismiss() }
        }
        val startBtn = TextView(act).apply {
            text = s.pickerStart
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.primaryBtnText)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = roundedRect(palette.primaryBtnBg, Color.TRANSPARENT, 0, dpf(20f))
            setPadding(dp(20), dp(10), dp(20), dp(10))
            setOnClickListener {
                val chosen = if (customMode) {
                    (customEdit.text?.toString()?.trim()?.toIntOrNull() ?: selectedMinutes).coerceIn(1, allowedMax)
                } else {
                    selectedMinutes.coerceIn(1, allowedMax)
                }
                dialog.dismiss()
                onStartBrowseRequested(chosen, act)
            }
        }
        btnRow.addView(cancelBtn, wrapLp(rightMargin = dp(8)))
        btnRow.addView(startBtn)
        card.addView(btnRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        dialog.setContentView(card)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(if (palette.isDark) 0.68f else 0.45f)
            val widthPx = (act.resources.displayMetrics.widthPixels * 0.88f).toInt()
            setLayout(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        try { dialog.show() } catch (t: Throwable) { XLog.e("显示放风选择弹窗失败", t) }
    }

    fun showOrUpdateFloatingPill(activity: Activity?, remainingMs: Long, isFinalCountdown: Boolean) {
        val act = activity ?: return
        if (act.isDestroyed || act.isFinishing) return
        val decor = (try { act.window?.decorView } catch (_: Throwable) { null }) as? ViewGroup ?: return
        try {
            val d = act.resources.displayMetrics.density
            val cfg = HostBridgeClient.config
            val s = AppStrings.of(cfg.language)
            var tv = floatingPill
            if (tv == null || tv.parent !== decor) {
                (tv?.parent as? ViewGroup)?.removeView(tv)
                tv = TextView(act).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    gravity = Gravity.CENTER
                    setPadding((d * 11).toInt(), (d * 5).toInt(), (d * 11).toInt(), (d * 5).toInt())
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { showEarlyEndDialog(act) }
                }
                val statusBarH = getStatusBarHeight(act, (d * 34).toInt())
                val lp = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END
                ).apply {
                    // 避开小红书顶部 Tab 栏与分类二级栏（9.56 实测约 88dp）
                    topMargin = statusBarH + (d * 88).toInt()
                    rightMargin = (d * 12).toInt()
                }
                decor.addView(tv, lp)
                floatingPill = tv
            }

            if (isFinalCountdown) {
                val sec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                tv.text = s.pillFinalCountdown(sec)
                tv.setTextColor(Color.parseColor("#FFF0F2"))
                tv.background = roundedRect(Color.parseColor("#E0C6283D"), Color.parseColor("#88FF8A9A"), (1 * d).toInt(), 16f * d)
            } else if (remainingMs <= ModuleConfig.LAST_MINUTE_PILL_SECONDS * 1000L) {
                val sec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                tv.text = s.pillLastMinute(sec)
                tv.setTextColor(Color.parseColor("#F1F5F9"))
                tv.background = roundedRect(Color.parseColor("#CC14181F"), Color.parseColor("#38FFFFFF"), (1 * d).toInt(), 16f * d)
            } else {
                tv.text = s.pillBrowsing(TimeFormatter.formatCountdown(remainingMs))
                tv.setTextColor(Color.parseColor("#F1F5F9"))
                tv.background = roundedRect(Color.parseColor("#CC14181F"), Color.parseColor("#38FFFFFF"), (1 * d).toInt(), 16f * d)
            }
            tv.bringToFront()
        } catch (_: Throwable) {}
    }

    fun removeFloatingPill() {
        try { floatingPill?.let { (it.parent as? ViewGroup)?.removeView(it) } } catch (_: Throwable) {}
        floatingPill = null
    }

    private fun showEarlyEndDialog(act: Activity) {
        if (act.isDestroyed || act.isFinishing) return
        val cfg = HostBridgeClient.config
        val s = AppStrings.of(cfg.language)
        val palette = resolvePalette(act, cfg)
        val d = act.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d

        val dialog = Dialog(act)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val card = LinearLayout(act).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedRect(palette.dialogBg, palette.dialogStroke, dp(1), dpf(24f))
            setPadding(dp(22), dp(20), dp(22), dp(16))
        }
        card.addView(TextView(act).apply {
            text = s.earlyEndDialogTitle
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTextColor(palette.title)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, wrapLp(bottomMargin = dp(8)))

        val cdText = s.formatDuration(cfg.cooldownMinutes)
        card.addView(TextView(act).apply {
            text = if (cfg.cooldownMinutes > 0) {
                s.earlyEndDialogBodyWithCooldown(cdText)
            } else {
                s.earlyEndDialogBodyNoCooldown
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(palette.quote)
        }, wrapLp(bottomMargin = dp(18)))

        val btnRow = LinearLayout(act).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        val keepBtn = TextView(act).apply {
            text = s.earlyEndKeepBrowsing
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.quote)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { dialog.dismiss() }
        }
        val stopBtn = TextView(act).apply {
            text = s.earlyEndLockNow
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.primaryBtnText)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = roundedRect(palette.primaryBtnBg, Color.TRANSPARENT, 0, dpf(20f))
            setPadding(dp(18), dp(10), dp(18), dp(10))
            setOnClickListener {
                dialog.dismiss()
                onEndBrowseEarlyRequested(act)
            }
        }
        btnRow.addView(keepBtn, wrapLp(rightMargin = dp(8)))
        btnRow.addView(stopBtn)
        card.addView(btnRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        dialog.setContentView(card)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(if (palette.isDark) 0.65f else 0.45f)
            setLayout((act.resources.displayMetrics.widthPixels * 0.82f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        try { dialog.show() } catch (_: Throwable) {}
    }

    private fun getStatusBarHeight(ctx: Context, fallbackPx: Int): Int = try {
        val resId = ctx.resources.getIdentifier("status_bar_height", "dimen", "android")
        if (resId > 0) ctx.resources.getDimensionPixelSize(resId) else fallbackPx
    } catch (_: Throwable) {
        fallbackPx
    }

    private fun findActivity(c: Context?): Activity? {
        var ctx = c
        var guard = 0
        while (guard < 12) {
            if (ctx is Activity) return ctx
            ctx = (ctx as? ContextWrapper)?.baseContext ?: break
            guard++
        }
        return null
    }

    private fun roundedRect(fillColor: Int, strokeColor: Int, strokePx: Int, radiusPx: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            if (strokePx > 0 && strokeColor != Color.TRANSPARENT) {
                setStroke(strokePx, strokeColor)
            }
        }

    private fun wrapLp(
        topMargin: Int = 0,
        bottomMargin: Int = 0,
        rightMargin: Int = 0
    ): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply {
        this.topMargin = topMargin
        this.bottomMargin = bottomMargin
        this.rightMargin = rightMargin
    }

    private fun toast(context: Context, msg: String) {
        try { Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() } catch (_: Throwable) {}
    }

    private data class OverlayHolder(
        val badgeView: TextView,
        val titleView: TextView,
        val quoteView: TextView,
        val statsView: TextView,
        val actionButton: TextView,
        val actionCaption: TextView,
        val footerView: TextView,
        val density: Float,
        val isDark: Boolean,
        var lastStateSig: String? = null,
        var lastBadgeReason: BlockReason? = null,
        var lastIsEnglish: Boolean? = null
    )

    companion object {
        private const val TAG_HOLDER = 0x5EED_FACE
    }
}
