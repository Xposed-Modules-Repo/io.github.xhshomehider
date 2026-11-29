package io.github.xhshomehider.core.logic

import io.github.xhshomehider.core.model.ModuleConfig

enum class BottomTabKind {
    HOME,
    MARKET,
    POST,
    MESSAGES,
    ME,
    OTHER
}

/**
 * 纯 Kotlin 的小红书底部导航栏入口分类器。
 * 基于小红书 9.56.0 实机验证的 TabBarView 节点（index_home / index_store / index_post / index_message / index_me），
 * 优先按未混淆资源 ID 匹配，并附带中英文字案兜底；始终保护「首页」与「我」不可隐藏。
 */
object XhsBottomBarMatcher {

    const val TAB_BAR_CLASS_KEYWORD = "homepage.tabbar.tabbarview"

    fun isBottomBarContainer(className: String): Boolean {
        val lower = className.lowercase()
        return lower.contains(TAB_BAR_CLASS_KEYWORD) ||
            (lower.contains("tabbar") && lower.contains("xhs"))
    }

    fun classifyTab(
        idEntryName: String?,
        contentDesc: String?,
        labelText: String?
    ): BottomTabKind {
        val id = idEntryName?.trim()?.lowercase().orEmpty()
        if (id.isNotEmpty()) {
            when (id) {
                "index_home" -> return BottomTabKind.HOME
                "index_me", "index_mine" -> return BottomTabKind.ME
                "index_store", "index_market", "index_shop", "index_mall" -> return BottomTabKind.MARKET
                "index_post", "index_publish", "index_create" -> return BottomTabKind.POST
                "index_message", "index_msg", "index_inbox" -> return BottomTabKind.MESSAGES
            }
        }

        val combined = listOfNotNull(contentDesc, labelText)
            .joinToString(" ")
            .trim()
            .lowercase()
        if (combined.isEmpty()) return BottomTabKind.OTHER

        return when {
            combined == "home" || combined == "首页" -> BottomTabKind.HOME
            combined == "me" || combined == "我" || combined == "我的" -> BottomTabKind.ME
            combined.contains("市集") || combined.contains("购物") || combined.contains("商城") ||
                combined == "market" || combined == "shop" || combined == "store" || combined == "mall" ->
                BottomTabKind.MARKET
            combined.contains("发布") || combined == "release" || combined == "post" || combined == "create" ->
                BottomTabKind.POST
            combined.contains("消息") || combined.contains("messages") || combined == "message" || combined == "inbox" ->
                BottomTabKind.MESSAGES
            else -> BottomTabKind.OTHER
        }
    }

    fun shouldHideTab(kind: BottomTabKind, config: ModuleConfig): Boolean {
        if (!config.masterEnabled) return false
        return when (kind) {
            BottomTabKind.MARKET -> config.hideMarketTab
            BottomTabKind.POST -> config.hidePostButton
            BottomTabKind.MESSAGES -> config.hideMessagesTab
            BottomTabKind.HOME, BottomTabKind.ME, BottomTabKind.OTHER -> false
        }
    }
}
