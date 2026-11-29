package io.github.xhshomehider

import android.os.Process
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.callbacks.XC_LoadPackage
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.hook.XhsAudioSilencer
import io.github.xhshomehider.hook.XhsBottomBarGuard
import io.github.xhshomehider.hook.XhsFeedGuard
import java.util.concurrent.atomic.AtomicBoolean

/**
 * LSPosed / Xposed 模块主入口（经典 API 82，兼容 LSPosed v1.9 至 v2.x 与 Android 8.1 至 17）。
 * 仅在小红书主进程（com.xingin.xhs）安装一次 Hook，彻底跳过 widgetProvider / longlinkNew 等子进程与同进程二次注入。
 */
class HookEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != ModuleConfig.TARGET_PACKAGE) return
        if (lpparam.processName != ModuleConfig.TARGET_PACKAGE) return

        if (!INSTALLED.compareAndSet(false, true)) {
            XLog.d("检测到同进程重复 handleLoadPackage，已幂等跳过 pid=${Process.myPid()}")
            return
        }

        try {
            XLog.i("XHSHomeHider v${BuildConfig.VERSION_NAME} 注入小红书主进程 pid=${Process.myPid()}")
            val silencer = XhsAudioSilencer()
            silencer.install()

            val bottomBarGuard = XhsBottomBarGuard()
            bottomBarGuard.install()

            val feedGuard = XhsFeedGuard(silencer, bottomBarGuard)
            feedGuard.install(lpparam.classLoader)
        } catch (t: Throwable) {
            XLog.e("主入口安装 Hook 异常（已忽略，不影响小红书运行）", t)
        }
    }

    companion object {
        private val INSTALLED = AtomicBoolean(false)
    }
}
