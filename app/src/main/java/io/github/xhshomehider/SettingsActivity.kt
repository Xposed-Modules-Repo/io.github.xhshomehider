package io.github.xhshomehider

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.xhshomehider.core.i18n.AppStrings
import io.github.xhshomehider.core.logic.DisciplineEngine
import io.github.xhshomehider.core.model.AppLanguage
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.ipc.BridgeContract
import io.github.xhshomehider.ipc.LocalStore
import io.github.xhshomehider.ui.MainScreen
import io.github.xhshomehider.ui.theme.XhsHiderTheme
import kotlinx.coroutines.delay

/**
 * 小红书首页屏蔽主设置 Activity（Material 3 + Jetpack Compose）。
 * 同时支持：
 * 1. 从 LSPosed 管理器内直达（de.robv.android.xposed.category.MODULE_SETTINGS）；
 * 2. 桌面启动器图标（可通过 LauncherAlias 一键隐藏或恢复）；
 * 3. ADB / 脚本快捷控制（am start -n io.github.xhshomehider/.SettingsActivity --ez allow_follow_tab true）。
 */
class SettingsActivity : ComponentActivity() {

    private val store by lazy { LocalStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (maybeHandleControlIntent(intent)) {
            finish()
            return
        }

        enableEdgeToEdge()

        setContent {
            var config by remember { mutableStateOf(store.readConfig()) }
            var summary by remember { mutableStateOf(store.readUsageSummary()) }
            var timerSnapshot by remember { mutableStateOf(store.readMirroredTimer()) }
            var launcherHidden by remember { mutableStateOf(isLauncherIconHidden()) }
            var nowWallMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var nowMonoMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
            val installedHostVer = remember { queryHostVersionName() }

            LaunchedEffect(Unit) {
                var tick = 0
                while (true) {
                    delay(1000L)
                    tick++
                    nowWallMs = System.currentTimeMillis()
                    nowMonoMs = SystemClock.elapsedRealtime()
                    if (tick % 3 == 0) {
                        summary = store.readUsageSummary(nowWallMs)
                        timerSnapshot = store.readMirroredTimer()
                    }
                }
            }

            val gateDecision = DisciplineEngine.evaluateGate(
                rawConfig = config,
                snapshot = timerSnapshot,
                todayUsage = summary.today,
                nowWallMs = nowWallMs,
                nowElapsedMs = nowMonoMs,
                minuteOfDay = DisciplineEngine.currentMinuteOfDay(nowWallMs)
            )

            XhsHiderTheme {
                MainScreen(
                    config = config,
                    summary = summary,
                    gateDecision = gateDecision,
                    installedHostVersion = installedHostVer,
                    launcherIconHidden = launcherHidden,
                    nowWallMs = nowWallMs,
                    onUpdateConfig = { updated ->
                        config = store.writeConfig(updated)
                        summary = store.readUsageSummary()
                    },
                    onEndBrowseEarly = {
                        val (updatedCfg, updatedTimer) = store.requestEarlyEndFromApp(
                            System.currentTimeMillis(),
                            SystemClock.elapsedRealtime()
                        )
                        config = updatedCfg
                        timerSnapshot = updatedTimer
                        summary = store.readUsageSummary()
                        Toast.makeText(this, AppStrings.of(updatedCfg.language).toastEarlyEndFromApp, Toast.LENGTH_SHORT).show()
                    },
                    onToggleLauncherIconHidden = { hide ->
                        setLauncherIconHidden(hide, config.language)
                        launcherHidden = isLauncherIconHidden()
                    },
                    onClearStats = {
                        store.clearStats()
                        summary = store.readUsageSummary()
                        Toast.makeText(this, AppStrings.of(config.language).toastStatsCleared, Toast.LENGTH_SHORT).show()
                    },
                    onOpenHost = { launchHost(config.language) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (maybeHandleControlIntent(intent)) {
            finish()
        }
    }

    private fun maybeHandleControlIntent(intent: Intent?): Boolean {
        val ex = intent?.extras ?: return false
        var cur = store.readConfig()
        var handled = false
        if (ex.containsKey(BridgeContract.KEY_MASTER_ENABLED)) {
            cur = cur.copy(masterEnabled = ex.getBoolean(BridgeContract.KEY_MASTER_ENABLED)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_MUTE_PLAYER)) {
            cur = cur.copy(mutePlayer = ex.getBoolean(BridgeContract.KEY_MUTE_PLAYER)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_ALLOW_FOLLOW_TAB)) {
            cur = cur.copy(allowFollowTab = ex.getBoolean(BridgeContract.KEY_ALLOW_FOLLOW_TAB)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_ADAPTIVE_OVERLAY_THEME)) {
            cur = cur.copy(adaptiveOverlayTheme = ex.getBoolean(BridgeContract.KEY_ADAPTIVE_OVERLAY_THEME)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_HIDE_MARKET_TAB)) {
            cur = cur.copy(hideMarketTab = ex.getBoolean(BridgeContract.KEY_HIDE_MARKET_TAB)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_HIDE_POST_BUTTON)) {
            cur = cur.copy(hidePostButton = ex.getBoolean(BridgeContract.KEY_HIDE_POST_BUTTON)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_HIDE_MESSAGES_TAB)) {
            cur = cur.copy(hideMessagesTab = ex.getBoolean(BridgeContract.KEY_HIDE_MESSAGES_TAB)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_SHOW_HINT)) {
            cur = cur.copy(showHint = ex.getBoolean(BridgeContract.KEY_SHOW_HINT)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_DIAGNOSTIC)) {
            cur = cur.copy(diagnosticEnabled = ex.getBoolean(BridgeContract.KEY_DIAGNOSTIC)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_TIMER_ENABLED)) {
            cur = cur.copy(timerEnabled = ex.getBoolean(BridgeContract.KEY_TIMER_ENABLED)); handled = true
        }
        if (ex.containsKey("permanent_block_mode")) {
            cur = cur.copy(timerEnabled = !ex.getBoolean("permanent_block_mode")); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_COOLDOWN_MIN)) {
            cur = cur.copy(cooldownMinutes = ex.getInt(BridgeContract.KEY_COOLDOWN_MIN)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_DEFAULT_SESSION_MIN)) {
            cur = cur.copy(defaultSessionMinutes = ex.getInt(BridgeContract.KEY_DEFAULT_SESSION_MIN)); handled = true
        }
        if (ex.containsKey(BridgeContract.KEY_APP_LANGUAGE)) {
            cur = cur.copy(language = AppLanguage.fromId(ex.getString(BridgeContract.KEY_APP_LANGUAGE))); handled = true
        }
        if (!handled) return false
        val saved = store.writeConfig(cur)
        android.util.Log.i(ModuleConfig.LOG_TAG, "control intent applied ver=${saved.configVersion} master=${saved.masterEnabled} allowFollow=${saved.allowFollowTab}")
        return true
    }

    private fun launcherAliasComponent() = ComponentName(this, "$packageName.LauncherAlias")

    private fun isLauncherIconHidden(): Boolean = try {
        packageManager.getComponentEnabledSetting(launcherAliasComponent()) ==
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    } catch (_: Throwable) {
        false
    }

    private fun setLauncherIconHidden(hidden: Boolean, language: AppLanguage) {
        try {
            val state = if (hidden) {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
            packageManager.setComponentEnabledSetting(
                launcherAliasComponent(),
                state,
                PackageManager.DONT_KILL_APP
            )
            val s = AppStrings.of(language)
            val msg = if (hidden) s.toastLauncherHidden else s.toastLauncherRestored
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {}
    }

    private fun queryHostVersionName(): String? = try {
        packageManager.getPackageInfo(ModuleConfig.TARGET_PACKAGE, 0).versionName
    } catch (_: Throwable) {
        null
    }

    private fun launchHost(language: AppLanguage) {
        val intent = packageManager.getLaunchIntentForPackage(ModuleConfig.TARGET_PACKAGE)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else {
            Toast.makeText(this, AppStrings.of(language).toastHostNotFound, Toast.LENGTH_SHORT).show()
        }
    }
}
