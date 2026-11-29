package io.github.xhshomehider.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.xhshomehider.core.i18n.AppStrings
import io.github.xhshomehider.core.model.AppLanguage
import io.github.xhshomehider.core.model.GateDecision
import io.github.xhshomehider.core.model.ModuleConfig
import io.github.xhshomehider.core.model.UsageSummary
import io.github.xhshomehider.ui.components.AppIcons
import io.github.xhshomehider.ui.screens.HomeTab
import io.github.xhshomehider.ui.screens.InsightsTab
import io.github.xhshomehider.ui.screens.RulesTab

val LocalStrings = staticCompositionLocalOf { AppStrings.ZH }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    config: ModuleConfig,
    summary: UsageSummary,
    gateDecision: GateDecision,
    installedHostVersion: String?,
    launcherIconHidden: Boolean,
    nowWallMs: Long,
    onUpdateConfig: (ModuleConfig) -> Unit,
    onEndBrowseEarly: () -> Unit,
    onToggleLauncherIconHidden: (Boolean) -> Unit,
    onClearStats: () -> Unit,
    onOpenHost: () -> Unit,
    initialTab: Int = 0
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    val strings = AppStrings.of(config.language)

    CompositionLocalProvider(LocalStrings provides strings) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = strings.topBarTitles[selectedTab],
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                val next = if (strings.isEnglish) AppLanguage.ZH else AppLanguage.EN
                                onUpdateConfig(config.copy(language = next))
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (strings.isEnglish) "中文" else "EN",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(AppIcons.Shield, contentDescription = strings.navFocus) },
                        label = { Text(strings.navFocus) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(AppIcons.Tune, contentDescription = strings.navRules) },
                        label = { Text(strings.navRules) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(AppIcons.Insights, contentDescription = strings.navInsights) },
                        label = { Text(strings.navInsights) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> HomeTab(
                        config = config,
                        summary = summary,
                        gateDecision = gateDecision,
                        installedHostVersion = installedHostVersion,
                        nowWallMs = nowWallMs,
                        onToggleMaster = { onUpdateConfig(config.copy(masterEnabled = it)) },
                        onTogglePermanentBlock = { onUpdateConfig(config.copy(timerEnabled = !it)) },
                        onEndBrowseEarly = onEndBrowseEarly,
                        onOpenHost = onOpenHost,
                        onGoRules = { selectedTab = 1 }
                    )
                    1 -> RulesTab(
                        config = config,
                        onUpdateConfig = onUpdateConfig
                    )
                    else -> InsightsTab(
                        config = config,
                        summary = summary,
                        installedHostVersion = installedHostVersion,
                        launcherIconHidden = launcherIconHidden,
                        onSelectLanguage = { onUpdateConfig(config.copy(language = it)) },
                        onToggleLauncherIconHidden = onToggleLauncherIconHidden,
                        onToggleDiagnostic = { onUpdateConfig(config.copy(diagnosticEnabled = it)) },
                        onClearStats = onClearStats
                    )
                }
            }
        }
    }
}
