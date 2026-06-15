package io.github.xhshomehider

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * ============================================================================
 *  模块主入口（经典 Xposed API：IXposedHookLoadPackage）
 * ============================================================================
 *
 *  安全设计原则（对应你的安全约束）：
 *    - 只做 View 层隐藏 / 数据层置空，绝不 Hook 网络、签名、埋点、登录、Native。
 *    - 只在 packageName == com.xingin.xhs 时生效，其它进程立即 return。
 *    - 全程 try-catch 兜底，定位失败就静默跳过，绝不让小红书崩溃。
 *    - 被动行为：不主动发起任何请求、不做自动化点击。
 */
class HookEntry : IXposedHookLoadPackage {

    private companion object {
        // 给占位提示打的 tag，避免重复添加
        const val HINT_TAG = "xhs_home_hider_hint"
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        // 只处理小红书；其余 App 一律不碰（双保险，scope 已限定，这里再判断一次）
        if (lpparam.packageName != Config.TARGET_PACKAGE) return

        try {
            XLog.d("XHS 进程加载完成，开始安装 Hook。process=${lpparam.processName}")
            installFragmentHook(lpparam)
            if (Config.ENABLE_ADAPTER_HOOK) {
                installAdapterHook(lpparam)
            }
        } catch (t: Throwable) {
            // 顶层兜底：任何异常都不向外抛，保证不影响小红书
            XLog.e("安装 Hook 失败（已忽略，不影响 App）", t)
        }
    }

