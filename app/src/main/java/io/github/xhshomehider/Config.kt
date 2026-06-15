package io.github.xhshomehider

/**
 * ============================================================================
 *  集中配置区 —— 小红书更新 / 改版导致失效时，几乎只需要改这个文件。
 * ============================================================================
 *
 * 为什么要这样设计？
 *   小红书（com.xingin.xhs）开了代码混淆（R8/ProGuard），类名、方法名每个版本都会变，
 *   像 a.b.c.d 这种。但是有两类东西通常不会被混淆，可作为稳定的“锚点”：
 *     1) 资源 id 的名字（res id name），它保存在 resources.arsc，混淆默认不改名；
 *     2) androidx 框架类（如 androidx.fragment.app.Fragment）及其生命周期方法名，
 *        因为 androidx 自带 keep 规则，通常保留。
 *
 *   因此本模块优先用“资源 id 名字”来定位首页 feed 列表，最稳；类名只作辅助过滤。
 */
object Config {

    /** 目标包名：只有它才会触发 Hook，其余 App 一律不碰 */
    const val TARGET_PACKAGE = "com.xingin.xhs"

    // ---------- 开关用的 SharedPreferences ----------
    const val PREFS_NAME = "xhs_home_hider_prefs"
    const val KEY_ENABLED = "hide_home_enabled"
    const val DEFAULT_ENABLED = true

    /** logcat 日志 TAG（仅写 logcat，绝不写文件、绝不联网） */
    const val LOG_TAG = "XHSHomeHider"

    // ========================================================================
    //  ★★★ 主策略：结构化识别（不依赖被混淆的类名/资源名，抗更新）★★★
    //
    //  实测小红书（9.31.x）对“资源名”也做了混淆（id 全是 0_resource_name_obfuscated），
    //  所以无法靠资源 id 名定位。但有两个东西很稳定、不会被混淆：
    //    1) androidx 的 RecyclerView / StaggeredGridLayoutManager（瀑布流）类名；
    //    2) androidx 的 ViewPager / ViewPager2 类名 + getCurrentItem()。
    //
    //  首页推荐 = “瀑布流 RecyclerView（StaggeredGridLayoutManager）”，
    //  且它最外层的 ViewPager 祖先 currentItem == 0（底部“首页”Tab 选中）。
    //  “我”的个人主页虽然也是瀑布流，但其最外层 ViewPager 祖先 currentItem == 4，
    //  因此用这个判据可以只隐藏首页、不误伤个人主页/消息/购物。
    // ========================================================================

    /** 是否启用结构化识别（主策略，默认开） */
    const val USE_STRUCTURAL = true

    /**
     * 底部 Tab 中“首页”的索引。最外层 ViewPager 祖先 currentItem 等于它才隐藏。
     * 实测“首页=0、购物=1、消息=3、我=4”。若以后改版顺序变了，改这里。
     */
    const val HOME_BOTTOM_TAB_INDEX = 0

    /** 判定“瀑布流”用的 LayoutManager 类名关键字（androidx，不被混淆） */
    const val STAGGERED_LM_KEYWORD = "StaggeredGrid"

    /** RecyclerView / ViewPager 类名关键字（androidx，不被混淆） */
    const val RECYCLERVIEW_KEYWORD = "RecyclerView"
    const val VIEWPAGER_KEYWORD = "ViewPager"

    /** 遍历视图树的最大深度，防极端情况下递归过深 */
    const val MAX_TREE_DEPTH = 40

    /**
     * 诊断模式：把每个被扫描到的瀑布流 RecyclerView 的祖先 ViewPager 链、currentItem、
     * bounds、所属 Fragment 类名打到 logcat，用来在新版本上确认判据是否正确。
     * 平时建议关（false）。适配新版本时打开：adb logcat -s XHSHomeHider
     */
    const val DIAGNOSTIC = false

    // ========================================================================
    //  【已用 ADB 实测确认】小红书 9.31.2 的真实信息（2026-06）
    //
    //  关键发现：
    //    - 资源 id 名被混淆成 0_resource_name_obfuscated → 靠资源名定位【无效】。
    //    - 但 Fragment 类名【没有被混淆】，非常稳定，作为首选锚点。
    //    - 首页推荐 feed 用的是 androidx StaggeredGridLayoutManager（瀑布流）。
    //
    //  实测首页底下这几个 Fragment 都是“推荐流/分类流/直播广场”，都该隐藏：
    //    com.xingin.xhs.homepage.explorefeed.mainfeed.ExploreRecommendFragment   ← 发现/推荐
    //    com.xingin.xhs.homepage.explorefeed.category.page.FeedCategoryFragment  ← 其它分类频道
    //    com.xingin.xhs.homepage.livesquare.LiveSquareFragment                   ← 直播广场
    //  它们都在包 com.xingin.xhs.homepage.* 之下。
    // ========================================================================

