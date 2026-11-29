package io.github.xhshomehider.ipc

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import io.github.xhshomehider.core.model.HeartbeatInfo

/**
 * 双向 IPC 配置与轻量统计桥（Binder IPC）。
 * 小红书进程通过 contentResolver.call 读取配置/版本号，并回传激活心跳与本地自律统计事件。
 */
class BridgeProvider : ContentProvider() {

    private val store: LocalStore? by lazy { context?.let { LocalStore(it) } }

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val s = store ?: return null
        val now = System.currentTimeMillis()
        return when (method) {
            BridgeContract.METHOD_GET_CONFIG -> {
                BridgeContract.configToBundle(s.readConfig())
            }
            BridgeContract.METHOD_GET_VERSION -> Bundle().apply {
                putLong(BridgeContract.KEY_CONFIG_VERSION, s.readConfigVersion())
            }
            BridgeContract.METHOD_GET_TODAY_USAGE -> {
                BridgeContract.usageToBundle(s.readTodayUsage(now))
            }
            BridgeContract.METHOD_REPORT_HEARTBEAT -> {
                if (extras != null) {
                    s.recordHeartbeat(
                        HeartbeatInfo(
                            hostVersionName = extras.getString(BridgeContract.KEY_HOST_VERSION_NAME, "") ?: "",
                            hostVersionCode = extras.getLong(BridgeContract.KEY_HOST_VERSION_CODE, 0L),
                            lastSeenWallMs = extras.getLong(BridgeContract.KEY_TIMESTAMP_MS, now),
                            processPid = extras.getInt(BridgeContract.KEY_HOST_PID, 0)
                        )
                    )
                }
                Bundle.EMPTY
            }
            BridgeContract.METHOD_REPORT_INTERCEPT -> {
                BridgeContract.usageToBundle(s.recordIntercept(now))
            }
            BridgeContract.METHOD_REPORT_SESSION_START -> {
                val snap = extras?.let { BridgeContract.bundleToTimer(it) }
                if (snap != null) {
                    BridgeContract.usageToBundle(s.recordSessionStart(now, snap))
                } else {
                    BridgeContract.usageToBundle(s.readTodayUsage(now))
                }
            }
            BridgeContract.METHOD_REPORT_SESSION_SETTLE -> {
                val b = extras ?: return Bundle.EMPTY
                val snap = BridgeContract.bundleToTimer(b)
                val startedAt = b.getLong(BridgeContract.KEY_STARTED_WALL_MS, now)
                val planned = b.getInt(BridgeContract.KEY_PLANNED_MIN, 0)
                val actual = b.getInt(BridgeContract.KEY_ACTUAL_MIN, 0)
                val early = b.getBoolean(BridgeContract.KEY_ENDED_EARLY, false)
                BridgeContract.usageToBundle(
                    s.recordSessionSettle(now, startedAt, planned, actual, early, snap)
                )
            }
            else -> null
        }
    }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0
}