    // ------------------------------------------------------------------------
    //  策略一/二：Hook Fragment 生命周期，在首页里把 feed 容器 setVisibility(GONE)
    // ------------------------------------------------------------------------
    private fun installFragmentHook(lpparam: XC_LoadPackage.LoadPackageParam) {
        val cl = lpparam.classLoader

        for (clazzName in Config.FRAGMENT_BASE_CLASSES) {
            val fragClass = XposedHelpers.findClassIfExists(clazzName, cl) ?: continue

            for (method in Config.FRAGMENT_LIFECYCLE_METHODS) {
                try {
                    XposedBridge.hookAllMethods(fragClass, method, object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            try {
                                onFragmentLifecycle(param.thisObject)
                            } catch (t: Throwable) {
                                // 单个回调失败不影响整体
                                XLog.e("Fragment 回调处理异常（已忽略）", t)
                            }
                        }
                    })
                    XLog.d("已挂 Hook: $clazzName#$method")
                } catch (t: Throwable) {
                    XLog.e("挂 $clazzName#$method 失败（已忽略）", t)
                }
            }
        }
    }

    /** 在 Fragment 的 onResume/onViewCreated 之后被调用，尝试隐藏首页 feed。 */
    private fun onFragmentLifecycle(fragment: Any?) {
        if (fragment == null) return
        if (!Prefs.isEnabled()) return // 开关关闭则什么都不做

        // 取 Fragment 根视图。getView 属于 androidx 保留 API，混淆下通常仍叫这个名字。
        val root = try {
            XposedHelpers.callMethod(fragment, "getView") as? View
        } catch (t: Throwable) {
            null
        } ?: return

        // ★ 主策略：结构化识别（抗混淆、抗更新）
        if (Config.USE_STRUCTURAL) {
            try {
                if (handleStructural(root, fragment.javaClass.name)) return
            } catch (t: Throwable) {
                XLog.e("结构化识别异常（已忽略）", t)
            }
        }

        // 备用策略：按资源 id 名（小红书已混淆资源名，通常无效，保留作为其它版本兜底）
        handleByResourceId(root, fragment.javaClass.name)
    }

    // ------------------------------------------------------------------------
    //  ★ 主策略实现：找“瀑布流 RecyclerView”，且其最外层 ViewPager 祖先 currentItem==首页
    // ------------------------------------------------------------------------
    /** @return 是否已隐藏（命中并隐藏返回 true） */
    private fun handleStructural(root: View, fragName: String): Boolean {
        val staggered = ArrayList<View>()
        collectStaggeredRecyclers(root, 0, staggered)
        if (staggered.isEmpty()) return false

        // 主路径（精准）：Fragment 类名命中“首页 feed”关键字 → 直接隐藏它的瀑布流。
        // 小红书的 Fragment 类名未被混淆，这是最可靠的判据，且天然不会误伤“我”的个人主页
        // （个人主页是 profile 相关 Fragment，类名不含这些关键字）。
        val fragLower = fragName.lowercase()
        val nameMatched = Config.HOME_FEED_FRAGMENT_KEYWORDS.any { fragLower.contains(it) }

        var hidden = false
        for (rv in staggered) {
            val ancestors = viewPagerAncestors(rv)
            val outerCurrent = ancestors.lastOrNull()?.second

            if (Config.DIAGNOSTIC) {
                val chain = ancestors.joinToString(" -> ") { "${it.third}(cur=${it.second})" }
                XLog.d("候选瀑布流: bounds=${boundsOf(rv)} frag=$fragName nameMatch=$nameMatched VP祖先[内→外]= $chain")
            }

            // 命中条件：① Fragment 名命中（精准主路径）；或 ② 结构兜底——最外层 ViewPager 选中首页 Tab。
            val shouldHide = nameMatched || (outerCurrent == Config.HOME_BOTTOM_TAB_INDEX)
            if (shouldHide) {
                hideView(rv)
                if (Config.SHOW_HINT) addHint(rv)
                hidden = true
                XLog.d("已隐藏首页推荐瀑布流 @ frag=$fragName bounds=${boundsOf(rv)} (nameMatch=$nameMatched)")
            }
        }
        return hidden
    }

    /** 递归收集所有「LayoutManager 是 StaggeredGrid」的 RecyclerView */
    private fun collectStaggeredRecyclers(v: View, depth: Int, out: MutableList<View>) {
        if (depth > Config.MAX_TREE_DEPTH) return
        try {
            if (v.javaClass.name.contains(Config.RECYCLERVIEW_KEYWORD) && isStaggered(v)) {
                out.add(v)
                // 命中后不再深入它的 item，避免把内部嵌套列表也算进来
                return
            }
        } catch (_: Throwable) { /* ignore */ }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val c = try { v.getChildAt(i) } catch (_: Throwable) { null } ?: continue
                collectStaggeredRecyclers(c, depth + 1, out)
            }
        }
    }

    /** 判断一个 RecyclerView 的 LayoutManager 是否为 StaggeredGridLayoutManager（瀑布流） */
    private fun isStaggered(rv: View): Boolean {
        return try {
            val lm = XposedHelpers.callMethod(rv, "getLayoutManager")
            lm != null && lm.javaClass.name.contains(Config.STAGGERED_LM_KEYWORD)
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * 向上收集 View 的所有 ViewPager / ViewPager2 祖先。
     * 返回列表顺序：从内到外（最近的在前，最外层在末尾）。
     * 每项 = (viewpager实例, currentItem, 简短类名)
     */
    private fun viewPagerAncestors(v: View): List<Triple<Any, Int?, String>> {
        val result = ArrayList<Triple<Any, Int?, String>>()
        var p = v.parent
        var guard = 0
        while (p != null && guard < Config.MAX_TREE_DEPTH) {
            guard++
            val cn = p.javaClass.name
            if (cn.contains(Config.VIEWPAGER_KEYWORD)) {
                val cur = try {
                    XposedHelpers.callMethod(p, "getCurrentItem") as? Int
                } catch (_: Throwable) {
                    null
                }
                result.add(Triple(p as Any, cur, cn.substringAfterLast('.')))
            }
            p = try { (p as? View)?.parent } catch (_: Throwable) { null }
        }
        return result
    }

    private fun boundsOf(v: View): String {
        return try {
            val loc = IntArray(2)
            v.getLocationOnScreen(loc)
            "[${loc[0]},${loc[1]}][${loc[0] + v.width},${loc[1] + v.height}]"
        } catch (_: Throwable) {
            "?"
        }
    }

    // ------------------------------------------------------------------------
    //  备用策略：按资源 id 名查找（小红书已混淆资源名；其它 App / 旧版本可能可用）
    // ------------------------------------------------------------------------
    private fun handleByResourceId(root: View, fragName: String) {
        val ctx = root.context ?: return
        val pkg = ctx.packageName
        val fragNameLower = fragName.lowercase()
        val matchesHome = Config.HOME_FRAGMENT_CLASS_KEYWORDS.any { fragNameLower.contains(it) }
        if (Config.REQUIRE_FRAGMENT_KEYWORD_MATCH && !matchesHome) return

        for (idName in Config.FEED_VIEW_ID_NAMES) {
            val id = try {
                ctx.resources.getIdentifier(idName, "id", pkg)
            } catch (t: Throwable) {
                0
            }
            if (id == 0) continue
            val target = root.findViewById<View>(id) ?: continue
            hideView(target)
            if (Config.SHOW_HINT) addHint(target)
            XLog.d("已隐藏 feed 容器 id='$idName' @ fragment=$fragName")
            return
        }

        if (matchesHome && Config.ALLOW_HIDE_WHOLE_FRAGMENT) {
            hideView(root)
            XLog.d("未找到 feed id，已隐藏整个 Fragment 根布局 @ $fragName")
        }
    }

    /**
     * 把 View 设为 GONE，并在随后几帧重复设置一次。
     * 原因：小红书加载完数据后可能把列表重新设为 VISIBLE，这里多打几枪保证它保持隐藏。
     */
    private fun hideView(v: View) {
        val apply = Runnable {
            try {
                if (v.visibility != View.GONE) v.visibility = View.GONE
            } catch (_: Throwable) { /* ignore */ }
        }
        apply.run()
        try {
            v.post(apply)
            v.postDelayed(apply, 300)
            v.postDelayed(apply, 800)
        } catch (_: Throwable) { /* ignore */ }
    }

    /** 在 feed 容器的父布局里加一句占位提示（只加一次）。 */
    private fun addHint(feedView: View) {
        try {
            val parent = feedView.parent as? ViewGroup ?: return
            if (parent.findViewWithTag<View>(HINT_TAG) != null) return

            val tv = TextView(parent.context).apply {
                text = Config.HINT_TEXT
                tag = HINT_TAG
                gravity = Gravity.CENTER
                textSize = 16f
                setPadding(48, 160, 48, 48)
            }
            parent.addView(
                tv,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        } catch (t: Throwable) {
            XLog.e("添加提示失败（已忽略）", t)
        }
    }

    // ------------------------------------------------------------------------
    //  策略三·可选：数据层 Hook，把传给 Adapter 的列表清空
    //  仅当 Config.ENABLE_ADAPTER_HOOK = true 且填了 FEED_ADAPTER_CLASS 才会执行
    // ------------------------------------------------------------------------
    private fun installAdapterHook(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (Config.FEED_ADAPTER_CLASS.isBlank()) {
            XLog.d("ENABLE_ADAPTER_HOOK=true 但未填 FEED_ADAPTER_CLASS，跳过数据层 Hook")
            return
        }
        val clazz = XposedHelpers.findClassIfExists(Config.FEED_ADAPTER_CLASS, lpparam.classLoader)
        if (clazz == null) {
            XLog.e("找不到 Adapter 类: ${Config.FEED_ADAPTER_CLASS}，跳过")
            return
        }

        for (method in Config.FEED_ADAPTER_SET_DATA_METHODS) {
            try {
                XposedBridge.hookAllMethods(clazz, method, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        try {
                            if (!Prefs.isEnabled()) return
                            val args = param.args ?: return
                            for (i in args.indices) {
                                if (args[i] is List<*>) {
                                    // 用空列表替换原始数据，让首页没有内容
                                    param.args[i] = ArrayList<Any>()
                                    XLog.d("已清空 ${Config.FEED_ADAPTER_CLASS}#$method 的列表参数[$i]")
                                }
                            }
                        } catch (t: Throwable) {
                            XLog.e("数据层 Hook 处理异常（已忽略）", t)
                        }
                    }
                })
                XLog.d("已挂数据层 Hook: ${Config.FEED_ADAPTER_CLASS}#$method")
            } catch (t: Throwable) {
                XLog.e("挂数据层 Hook $method 失败（已忽略）", t)
            }
        }
    }
}
