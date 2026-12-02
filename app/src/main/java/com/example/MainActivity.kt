package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CoinDetailScreen
import com.example.ui.screens.MarketScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignalHistoryScreen
import com.example.ui.screens.VoiceBotScreen
import com.example.ui.theme.EmeraldBuy
import com.example.ui.theme.KriptoBotTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.CryptoBotViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CryptoBotViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            KriptoBotTheme(darkTheme = settings.darkTheme) {
                KriptoBotApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun KriptoBotApp(viewModel: CryptoBotViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredCoins by viewModel.filteredCoins.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val history by viewModel.signalHistory.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.MARKET) }
    val selectedCoin = uiState.selectedCoin

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && selectedCoin == null) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelTr,
                                    )
                                },
                                label = { Text(tab.labelTr) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldBuy,
                                    selectedTextColor = EmeraldBuy,
                                    indicatorColor = EmeraldBuy.copy(alpha = 0.16f),
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && selectedCoin == null) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelTr,
                                    )
                                },
                                label = { Text(tab.labelTr) },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (selectedCoin != null) {
                        CoinDetailScreen(
                            coin = selectedCoin,
                            selectedTimeframe = settings.selectedTimeframe,
                            isTracked = selectedCoin.spec.symbol in settings.trackedSymbols,
                            onTimeframeSelect = viewModel::setTimeframe,
                            onSpeakCoin = { viewModel.speakCoin(selectedCoin) },
                            onToggleTracked = { viewModel.toggleTrackedCoin(selectedCoin.spec.symbol) },
                            onBack = { viewModel.selectCoin(null) },
                        )
                    } else {
                        when (currentTab) {
                            AppTab.MARKET -> MarketScreen(
                                uiState = uiState,
                                filteredCoins = filteredCoins,
                                settings = settings,
                                voiceState = voiceState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onFilterSelect = viewModel::updateFilter,
                                onTimeframeSelect = viewModel::setTimeframe,
                                onScanNow = {
                                    viewModel.triggerScan(
                                        speakAlerts = true,
                                        forceSummaryIfQuiet = false,
                                    )
                                },
                                onSpeakSummary = viewModel::speakMarketSummary,
                                onStopVoice = viewModel::stopVoice,
                                onCoinClick = { viewModel.selectCoin(it.spec.symbol) },
                                onSpeakCoin = viewModel::speakCoin,
                            )

                            AppTab.BOT -> VoiceBotScreen(
                                uiState = uiState,
                                settings = settings,
                                voiceState = voiceState,
                                onToggleVoice = viewModel::toggleVoiceAlerts,
                                onToggleAutoScan = viewModel::toggleAutoScan,
                                onScanAndSpeak = {
                                    viewModel.triggerScan(
                                        speakAlerts = true,
                                        forceSummaryIfQuiet = true,
                                    )
                                },
                                onSpeakSummary = viewModel::speakMarketSummary,
                                onTestVoice = viewModel::testVoice,
                                onStopVoice = viewModel::stopVoice,
                                onToggleTrackedCoin = viewModel::toggleTrackedCoin,
                                onCoinClick = { viewModel.selectCoin(it.spec.symbol) },
                                onSpeakCoin = viewModel::speakCoin,
                            )

                            AppTab.HISTORY -> SignalHistoryScreen(
                                history = history,
                                onReplayVoice = viewModel::speakHistoryRecord,
                                onClearHistory = viewModel::clearHistory,
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                onToggleChime = viewModel::toggleChime,
                                onToggleAnnounceNear = viewModel::toggleAnnounceNear,
                                onUpdateSpeechRate = viewModel::updateSpeechRate,
                                onUpdateScanInterval = viewModel::updateScanInterval,
                                onUpdateRsiThresholds = viewModel::updateRsiThresholds,
                                onToggleDarkTheme = viewModel::toggleDarkTheme,
                                onTestVoice = viewModel::testVoice,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.MARKET -> if (selected) Icons.Rounded.CandlestickChart else Icons.Outlined.CandlestickChart
    AppTab.BOT -> if (selected) Icons.Rounded.RecordVoiceOver else Icons.Outlined.RecordVoiceOver
    AppTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
