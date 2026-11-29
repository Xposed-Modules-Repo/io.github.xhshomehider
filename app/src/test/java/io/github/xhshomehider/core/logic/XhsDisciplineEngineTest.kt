package io.github.xhshomehider.core.logic

import io.github.xhshomehider.core.i18n.AppStrings
import io.github.xhshomehider.core.model.AppLanguage
import io.github.xhshomehider.core.model.BlockReason
import io.github.xhshomehider.core.model.DailyUsageRecord
import io.github.xhshomehider.core.model.FloatingPillMode
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.TimerSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class XhsDisciplineEngineTest {

    private val defaultConfig = ModuleConfig()

    @Test
    fun defaultsMatchFinalizedDecisions() {
        assertEquals(15, defaultConfig.defaultSessionMinutes)
        assertEquals(30, defaultConfig.maxSessionMinutes)
        assertEquals(120, defaultConfig.cooldownMinutes)
        assertFalse(defaultConfig.showHint)
        assertFalse(defaultConfig.allowFollowTab)
        assertTrue(defaultConfig.adaptiveOverlayTheme)
        assertFalse(defaultConfig.hideMarketTab)
        assertFalse(defaultConfig.hidePostButton)
        assertFalse(defaultConfig.hideMessagesTab)
        assertFalse(defaultConfig.permanentBlockMode)
        assertEquals(FloatingPillMode.LAST_MINUTE, defaultConfig.floatingPillMode)
        assertEquals(AppLanguage.SYSTEM, defaultConfig.language)
        assertFalse(defaultConfig.dailyLimitEnabled)
        assertFalse(defaultConfig.curfewEnabled)
        assertEquals(listOf(5, 10, 15), ModuleConfig.QUICK_DURATIONS_MIN)
    }

    @Test
    fun startSessionGrants15MinAnd2HourCooldownByDefault() {
        val nowWall = 1_700_000_000_000L
        val nowMono = 500_000L
        val today = DailyUsageRecord("2026-11-29")

        val (snap, granted) = DisciplineEngine.startSession(defaultConfig, 15, today, nowWall, nowMono)
        assertEquals(15, granted)
        assertEquals(nowWall + 15 * 60_000L, snap.browseUntilWallMs)
        assertEquals(nowWall + 135 * 60_000L, snap.cooldownUntilWallMs)

        val during = DisciplineEngine.evaluateGate(
            defaultConfig, snap, today,
            nowWallMs = nowWall + 5 * 60_000L,
            nowElapsedMs = nowMono + 5 * 60_000L,
            minuteOfDay = 12 * 60
        )
        assertTrue(during is GateDecision.Allow)
        assertEquals(10 * 60_000L, (during as GateDecision.Allow).browseRemainingMs)

        val inCooldown = DisciplineEngine.evaluateGate(
            defaultConfig, snap, today,
            nowWallMs = nowWall + 15 * 60_000L + 1000L,
            nowElapsedMs = nowMono + 15 * 60_000L + 1000L,
            minuteOfDay = 12 * 60 + 15
        )
        assertTrue(inCooldown is GateDecision.Block)
        assertEquals(BlockReason.COOLDOWN, (inCooldown as GateDecision.Block).reason)
    }

    @Test
    fun earlyEndLocksImmediatelyAndStartsFullCooldown() {
        val nowWall = 1_700_000_000_000L
        val nowMono = 100_000L
        val today = DailyUsageRecord("2026-11-29")

        val (snap, _) = DisciplineEngine.startSession(defaultConfig, 15, today, nowWall, nowMono)
        val stopWall = nowWall + 4 * 60_000L
        val stopMono = nowMono + 4 * 60_000L

        val settlement = DisciplineEngine.settleSession(defaultConfig, snap, stopWall, stopMono, endedEarly = true)
        assertTrue(settlement.endedEarly)
        assertEquals(4, settlement.actualMinutes)
        assertEquals(stopWall + 120 * 60_000L, settlement.updatedSnapshot.cooldownUntilWallMs)
    }

    @Test
    fun overnightCurfewAndDailyLimitsWorkWhenEnabled() {
        val curfewCfg = defaultConfig.copy(curfewEnabled = true, curfewStartMinute = 23 * 60, curfewEndMinute = 7 * 60)
        val curfewDecision = DisciplineEngine.evaluateGate(
            curfewCfg, TimerSnapshot(), DailyUsageRecord("2026-11-29"),
            nowWallMs = 1_700_000_000_000L, nowElapsedMs = 1000L, minuteOfDay = 1 * 60
        ) as GateDecision.Block
        assertEquals(BlockReason.CURFEW, curfewDecision.reason)

        val limitCfg = defaultConfig.copy(dailyLimitEnabled = true, dailyMaxMinutes = 25, dailyMaxSessions = 2)
        val usageFull = DailyUsageRecord("2026-11-29", sessionsCount = 2, browsedMinutes = 20)
        val limitDecision = DisciplineEngine.evaluateGate(
            limitCfg, TimerSnapshot(), usageFull, 1000L, 1000L, 12 * 60
        ) as GateDecision.Block
        assertEquals(BlockReason.DAILY_SESSIONS_EXCEEDED, limitDecision.reason)
    }

    @Test
    fun dayResetHourAndStreakCountActiveDaysOnly() {
        val tz = TimeZone.getTimeZone("Asia/Shanghai")
        val cal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 29, 2, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertEquals("2026-11-28", DisciplineEngine.computeDayKey(cal.timeInMillis, 4, tz))

        val records = listOf(
            DailyUsageRecord("2026-11-29", interceptedCount = 3),
            DailyUsageRecord("2026-11-28"),
            DailyUsageRecord("2026-11-27")
        )
        assertEquals(1, DisciplineEngine.computeStreakDays(records, defaultConfig))
    }

    @Test
    fun xhsFeedMatcherClassifiesReal956FragmentsAndProtectsSafeScreens() {
        // Containers must NEVER be overlaid directly
        assertEquals(
            XhsFeedMatcher.MatchResult.NonFeed,
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.container.home.IndexHomeFragment")
        )
        assertEquals(
            XhsFeedMatcher.MatchResult.NonFeed,
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.explorefeed.smoothexplore.SmoothExploreFragmentV2")
        )

        // Real 9.56.0 leaf feeds
        assertEquals(
            XhsFeedMatcher.MatchResult.Feed("feed_explore", "发现推荐", false),
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.explorefeed.mainfeed.ExploreRecommendFragment")
        )
        assertEquals(
            XhsFeedMatcher.MatchResult.Feed("feed_category", "分类频道", false),
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.explorefeed.category.page.FeedCategoryFragment")
        )
        assertEquals(
            XhsFeedMatcher.MatchResult.Feed("feed_live", "直播广场", false),
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.livesquare.LiveSquareFragment")
        )
        assertEquals(
            XhsFeedMatcher.MatchResult.Feed("feed_redtv", "视频流", false),
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.redtv.page.RedTvFragment")
        )

        // Follow tab respects allowFollowTab toggle
        assertEquals(
            XhsFeedMatcher.MatchResult.Feed("feed_follow", "关注流", true),
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.followfeed.FollowFragment", allowFollowTab = false)
        )
        assertEquals(
            XhsFeedMatcher.MatchResult.Excluded,
            XhsFeedMatcher.classify("com.xingin.xhs.homepage.followfeed.FollowFragment", allowFollowTab = true)
        )

        // Safe screens must NEVER be blocked
        assertEquals(
            XhsFeedMatcher.MatchResult.Excluded,
            XhsFeedMatcher.classify("com.xingin.xhs.search.SearchResultFragment", hasStaggeredGrid = true, outerViewPagerCurrentItem = 0)
        )
        assertEquals(
            XhsFeedMatcher.MatchResult.Excluded,
            XhsFeedMatcher.classify("com.xingin.xhs.profile.UserProfileFragment", hasStaggeredGrid = true, outerViewPagerCurrentItem = 4)
        )
        assertEquals(
            XhsFeedMatcher.MatchResult.Excluded,
            XhsFeedMatcher.classify("com.xingin.xhs.notedetail.NoteDetailFragment")
        )
    }

    @Test
    fun bilingualStringsAndDurationFormattingWork() {
        val zh = AppStrings.of(AppLanguage.ZH)
        val en = AppStrings.of(AppLanguage.EN)
        assertFalse(AppLanguage.SYSTEM.resolveIsEnglish(Locale.SIMPLIFIED_CHINESE))
        assertTrue(AppLanguage.SYSTEM.resolveIsEnglish(Locale.US))
        assertEquals("2 小时", zh.formatDuration(120))
        assertEquals("2h", en.formatDuration(120))
        assertEquals("What did you open Xiaohongshu to search for?", en.resolveQuote(ModuleConfig.DEFAULT_QUOTE))
    }

    @Test
    fun bottomBarMatcherClassifiesReal956TabsAndNeverHidesHomeOrMe() {
        assertTrue(XhsBottomBarMatcher.isBottomBarContainer("com.xingin.xhs.homepage.tabbar.TabBarView"))
        assertFalse(XhsBottomBarMatcher.isBottomBarContainer("android.widget.LinearLayout"))

        assertEquals(BottomTabKind.HOME, XhsBottomBarMatcher.classifyTab("index_home", "Home", "Home"))
        assertEquals(BottomTabKind.MARKET, XhsBottomBarMatcher.classifyTab("index_store", "Market", "Market"))
        assertEquals(BottomTabKind.POST, XhsBottomBarMatcher.classifyTab("index_post", "release", null))
        assertEquals(BottomTabKind.MESSAGES, XhsBottomBarMatcher.classifyTab("index_message", "Messages，99+Unread Messages", "Messages"))
        assertEquals(BottomTabKind.ME, XhsBottomBarMatcher.classifyTab("index_me", "Me", "Me"))

        // Fallback matching when resource IDs change in future versions
        assertEquals(BottomTabKind.MARKET, XhsBottomBarMatcher.classifyTab(null, "市集", "市集"))
        assertEquals(BottomTabKind.POST, XhsBottomBarMatcher.classifyTab(null, "发布", null))
        assertEquals(BottomTabKind.MESSAGES, XhsBottomBarMatcher.classifyTab(null, "消息", "消息"))

        // Toggle evaluation & master pause override
        val allHiddenCfg = defaultConfig.copy(hideMarketTab = true, hidePostButton = true, hideMessagesTab = true)
        assertTrue(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.MARKET, allHiddenCfg))
        assertTrue(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.POST, allHiddenCfg))
        assertTrue(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.MESSAGES, allHiddenCfg))
        assertFalse(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.HOME, allHiddenCfg))
        assertFalse(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.ME, allHiddenCfg))

        val pausedCfg = allHiddenCfg.copy(masterEnabled = false)
        assertFalse(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.MARKET, pausedCfg))
        assertFalse(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.POST, pausedCfg))
        assertFalse(XhsBottomBarMatcher.shouldHideTab(BottomTabKind.MESSAGES, pausedCfg))
    }

    @Test
    fun permanentBlockModeIsOffByDefaultAndOverridesActiveBreakImmediately() {
        assertFalse(defaultConfig.permanentBlockMode)

        val nowWall = 1_700_000_000_000L
        val nowMono = 500_000L
        val today = DailyUsageRecord("2026-11-29")
        val (activeSnap, _) = DisciplineEngine.startSession(defaultConfig, 15, today, nowWall, nowMono)

        // Turning on Permanent Block Mode immediately overrides an in-progress break
        val permCfg = defaultConfig.copy(timerEnabled = false)
        assertTrue(permCfg.permanentBlockMode)
        val decision = DisciplineEngine.evaluateGate(
            permCfg, activeSnap, today,
            nowWallMs = nowWall + 2 * 60_000L,
            nowElapsedMs = nowMono + 2 * 60_000L,
            minuteOfDay = 12 * 60
        ) as GateDecision.Block
        assertEquals(BlockReason.TIMER_DISABLED, decision.reason)
        assertFalse(decision.canStartBrowse)
    }
}
