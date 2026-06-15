package io.github.xhshomehider

import android.util.Log
import de.robv.android.xposed.XposedBridge

/**
 * 轻量日志工具。
 * - 同时写到 LSPosed 日志（XposedBridge.log）和 logcat（android.util.Log）。
 * - 绝不写外部存储、绝不联网。仅供调试。
 */
object XLog {

    fun d(msg: String) {
        try {
            Log.d(Config.LOG_TAG, msg)
        } catch (_: Throwable) { /* ignore */ }
        try {
            XposedBridge.log("[${Config.LOG_TAG}] $msg")
        } catch (_: Throwable) { /* 非 Hook 进程里没有 XposedBridge，忽略 */ }
    }

    fun e(msg: String, t: Throwable? = null) {
        try {
            Log.e(Config.LOG_TAG, msg, t)
        } catch (_: Throwable) { /* ignore */ }
        try {
            XposedBridge.log("[${Config.LOG_TAG}][E] $msg")
            if (t != null) XposedBridge.log(t)
        } catch (_: Throwable) { /* ignore */ }
    }
}