    /**
     * 【主策略锚点】首页 feed Fragment 类名关键字（小写做 contains 匹配）。
     * 命中其一 → 直接在该 Fragment 里找瀑布流 RecyclerView 并隐藏（精准，不误伤）。
     *
     * 适配新版本：若失效，按 README 用 `adb logcat -s XHSHomeHider`（先把 DIAGNOSTIC 设 true）
     * 看日志里打印的 `frag=...` 真实类名，把新类名的关键字补到这里即可。
     */
    val HOME_FEED_FRAGMENT_KEYWORDS = listOf(
        "explorefeed",          // 覆盖 ExploreRecommendFragment / FeedCategoryFragment
        "homepage.livesquare",  // 直播广场
        "explorerecommend",
        "feedcategory"
    )

    // ========================================================================
    //  下面这些是“需要你用 jadx / Layout Inspector 自行确认”的部分
    // ========================================================================

    /**
     * 【策略一·首选】首页推荐 RecyclerView 的“资源 id 名字”候选列表。
     * 命中任意一个即把它隐藏。资源名通常不被混淆，所以这是最稳的方案。
     *
     * 如何找到真实 id 名字（任选其一）：
     *   A. Android Studio 的 Layout Inspector：手机连电脑 → 打开小红书首页 →
     *      Tools > Layout Inspector → 选中那一大片推荐瀑布流 → 右侧属性里看 "id"，
     *      形如 com.xingin.xhs:id/xxxxx，冒号后面 xxxxx 就是要填的名字。
     *   B. jadx 反编译：搜索布局相关字符串（见 README“定位指南”）。
     *
     * 把找到的名字放到列表最前面。下面给的是常见猜测值，不一定对，务必自行核对。
     */
    val FEED_VIEW_ID_NAMES = listOf(
        "matrix_homepage_recyclerview",
        "matrix_explore_recycler_view",
        "explore_recycler_view",
        "feed_recycler_view",
        "recycler_view"
    )

    /**
     * 【策略二·辅助】首页 Fragment 类名关键字（全部小写做 contains 匹配）。
     * 仅用于在“是否要隐藏”上做额外限定；混淆后类名可能变成无意义字母，
     * 那时这里匹配不到也没关系，策略一仍能靠资源 id 工作。
     */
    val HOME_FRAGMENT_CLASS_KEYWORDS = listOf(
        "indexfragment",
        "homefragment",
        "homepagefragment",
        "explorefragment",
        "indexhomefragment"
    )

    /**
     * 是否要求“Fragment 类名必须命中关键字”才隐藏。
     * - false（默认）：只要在任意 Fragment 里找到 feed 资源 id 就隐藏 —— 更稳，推荐先用这个。
     * - true：必须同时满足类名关键字匹配，误伤更小，但在重混淆下可能完全不生效。
     */
    const val REQUIRE_FRAGMENT_KEYWORD_MATCH = false

    /**
     * 兜底：当找不到任何 feed 资源 id、但 Fragment 类名命中关键字时，
     * 是否直接隐藏整个 Fragment 根布局。比较激进（可能连顶部搜索框一起隐藏），默认关闭。
     */
    const val ALLOW_HIDE_WHOLE_FRAGMENT = false

    /**
     * 用来挂生命周期 Hook 的 Fragment 基类候选。
     * 绝大多数 App 用 androidx.fragment.app.Fragment；若被混淆可在这里补充候选全类名。
     */
    val FRAGMENT_BASE_CLASSES = listOf(
        "androidx.fragment.app.Fragment"
    )

    /** 在哪些生命周期回调后尝试隐藏（onResume 覆盖切回首页的情况） */
    val FRAGMENT_LIFECYCLE_METHODS = listOf(
        "onResume",
        "onViewCreated"
    )

    // ========================================================================
    //  【策略三·可选·进阶】数据层 Adapter Hook —— 默认关闭
    //  原理：把传给列表 Adapter 的数据 List 替换为空列表，让首页“没有内容”。
    //  仅当你能用 jadx 找到具体 Adapter 类名时才打开，否则保持 false。
    // ========================================================================
    const val ENABLE_ADAPTER_HOOK = false

    /** 首页 feed 的 Adapter 全类名，例如 com.xingin.xhs.xxx.FeedAdapter。留空则不生效。 */
    const val FEED_ADAPTER_CLASS = ""

    /** Adapter 里设置数据的方法名候选（命中其一就清空其 List 参数） */
    val FEED_ADAPTER_SET_DATA_METHODS = listOf("setItems", "submitList", "setData", "setList")

    // ---------- 隐藏后的占位提示 ----------
    const val SHOW_HINT = true
    const val HINT_TEXT = "首页推荐已屏蔽，请使用顶部搜索 🔍"
}
