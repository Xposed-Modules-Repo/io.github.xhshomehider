package io.github.xhshomehider.hook

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import io.github.xhshomehider.XLog
import io.github.xhshomehider.core.logic.BottomTabKind
import io.github.xhshomehider.core.logic.XhsBottomBarMatcher
import io.github.xhshomehider.core.model.ModuleConfig
import java.lang.ref.WeakReference

/**
 * 小红书 9.56.0 底部导航栏精简守卫：
 * - 仅在主界面 Activity（IndexActivityV2）的 TabBarView 内按需隐藏「市集 / 发布 + / 消息」；
 * - 永远保留「首页」与「我」，且不扫描笔记详情、搜索页、私信页等其他 Activity；
 * - 通过 OnLayoutChangeListener 与 Activity#onResume 实现零重启热切换与防小红书自动复显。
 */
class XhsBottomBarGuard {

    @Volatile private var cachedActivityRef: WeakReference<Activity>? = null
    @Volatile private var cachedTabBarRef: WeakReference<ViewGroup>? = null

    fun install() {
        try {
            XposedBridge.hookAllMethods(Activity::class.java, "onResume", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val act = param.thisObject as? Activity ?: return
                        if (!isMainHostActivity(act)) return
                        HostBridgeClient.attachContext(act)
                        HostBridgeClient.refreshConfigIfNeeded()
                        syncForActivity(act)
                        act.window?.decorView?.post { syncForActivity(act) }
                    } catch (t: Throwable) {
                        XLog.e("底栏 Activity#onResume 处理异常（已忽略）", t)
                    }
                }
            })
            XLog.i("已挂底栏守卫 Hook: Activity#onResume")
        } catch (t: Throwable) {
            XLog.e("挂载底栏守卫 Hook 失败", t)
        }
    }

    fun syncForActivity(activity: Activity?) {
        val act = activity ?: return
        if (act.isDestroyed || act.isFinishing) return
        if (!isMainHostActivity(act)) return

        val tabBar = resolveTabBar(act) ?: return
        attachGuardListenerIfNeeded(tabBar)
        applyToTabBar(tabBar, HostBridgeClient.config)
    }

    fun syncTracked() {
        val cachedBar = cachedTabBarRef?.get()
        if (cachedBar != null && cachedBar.isAttachedToWindow) {
            applyToTabBar(cachedBar, HostBridgeClient.config)
            return
        }
        syncForActivity(cachedActivityRef?.get())
    }

    private fun isMainHostActivity(activity: Activity): Boolean {
        val lower = activity.javaClass.name.lowercase()
        return lower.contains("indexactivity") || lower.contains("mainactivity")
    }

    private fun resolveTabBar(activity: Activity): ViewGroup? {
        val cachedAct = cachedActivityRef?.get()
        val cachedBar = cachedTabBarRef?.get()
        if (cachedAct === activity && cachedBar != null && cachedBar.isAttachedToWindow) {
            return cachedBar
        }
        val decor = try {
            activity.window?.decorView as? ViewGroup
        } catch (_: Throwable) {
            null
        } ?: return null

        val found = findTabBarInTree(decor, 0) ?: return null
        cachedActivityRef = WeakReference(activity)
        cachedTabBarRef = WeakReference(found)
        return found
    }

    private fun findTabBarInTree(vg: ViewGroup, depth: Int): ViewGroup? {
        if (depth > HookAnchors.MAX_TREE_DEPTH) return null
        if (XhsBottomBarMatcher.isBottomBarContainer(vg.javaClass.name)) {
            return vg
        }
        // 兜底：若未来小红书重命名 TabBarView，检测同时包含 index_home 与 index_me 的直接容器
        if (vg.childCount in 3..8) {
            var hasHome = false
            var hasMe = false
            for (i in 0 until vg.childCount) {
                val idName = entryNameOf(vg.getChildAt(i))
                if (idName == "index_home") hasHome = true
                if (idName == "index_me" || idName == "index_mine") hasMe = true
            }
            if (hasHome && hasMe) return vg
        }
        for (i in 0 until vg.childCount) {
            val child = vg.getChildAt(i) as? ViewGroup ?: continue
            val hit = findTabBarInTree(child, depth + 1)
            if (hit != null) return hit
        }
        return null
    }

    private fun attachGuardListenerIfNeeded(tabBar: ViewGroup) {
        if (tabBar.getTag(HookAnchors.KEY_BOTTOM_BAR_GUARDED) == true) return
        try {
            tabBar.setTag(HookAnchors.KEY_BOTTOM_BAR_GUARDED, true)
            tabBar.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val container = v as? ViewGroup ?: return@addOnLayoutChangeListener
                applyToTabBar(container, HostBridgeClient.config)
            }
        } catch (_: Throwable) {}
    }

    private fun applyToTabBar(tabBar: ViewGroup, config: ModuleConfig) {
        var anyChanged = false
        for (i in 0 until tabBar.childCount) {
            val child = tabBar.getChildAt(i) ?: continue
            val idName = entryNameOf(child)
            val desc = child.contentDescription?.toString()
            val label = extractTabTitle(child)
            val kind = XhsBottomBarMatcher.classifyTab(idName, desc, label)
            if (kind == BottomTabKind.HOME || kind == BottomTabKind.ME || kind == BottomTabKind.OTHER) {
                continue
            }

            val shouldHide = XhsBottomBarMatcher.shouldHideTab(kind, config)
            val targetVis = if (shouldHide) View.GONE else View.VISIBLE
            if (child.visibility != targetVis) {
                child.visibility = targetVis
                anyChanged = true
            }
            if (child.isClickable == shouldHide) {
                child.isClickable = !shouldHide
            }
            if (child.isEnabled == shouldHide) {
                child.isEnabled = !shouldHide
            }
        }
        if (anyChanged) {
            try {
                tabBar.requestLayout()
            } catch (_: Throwable) {}
            if (config.diagnosticEnabled) {
                XLog.i("底栏状态已更新 hideMarket=${config.hideMarketTab} hidePost=${config.hidePostButton} hideMsg=${config.hideMessagesTab}")
            }
        }
    }

    private fun entryNameOf(view: View): String? {
        if (view.id == View.NO_ID) return null
        return try {
            view.resources.getResourceEntryName(view.id)
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractTabTitle(view: View): String? {
        if (view is TextView) {
            val idName = entryNameOf(view)
            if (idName != "numberBadge") {
                return view.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            }
            return null
        }
        if (view is ViewGroup) {
            // 优先取 tab_title，避开未读数字 badge
            for (i in 0 until view.childCount) {
                val c = view.getChildAt(i) ?: continue
                if (c is TextView && entryNameOf(c) == "tab_title") {
                    return c.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                }
            }
            for (i in 0 until view.childCount) {
                val c = view.getChildAt(i) ?: continue
                val t = extractTabTitle(c)
                if (t != null) return t
            }
        }
        return null
    }
}
