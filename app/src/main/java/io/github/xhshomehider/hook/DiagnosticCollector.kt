package io.github.xhshomehider.hook

import android.view.View
import io.github.xhshomehider.XLog
import io.github.xhshomehider.core.logic.XhsFeedMatcher

object DiagnosticCollector {
    private const val MAX_DUMPS = 40
    @Volatile private var dumpCount = 0

    fun maybeDump(
        root: View,
        fragName: String,
        method: String,
        match: XhsFeedMatcher.MatchResult,
        outerVpIndex: Int?
    ) {
        if (!HostBridgeClient.config.diagnosticEnabled) return
        if (dumpCount >= MAX_DUMPS) return
        dumpCount++
        val loc = IntArray(2)
        try { root.getLocationOnScreen(loc) } catch (_: Throwable) {}
        val bounds = "[${loc[0]},${loc[1]}][${loc[0] + root.width},${loc[1] + root.height}]"
        XLog.i("DIAG #$dumpCount $method frag=$fragName match=$match outerVp=$outerVpIndex bounds=$bounds")
    }
}
