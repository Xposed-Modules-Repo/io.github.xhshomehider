package io.github.xhshomehider.core.logic

/**
 * 纯 Kotlin 的小红书 Fragment 分类与安全白名单规则引擎。
 * 基于小红书 9.56.0 实机未混淆 Fragment 树设计，排除外壳容器避免遮挡顶部搜索栏与底栏。
 */
object XhsFeedMatcher {

    data class FeedRule(
        val keyword: String,
        val feedKey: String,
        val label: String,
        val isFollowFeed: Boolean = false
    )

    sealed interface MatchResult {
        data class Feed(val feedKey: String, val label: String, val isFollowFeed: Boolean = false) : MatchResult
        data object Excluded : MatchResult
        data object NonFeed : MatchResult
    }

    const val CATCHALL_KEY = "feed_catchall"
    const val HOME_BOTTOM_TAB_INDEX = 0
    const val STAGGERED_LM_KEYWORD = "StaggeredGrid"
    const val RECYCLERVIEW_KEYWORD = "RecyclerView"
    const val VIEWPAGER_KEYWORD = "ViewPager"

    /** 外壳容器禁止作为叶子 Feed 遮挡（否则会连顶部搜索栏与 Tab 栏一起盖住） */
    val CONTAINER_DENY_KEYWORDS = listOf(
        "indexhomefragment",
        "smoothexplorefragment",
        "homepage.container",
        "maincontainer",
        "homecontainer",
        "rootfragment",
        "dialog",
        "popup",
        "bottomsheet",
        "halfscreen",
        "sidebar"
    )

    /** 严格安全白名单：搜索、笔记详情、个人主页、私信消息、发布与设置绝不屏蔽 */
    val EXCLUDE_FRAGMENT_KEYWORDS = listOf(
        "search",
        "detail",
        "notedetail",
        "videodetail",
        "profile",
        "user",
        "mine",
        "message",
        "chat",
        "im.",
        "notice",
        "notification",
        "comment",
        "publish",
        "post",
        "shoot",
        "record",
        "album",
        "collect",
        "favorite",
        "setting",
        "login",
        "webview",
        "browser",
        "h5",
        "order",
        "cart"
    )

    /** 实机确认的小红书 9.56.0 首页叶子信息流规则 */
    val LEAF_FEED_RULES: List<FeedRule> = listOf(
        FeedRule("explorerecommend", "feed_explore", "发现推荐"),
        FeedRule("feedcategory", "feed_category", "分类频道"),
        FeedRule("homepage.followfeed", "feed_follow", "关注流", isFollowFeed = true),
        FeedRule("followfragment", "feed_follow", "关注流", isFollowFeed = true),
        FeedRule("livesquare", "feed_live", "直播广场"),
        FeedRule("livefeed", "feed_live", "直播广场"),
        FeedRule("redtv", "feed_redtv", "视频流"),
        FeedRule("homepage.nearby", "feed_nearby", "附近流"),
        FeedRule("nearbyfeed", "feed_nearby", "附近流"),
        FeedRule("explorefeed", "feed_explore", "发现流")
    )

    fun isContainerDenied(className: String): Boolean {
        val lower = className.lowercase()
        return CONTAINER_DENY_KEYWORDS.any { lower.contains(it) }
    }

    /**
     * 综合分类一个 Fragment：
     * 1. 外壳容器（如 IndexHomeFragment / SmoothExploreFragmentV2）直接返回 NonFeed，避免覆盖顶栏与重复处理；
     * 2. 安全白名单命中直接返回 Excluded（搜索、笔记详情、个人主页、消息等）；
     * 3. 精准匹配叶子 Feed 规则；若为关注流且 allowFollowTab=true，返回 Excluded 放行；
     * 4. 抗改版结构兜底：检测到瀑布流 RecyclerView 且最外层 ViewPager 选中首页 Tab(0)。
     */
    fun classify(
        fragmentClassName: String,
        allowFollowTab: Boolean = false,
        hasStaggeredGrid: Boolean = false,
        outerViewPagerCurrentItem: Int? = null
    ): MatchResult {
        val lower = fragmentClassName.lowercase()

        if (isContainerDenied(lower)) {
            return MatchResult.NonFeed
        }

        if (EXCLUDE_FRAGMENT_KEYWORDS.any { lower.contains(it) }) {
            return MatchResult.Excluded
        }

        LEAF_FEED_RULES.firstOrNull { lower.contains(it.keyword) }?.let { rule ->
            if (rule.isFollowFeed && allowFollowTab) {
                return MatchResult.Excluded
            }
            return MatchResult.Feed(rule.feedKey, rule.label, rule.isFollowFeed)
        }

        if (hasStaggeredGrid && outerViewPagerCurrentItem == HOME_BOTTOM_TAB_INDEX) {
            return MatchResult.Feed(CATCHALL_KEY, "首页瀑布流", isFollowFeed = false)
        }

        return MatchResult.NonFeed
    }
}
