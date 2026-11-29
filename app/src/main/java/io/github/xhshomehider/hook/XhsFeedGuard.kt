package io.github.xhshomehider.hook

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.LinearLayout
import android.widget.Toast
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import io.github.xhshomehider.XLog
import io.github.xhshomehider.core.i18n.AppStrings
import io.github.xhshomehider.core.logic.DisciplineEngine
import io.github.xhshomehider.core.logic.XhsFeedMatcher
import io.github.xhshomehider.core.model.FloatingPillMode
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

/**
 * 小红书首页信息流守卫：
 * - 精准挂载小红书 9.56.0 叶子 Feed Fragment，避开 IndexHomeFragment / SmoothExploreFragmentV2 外壳；
 * - 实时响应总开关、放行关注页（allowFollowTab）、放风倒计时、主页一键提前结束与深浅主题切换；
 * - 拦截时隐藏瀑布流 RecyclerView 并挂载自适应遮罩，放风/关闭时立即恢复可见（零重启生效）。
 */
class XhsFeedGuard(
    private val audioSilencer: XhsAudioSilencer,
    private val bottomBarGuard: XhsBottomBarGuard
) {

    private val feedRoots = Collections.newSetFromMap(WeakHashMap<ViewGroup, Boolean>())
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val reminderCallbacks = ArrayList<Runnable>()
    @Volatile private var currentActivityRef: WeakReference<Activity>? = null
    @Volatile private var scheduledForBrowseUntil = 0L

    private val overlayRenderer: XhsOverlayRenderer by lazy {
        XhsOverlayRenderer(
            evaluateCurrentGate = { evaluateNow() },
            onStartBrowseRequested = { minutes, ctx -> startBrowseSession(minutes, ctx) },
            onEndBrowseEarlyRequested = { ctx -> endBrowseEarly(ctx) }
        )
    }

    private val reblackRunnable = Runnable { settleAndRelock(endedEarly = false) }

    private val pillTickerRunnable = object : Runnable {
        override fun run() {
            val nowWall = System.currentTimeMillis()
            val nowMono = SystemClock.elapsedRealtime()
            val left = DisciplineEngine.browseRemainingMs(HostBridgeClient.timerSnapshot, nowWall, nowMono)
            if (left <= 0L) {
                settleAndRelock(endedEarly = false)
                return
            }
            val cfg = HostBridgeClient.config
            val inLastMinute = left <= ModuleConfig.LAST_MINUTE_PILL_SECONDS * 1000L
            val inFinalWarning = left <= ModuleConfig.FINAL_WARNING_SECONDS * 1000L
            val shouldShowPill = when (cfg.floatingPillMode) {
                FloatingPillMode.ALWAYS -> true
                FloatingPillMode.LAST_MINUTE -> inLastMinute
                FloatingPillMode.OFF -> false
            }
            if (shouldShowPill) {
                overlayRenderer.showOrUpdateFloatingPill(
                    activity = currentActivityRef?.get(),
                    remainingMs = left,
                    isFinalCountdown = inFinalWarning
                )
            } else {
                overlayRenderer.removeFloatingPill()
            }
            val nextDelay = if (shouldShowPill || left <= (ModuleConfig.LAST_MINUTE_PILL_SECONDS + 5) * 1000L) 1000L else 5000L
            mainHandler.postDelayed(this, nextDelay)
        }
    }

    fun install(classLoader: ClassLoader) {
        for (clazzName in HookAnchors.FRAGMENT_BASE_CLASSES) {
            val fragClass = XposedHelpers.findClassIfExists(clazzName, classLoader) ?: continue
            for (method in HookAnchors.FRAGMENT_LIFECYCLE_METHODS) {
                val mName = method
                try {
                    XposedBridge.hookAllMethods(fragClass, method, object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            try {
                                onFragmentLifecycle(param.thisObject, mName)
                            } catch (t: Throwable) {
                                XLog.e("Fragment 回调异常（已忽略）", t)
                            }
                        }
                    })
                    XLog.i("已挂 Fragment Hook: $clazzName#$method")
                } catch (t: Throwable) {
                    XLog.e("挂载 $clazzName#$method 失败", t)
                }
            }
        }
    }

    private fun onFragmentLifecycle(fragment: Any?, method: String) {
        if (fragment == null) return
        val root = (try {
            XposedHelpers.callMethod(fragment, "getView") as? View
        } catch (_: Throwable) {
            null
        }) as? ViewGroup ?: return

        HostBridgeClient.attachContext(root.context)
        val configChanged = HostBridgeClient.refreshConfigIfNeeded()
        settleIfExpiredUnsettled()
        applyForceLockIfRequested()

        val isResume = method == "onResume"
        try {
            (XposedHelpers.callMethod(fragment, "getActivity") as? Activity)?.let {
                currentActivityRef = WeakReference(it)
                if (isResume || configChanged) {
                    bottomBarGuard.syncForActivity(it)
                }
            }
        } catch (_: Throwable) {}

        if (configChanged) {
            refreshAllTrackedRoots()
            bottomBarGuard.syncTracked()
        }

        val config = HostBridgeClient.config
        val fragName = fragment.javaClass.name

        // 先按名称做精准分类；若未命中再做结构兜底检查
        val initialMatch = XhsFeedMatcher.classify(
            fragmentClassName = fragName,
            allowFollowTab = false, // 记录时保留原始类型以便热切换 allowFollowTab
            hasStaggeredGrid = false,
            outerViewPagerCurrentItem = null
        )

        var outerVpIndex: Int? = null
        val match = if (initialMatch is XhsFeedMatcher.MatchResult.NonFeed && !XhsFeedMatcher.isContainerDenied(fragName)) {
            val staggered = ArrayList<View>()
            collectStaggeredRecyclers(root, 0, staggered)
            if (staggered.isNotEmpty()) {
                outerVpIndex = outerViewPagerCurrentItem(staggered.first())
                XhsFeedMatcher.classify(
                    fragmentClassName = fragName,
                    allowFollowTab = false,
                    hasStaggeredGrid = true,
                    outerViewPagerCurrentItem = outerVpIndex
                )
            } else {
                initialMatch
            }
        } else {
            initialMatch
        }

        DiagnosticCollector.maybeDump(root, fragName, method, match, outerVpIndex)

        when (match) {
            is XhsFeedMatcher.MatchResult.Excluded -> {
                if (isResume) audioSilencer.setMuted(false, force = true)
                return
            }
            is XhsFeedMatcher.MatchResult.NonFeed -> return
            is XhsFeedMatcher.MatchResult.Feed -> {
                try {
                    root.setTag(HookAnchors.KEY_FEED_KEY, match.feedKey)
                    root.setTag(HookAnchors.KEY_IS_FOLLOW_FEED, match.isFollowFeed)
                } catch (_: Throwable) {}
                attachKeeper(root)
                applyDecisionToRoot(
                    root = root,
                    isFollowFeed = match.isFollowFeed,
                    isForegroundEvent = isResume,
                    feedLabel = match.label,
                    fragName = fragName
                )
            }
        }
    }

    private fun applyDecisionToRoot(
        root: ViewGroup,
        isFollowFeed: Boolean,
        isForegroundEvent: Boolean,
        feedLabel: String? = null,
        fragName: String? = null
    ) {
        val config = HostBridgeClient.config
        if (!config.masterEnabled || (isFollowFeed && config.allowFollowTab)) {
            if (isForegroundEvent) audioSilencer.setMuted(false)
            overlayRenderer.removeOverlay(root)
            setFeedRecyclersVisible(root, visible = true)
            if (!config.masterEnabled) overlayRenderer.removeFloatingPill()
            return
        }

        val decision = evaluateNow()
        when (decision) {
            is GateDecision.Allow -> {
                if (isForegroundEvent) audioSilencer.setMuted(false)
                overlayRenderer.removeOverlay(root)
                setFeedRecyclersVisible(root, visible = true)
                if (decision.isFromTimer) {
                    ensureBrowseTimersScheduled()
                } else {
                    overlayRenderer.removeFloatingPill()
                }
            }
            is GateDecision.Block -> {
                overlayRenderer.removeFloatingPill()
                if (isForegroundEvent) {
                    audioSilencer.setMuted(config.mutePlayer)
                }
                setFeedRecyclersVisible(root, visible = false)
                overlayRenderer.ensureOverlay(root, config, decision)
                if (isForegroundEvent) {
                    HostBridgeClient.reportInterceptIfDue()
                    if (config.diagnosticEnabled && feedLabel != null) {
                        XLog.i("已屏蔽 feed=$feedLabel reason=${decision.reason} frag=$fragName")
                    }
                }
            }
        }
    }

    private fun evaluateNow(): GateDecision {
        val nowWall = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime()
        val minuteOfDay = DisciplineEngine.currentMinuteOfDay(nowWall)
        return DisciplineEngine.evaluateGate(
            rawConfig = HostBridgeClient.config,
            snapshot = HostBridgeClient.timerSnapshot,
            todayUsage = HostBridgeClient.todayUsage,
            nowWallMs = nowWall,
            nowElapsedMs = nowMono,
            minuteOfDay = minuteOfDay
        )
    }

    private fun settleIfExpiredUnsettled() {
        val snap = HostBridgeClient.timerSnapshot
        if (snap.settled || snap.browseUntilWallMs <= 0L) return
        val nowWall = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime()
        if (DisciplineEngine.browseRemainingMs(snap, nowWall, nowMono) <= 0L) {
            val result = DisciplineEngine.settleSession(
                rawConfig = HostBridgeClient.config,
                snapshot = snap,
                nowWallMs = nowWall,
                nowElapsedMs = nowMono,
                endedEarly = false
            )
            HostBridgeClient.saveTimerOnSessionSettle(
                snapshot = result.updatedSnapshot,
                startedAtMs = snap.sessionStartedWallMs,
                plannedMinutes = snap.plannedMinutes,
                actualMinutes = result.actualMinutes,
                endedEarly = false
            )
        }
    }

    private fun applyForceLockIfRequested() {
        val snap = HostBridgeClient.timerSnapshot
        val reqAt = HostBridgeClient.config.forceLockRequestedAtMs
        if (!snap.settled && snap.sessionStartedWallMs > 0L && reqAt > snap.sessionStartedWallMs) {
            settleAndRelock(endedEarly = true)
            XLog.i("收到模块主页提前结束信号，已立即恢复遮罩")
        }
    }

    private fun startBrowseSession(requestedMinutes: Int, context: Context) {
        val cfg = HostBridgeClient.config
        val nowWall = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime()
        val (snapshot, granted) = DisciplineEngine.startSession(
            rawConfig = cfg,
            requestedMinutes = requestedMinutes,
            todayUsage = HostBridgeClient.todayUsage,
            nowWallMs = nowWall,
            nowElapsedMs = nowMono
        )
        HostBridgeClient.saveTimerOnSessionStart(snapshot)
        audioSilencer.setMuted(false, force = true)

        for (r in snapshotRoots()) {
            overlayRenderer.removeOverlay(r)
            setFeedRecyclersVisible(r, visible = true)
        }

        scheduledForBrowseUntil = 0L
        ensureBrowseTimersScheduled()
        val s = AppStrings.of(cfg.language)
        val cdText = s.formatDuration(cfg.cooldownMinutes)
        val msg = if (cfg.cooldownMinutes > 0) {
            s.toastBrowseStartWithCooldown(granted, cdText)
        } else {
            s.toastBrowseStartNoCooldown(granted)
        }
        toast(context, msg)
        XLog.i("放风开始: $granted 分钟，冷静期 ${cfg.cooldownMinutes} 分钟")
    }

    private fun endBrowseEarly(context: Context) {
        settleAndRelock(endedEarly = true)
        toast(context, AppStrings.of(HostBridgeClient.config.language).toastBrowseEndedEarly)
        XLog.i("用户提前结束放风")
    }

    private fun settleAndRelock(endedEarly: Boolean) {
        cancelScheduledTimers()
        overlayRenderer.removeFloatingPill()

        val snap = HostBridgeClient.timerSnapshot
        if (!snap.settled && snap.browseUntilWallMs > 0L) {
            val nowWall = System.currentTimeMillis()
            val nowMono = SystemClock.elapsedRealtime()
            val settlement = DisciplineEngine.settleSession(
                rawConfig = HostBridgeClient.config,
                snapshot = snap,
                nowWallMs = nowWall,
                nowElapsedMs = nowMono,
                endedEarly = endedEarly
            )
            HostBridgeClient.saveTimerOnSessionSettle(
                snapshot = settlement.updatedSnapshot,
                startedAtMs = snap.sessionStartedWallMs,
                plannedMinutes = snap.plannedMinutes,
                actualMinutes = settlement.actualMinutes,
                endedEarly = endedEarly
            )
        }

        refreshAllTrackedRoots(forceMuteCheck = true)
    }

    private fun refreshAllTrackedRoots(forceMuteCheck: Boolean = false) {
        val cfg = HostBridgeClient.config
        if (cfg.permanentBlockMode) {
            cancelScheduledTimers()
            overlayRenderer.removeFloatingPill()
        }
        val decision = evaluateNow()
        for (r in snapshotRoots()) {
            try {
                val isFollow = (r.getTag(HookAnchors.KEY_IS_FOLLOW_FEED) as? Boolean) == true
                val allowThisRoot = !cfg.masterEnabled || (isFollow && cfg.allowFollowTab) || decision is GateDecision.Allow
                if (allowThisRoot) {
                    overlayRenderer.removeOverlay(r)
                    setFeedRecyclersVisible(r, visible = true)
                } else if (decision is GateDecision.Block) {
                    setFeedRecyclersVisible(r, visible = false)
                    overlayRenderer.ensureOverlay(r, cfg, decision)
                    if ((forceMuteCheck || r.hasWindowFocus()) && cfg.mutePlayer) {
                        audioSilencer.setMuted(true, force = forceMuteCheck)
                    }
                }
            } catch (_: Throwable) {}
        }
        if (!cfg.masterEnabled || decision is GateDecision.Allow) {
            audioSilencer.setMuted(false)
        }
    }

    private fun ensureBrowseTimersScheduled() {
        val snap = HostBridgeClient.timerSnapshot
        val bu = snap.browseUntilWallMs
        if (bu <= 0L || scheduledForBrowseUntil == bu) return
        scheduledForBrowseUntil = bu

        val nowWall = System.currentTimeMillis()
        val nowMono = SystemClock.elapsedRealtime()
        val leftMs = DisciplineEngine.browseRemainingMs(snap, nowWall, nowMono)
        if (leftMs <= 0L) {
            settleAndRelock(endedEarly = false)
            return
        }

        cancelScheduledTimers()
        scheduledForBrowseUntil = bu
        try {
            mainHandler.postDelayed(reblackRunnable, leftMs)
            val cfg = HostBridgeClient.config
            if (cfg.remindEnabled) {
                for (m in ModuleConfig.REMINDER_MINUTES) {
                    val delay = leftMs - m * 60_000L
                    if (delay > 10_000L) {
                        val cb = Runnable {
                            val s = AppStrings.of(HostBridgeClient.config.language)
                            toastCurrent(s.toastBrowseRemainingMin(m))
                        }
                        reminderCallbacks.add(cb)
                        mainHandler.postDelayed(cb, delay)
                    }
                }
            }
            mainHandler.post(pillTickerRunnable)
        } catch (_: Throwable) {}
    }

    private fun cancelScheduledTimers() {
        scheduledForBrowseUntil = 0L
        try {
            mainHandler.removeCallbacks(reblackRunnable)
            mainHandler.removeCallbacks(pillTickerRunnable)
            for (cb in reminderCallbacks) mainHandler.removeCallbacks(cb)
            reminderCallbacks.clear()
        } catch (_: Throwable) {}
    }

    private fun attachKeeper(root: ViewGroup) {
        try { synchronized(feedRoots) { feedRoots.add(root) } } catch (_: Throwable) {}
        try {
            if (root.getTag(HookAnchors.KEY_KEEPER) != null) return
            val vto = root.viewTreeObserver ?: return
            val listener = ViewTreeObserver.OnGlobalLayoutListener {
                try {
                    val cfg = HostBridgeClient.config
                    val isFollow = (root.getTag(HookAnchors.KEY_IS_FOLLOW_FEED) as? Boolean) == true
                    if (!cfg.masterEnabled || (isFollow && cfg.allowFollowTab)) {
                        overlayRenderer.removeOverlay(root)
                        setFeedRecyclersVisible(root, visible = true)
                        return@OnGlobalLayoutListener
                    }
                    val decision = evaluateNow()
                    when (decision) {
                        is GateDecision.Block -> {
                            setFeedRecyclersVisible(root, visible = false)
                            overlayRenderer.ensureOverlay(root, cfg, decision)
                            if (root.hasWindowFocus()) {
                                audioSilencer.setMuted(cfg.mutePlayer)
                            }
                        }
                        is GateDecision.Allow -> {
                            audioSilencer.setMuted(false)
                            overlayRenderer.removeOverlay(root)
                            setFeedRecyclersVisible(root, visible = true)
                            if (decision.isFromTimer) ensureBrowseTimersScheduled()
                        }
                    }
                } catch (_: Throwable) {}
            }
            vto.addOnGlobalLayoutListener(listener)
            root.setTag(HookAnchors.KEY_KEEPER, listener)
        } catch (t: Throwable) {
            XLog.e("挂载 O(1) keeper 失败", t)
        }
    }

    private fun setFeedRecyclersVisible(root: ViewGroup, visible: Boolean) {
        val hideMode = if (root is LinearLayout) View.GONE else View.INVISIBLE
        val targetVis = if (visible) View.VISIBLE else hideMode
        forEachRecycler(root, 0) { rv ->
            if (rv.visibility != targetVis) {
                rv.visibility = targetVis
            }
        }
    }

    private fun forEachRecycler(v: View, depth: Int, action: (View) -> Unit) {
        if (depth > HookAnchors.MAX_TREE_DEPTH) return
        if (v.tag == HookAnchors.OVERLAY_TAG) return
        if (v.javaClass.name.contains(XhsFeedMatcher.RECYCLERVIEW_KEYWORD)) {
            action(v)
            return
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val c = try { v.getChildAt(i) } catch (_: Throwable) { null } ?: continue
                forEachRecycler(c, depth + 1, action)
            }
        }
    }

    private fun collectStaggeredRecyclers(v: View, depth: Int, out: MutableList<View>) {
        if (depth > HookAnchors.MAX_TREE_DEPTH) return
        if (v.tag == HookAnchors.OVERLAY_TAG) return
        try {
            if (v.javaClass.name.contains(XhsFeedMatcher.RECYCLERVIEW_KEYWORD)) {
                val lm = XposedHelpers.callMethod(v, "getLayoutManager")
                if (lm != null && lm.javaClass.name.contains(XhsFeedMatcher.STAGGERED_LM_KEYWORD)) {
                    out.add(v)
                    return
                }
            }
        } catch (_: Throwable) {}
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val c = try { v.getChildAt(i) } catch (_: Throwable) { null } ?: continue
                collectStaggeredRecyclers(c, depth + 1, out)
            }
        }
    }

    private fun outerViewPagerCurrentItem(v: View): Int? {
        var outerCur: Int? = null
        var p = v.parent
        var guard = 0
        while (p != null && guard < HookAnchors.MAX_TREE_DEPTH) {
            guard++
            val cn = p.javaClass.name
            if (cn.contains(XhsFeedMatcher.VIEWPAGER_KEYWORD)) {
                val cur = try { XposedHelpers.callMethod(p, "getCurrentItem") as? Int } catch (_: Throwable) { null }
                if (cur != null) outerCur = cur
            }
            p = try { (p as? View)?.parent } catch (_: Throwable) { null }
        }
        return outerCur
    }

    private fun snapshotRoots(): List<ViewGroup> = try {
        synchronized(feedRoots) { feedRoots.toList() }
    } catch (_: Throwable) {
        emptyList()
    }

    private fun toastCurrent(msg: String) {
        val ctx = currentActivityRef?.get() ?: HostBridgeClient.appContext ?: return
        toast(ctx, msg)
    }

    private fun toast(context: Context, msg: String) {
        try { Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() } catch (_: Throwable) {}
    }
}
