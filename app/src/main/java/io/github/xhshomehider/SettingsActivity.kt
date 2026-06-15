package io.github.xhshomehider

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/**
 * 模块开关界面（不依赖 appcompat，纯代码构建 UI，保持依赖最小）。
 *
 * 关键点：用 MODE_WORLD_READABLE 写 SharedPreferences，
 * LSPosed 会让模块自身的 world-readable 生效，从而让小红书进程通过
 * XSharedPreferences 读到开关状态。
 */
class SettingsActivity : Activity() {

    @Suppress("DEPRECATION")
    private fun openPrefs(): SharedPreferences {
        return try {
            // LSPosed 下模块自身可用 MODE_WORLD_READABLE
            getSharedPreferences(Config.PREFS_NAME, Context.MODE_WORLD_READABLE)
        } catch (e: SecurityException) {
            // 极端情况下回退，至少界面不崩（此时 Hook 进程可能读不到，开关将用默认值）
            getSharedPreferences(Config.PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = openPrefs()

        val pad = dp(20)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, dp(32), pad, pad)
        }

        val title = TextView(this).apply {
            text = "小红书首页屏蔽"
            textSize = 22f
            setTextColor(Color.BLACK)
        }

        val sw = Switch(this).apply {
            text = "  隐藏首页推荐瀑布流"
            textSize = 18f
            isChecked = prefs.getBoolean(Config.KEY_ENABLED, Config.DEFAULT_ENABLED)
            setPadding(0, dp(24), 0, dp(24))
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(Config.KEY_ENABLED, checked).apply()
            }
        }

        val note = TextView(this).apply {
            text = buildString {
                appendLine("· 本模块只做客户端 UI 隐藏，不碰网络层、不改埋点/签名。")
                appendLine("· 搜索、个人主页、消息、笔记详情均不受影响。")
                appendLine()
                appendLine("· 改动开关后，回到小红书重新进入首页即可生效；")
                appendLine("  若不生效，请彻底退出小红书后重新打开。")
                appendLine()
                appendLine("· 首次使用若首页没被隐藏，多半是 feed 的资源 id 名字变了，")
                appendLine("  请按 README 用 Layout Inspector / jadx 重新确认，")
                appendLine("  填到 Config.FEED_VIEW_ID_NAMES 后重新编译安装。")
            }
            textSize = 14f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.START
        }

        root.addView(title)
        root.addView(sw)
        root.addView(note)

        val scroll = ScrollView(this).apply {
            addView(
                root,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        setContentView(scroll)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
