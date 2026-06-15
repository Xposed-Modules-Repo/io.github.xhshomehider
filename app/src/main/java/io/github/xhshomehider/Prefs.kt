package io.github.xhshomehider

import de.robv.android.xposed.XSharedPreferences

/**
 * 在“被 Hook 的小红书进程”里读取开关状态。
 *
 * 机制：设置界面（SettingsActivity）用 MODE_WORLD_READABLE 把开关写到模块自己的
 * 数据目录；这里用 XSharedPreferences 跨进程读取那个文件。LSPosed 会让模块自身的
 * MODE_WORLD_READABLE 生效，从而让小红书进程也能读到。
 */
object Prefs {

    private val prefs: XSharedPreferences by lazy {
        XSharedPreferences(BuildConfig.APPLICATION_ID, Config.PREFS_NAME).apply {
            try {
                makeWorldReadable()
            } catch (_: Throwable) { /* ignore */ }
        }
    }

    /** 是否启用首页屏蔽。读失败时回退到默认值（默认开启）。 */
    fun isEnabled(): Boolean {
        return try {
            prefs.reload() // 每次读重新加载，保证开关能即时生效
            prefs.getBoolean(Config.KEY_ENABLED, Config.DEFAULT_ENABLED)
        } catch (t: Throwable) {
            Config.DEFAULT_ENABLED
        }
    }
}
