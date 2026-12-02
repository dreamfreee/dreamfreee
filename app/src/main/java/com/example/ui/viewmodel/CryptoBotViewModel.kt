package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BotPreferencesDataStore
import com.example.data.local.KriptoBotDatabase
import com.example.data.repository.MarketRepository
import com.example.domain.analysis.SignalAnalyzer
import com.example.domain.model.BotSettings
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.DefaultCoins
import com.example.domain.model.SignalAlertRecord
import com.example.domain.model.SignalFilter
import com.example.domain.model.SignalType
import com.example.domain.model.Timeframe
import com.example.voice.SignalNotificationHelper
import com.example.voice.VoiceAlertManager
import com.example.voice.VoiceBotState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val labelTr: String) {
    MARKET("Piyasa"),
    BOT("Sesli Bot"),
    HISTORY("Sinyaller"),
    SETTINGS("Ayarlar"),
}

@Immutable
data class MarketUiState(
    val isInitialLoading: Boolean = true,
    val isScanning: Boolean = false,
    val errorMessage: String? = null,
    val allCoins: List<CoinAnalysis> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: SignalFilter = SignalFilter.ALL,
    val selectedCoinSymbol: String? = null,
    val lastScanMillis: Long? = null,
    val secondsUntilNextScan: Int = 30,
) {
    val selectedCoin: CoinAnalysis?
        get() = allCoins.firstOrNull { it.spec.symbol == selectedCoinSymbol }

    val buySignalCount: Int
        get() = allCoins.count {
            it.signalType == SignalType.STRONG_BUY || it.signalType == SignalType.NEAR_BUY
        }

    val sellSignalCount: Int
        get() = allCoins.count {
            it.signalType == SignalType.STRONG_SELL || it.signalType == SignalType.NEAR_SELL
        }

    val strongBuyCoins: List<CoinAnalysis>
        get() = allCoins.filter { it.signalType == SignalType.STRONG_BUY }

    val strongSellCoins: List<CoinAnalysis>
        get() = allCoins.filter { it.signalType == SignalType.STRONG_SELL }
}

class CryptoBotViewModel(application: Application) : AndroidViewModel(application) {

    private val database = KriptoBotDatabase.getInstance(application)
    private val repository = MarketRepository(database.signalHistoryDao())
    private val prefsStore = BotPreferencesDataStore(application)
    private val voiceManager = VoiceAlertManager(application)
    private val notificationHelper = SignalNotificationHelper(application)

    val settings: StateFlow<BotSettings> = prefsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BotSettings(),
    )

    val voiceState: StateFlow<VoiceBotState> = voiceManager.state

    val signalHistory: StateFlow<List<SignalAlertRecord>> = repository.signalHistoryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _uiState = MutableStateFlow(MarketUiState())
    val uiState: StateFlow<MarketUiState> = _uiState.asStateFlow()

    val filteredCoins: StateFlow<List<CoinAnalysis>> = combine(
        _uiState,
        settings,
    ) { state, currentSettings ->
        val query = state.searchQuery.trim().lowercase()
        state.allCoins
            .filter { coin ->
                val matchesQuery = query.isEmpty() ||
                    coin.spec.baseAsset.lowercase().contains(query) ||
                    coin.spec.nameTr.lowercase().contains(query)
                val matchesFilter = when (state.activeFilter) {
                    SignalFilter.ALL -> true
                    SignalFilter.BUY -> coin.signalType == SignalType.STRONG_BUY ||
                        coin.signalType == SignalType.NEAR_BUY
                    SignalFilter.SELL -> coin.signalType == SignalType.STRONG_SELL ||
                        coin.signalType == SignalType.NEAR_SELL
                }
                matchesQuery && matchesFilter
            }
            .sortedWith(
                compareByDescending<CoinAnalysis> {
                    if (it.spec.symbol in currentSettings.trackedSymbols) 1 else 0
                }.thenByDescending { it.signalType.isActionable }
                    .thenByDescending { it.confidenceScore },
            )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val lastAnnouncedMap = mutableMapOf<String, Pair<SignalType, Long>>()
    private var scanJob: Job? = null
    private var autoPollingJob: Job? = null

    init {
        viewModelScope.launch {
            settings.collect { botSettings ->
                voiceManager.updateSpeechRate(botSettings.speechRate)
            }
        }
        triggerScan(speakAlerts = true, forceSummaryIfQuiet = false)
        startAutoPollingLoop()
    }

    private fun startAutoPollingLoop() {
        autoPollingJob?.cancel()
        autoPollingJob = viewModelScope.launch {
            while (true) {
                val currentSettings = settings.value
                val interval = currentSettings.scanIntervalSeconds.coerceIn(15, 300)
                if (currentSettings.autoScanEnabled) {
                    for (remaining in interval downTo 1) {
                        _uiState.value = _uiState.value.copy(secondsUntilNextScan = remaining)
                        delay(1000L)
                        if (!settings.value.autoScanEnabled) break
                    }
                    if (settings.value.autoScanEnabled) {
                        triggerScan(speakAlerts = true, forceSummaryIfQuiet = false)
                    }
                } else {
                    _uiState.value = _uiState.value.copy(secondsUntilNextScan = 0)
                    delay(1000L)
                }
            }
        }
    }

    fun triggerScan(
        speakAlerts: Boolean = true,
        forceSummaryIfQuiet: Boolean = false,
    ) {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isScanning = true, errorMessage = null)
            val currentSettings = settings.value
            val result = runCatching {
                repository.fetchMarketAnalyses(
                    coins = DefaultCoins.all,
                    settings = currentSettings,
                )
            }
            result.onSuccess { analyses ->
                val now = System.currentTimeMillis()
                _uiState.value = _uiState.value.copy(
                    isInitialLoading = false,
                    isScanning = false,
                    errorMessage = null,
                    allCoins = analyses,
                    lastScanMillis = now,
                    secondsUntilNextScan = currentSettings.scanIntervalSeconds,
                )
                handleNewSignals(
                    analyses = analyses,
                    currentSettings = currentSettings,
                    speakAlerts = speakAlerts,
                    forceSummaryIfQuiet = forceSummaryIfQuiet,
                )
            }.onFailure { throwable ->
                _uiState.value = _uiState.value.copy(
                    isInitialLoading = false,
                    isScanning = false,
                    errorMessage = throwable.localizedMessage
                        ?: "Canlı piyasa verileri alınamadı. İnternet bağlantınızı kontrol edin.",
                )
            }
        }
    }

    private suspend fun handleNewSignals(
        analyses: List<CoinAnalysis>,
        currentSettings: BotSettings,
        speakAlerts: Boolean,
        forceSummaryIfQuiet: Boolean,
    ) {
        val now = System.currentTimeMillis()
        val cooldownMillis = 5 * 60 * 1000L // 5 min cooldown per coin unless signal direction flips

        val trackedAnalyses = analyses.filter { it.spec.symbol in currentSettings.trackedSymbols }
        val candidates = trackedAnalyses.filter { coin ->
            when (coin.signalType) {
                SignalType.STRONG_BUY, SignalType.STRONG_SELL -> true
                SignalType.NEAR_BUY, SignalType.NEAR_SELL -> currentSettings.announceNearSignals
                SignalType.NEUTRAL -> false
            }
        }

        val triggeredAlerts = mutableListOf<CoinAnalysis>()
        for (coin in candidates) {
            val previous = lastAnnouncedMap[coin.spec.symbol]
            val shouldEmit = previous == null ||
                previous.first != coin.signalType ||
                (now - previous.second) >= cooldownMillis

            if (shouldEmit) {
                lastAnnouncedMap[coin.spec.symbol] = coin.signalType to now
                triggeredAlerts += coin
                if (coin.signalType.isActionable) {
                    repository.logSignal(coin, currentSettings.selectedTimeframe)
                    notificationHelper.postSignalNotification(coin)
                }
            }
        }

        if (speakAlerts && currentSettings.voiceAlertsEnabled) {
            if (triggeredAlerts.isNotEmpty()) {
                val combinedAnnouncement = triggeredAlerts.take(3).joinToString(" ") {
                    it.voiceAnnouncementTr
                }
                voiceManager.speak(
                    text = combinedAnnouncement,
                    playChime = currentSettings.chimeBeforeVoice,
                    vibrate = true,
                    interruptCurrent = false,
                )
            } else if (forceSummaryIfQuiet) {
                speakMarketSummary()
            }
        }
    }

    fun speakCoin(coin: CoinAnalysis) {
        voiceManager.speak(
            text = coin.voiceAnnouncementTr,
            playChime = settings.value.chimeBeforeVoice,
            vibrate = true,
            interruptCurrent = true,
        )
    }

    fun speakHistoryRecord(record: SignalAlertRecord) {
        voiceManager.speak(
            text = record.messageTr,
            playChime = settings.value.chimeBeforeVoice,
            vibrate = false,
            interruptCurrent = true,
        )
    }

    fun speakMarketSummary() {
        val coins = _uiState.value.allCoins
        if (coins.isEmpty()) {
            voiceManager.speak(
                text = "Piyasa verileri henüz yüklenmedi. Lütfen birkaç saniye sonra tekrar deneyin.",
                playChime = false,
                vibrate = false,
                interruptCurrent = true,
            )
            return
        }

        val strongBuys = coins.filter { it.signalType == SignalType.STRONG_BUY }
        val strongSells = coins.filter { it.signalType == SignalType.STRONG_SELL }
        val closestDip = coins.minByOrNull { it.distanceToBuyPercent }
        val closestTop = coins.minByOrNull { it.distanceToSellPercent }

        val sb = StringBuilder()
        sb.append("KriptoBot piyasa özeti. ")
        if (strongBuys.isNotEmpty()) {
            val names = strongBuys.take(3).joinToString(", ") { it.spec.nameTr }
            sb.append("Dip ve alış sinyali olan coinler: $names. ")
        } else if (closestDip != null) {
            sb.append("Dibe en yakın coin ${closestDip.spec.nameTr}, güncel fiyat ${SignalAnalyzer.formatPriceForSpeech(closestDip.currentPrice)}. ")
        }

        if (strongSells.isNotEmpty()) {
            val names = strongSells.take(3).joinToString(", ") { it.spec.nameTr }
            sb.append("Tavan ve satış sinyali olan coinler: $names. ")
        } else if (closestTop != null) {
            sb.append("Tavana en yakın coin ${closestTop.spec.nameTr}, satış hedefi ${SignalAnalyzer.formatPriceForSpeech(closestTop.sellPoint)}.")
        }

        voiceManager.speak(
            text = sb.toString(),
            playChime = settings.value.chimeBeforeVoice,
            vibrate = true,
            interruptCurrent = true,
        )
    }

    fun testVoice() {
        val btc = _uiState.value.allCoins.firstOrNull { it.spec.symbol == "BTCUSDT" }
        val sampleText = if (btc != null) {
            "Sesli uyarı testi başarılı. ${btc.voiceAnnouncementTr}"
        } else {
            "Sesli uyarı testi başarılı. KriptoBot dip ve tavan noktalarını sizin için takip ediyor."
        }
        voiceManager.speak(
            text = sampleText,
            playChime = settings.value.chimeBeforeVoice,
            vibrate = true,
            interruptCurrent = true,
        )
    }

    fun stopVoice() {
        voiceManager.stopSpeaking()
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun updateFilter(filter: SignalFilter) {
        _uiState.value = _uiState.value.copy(activeFilter = filter)
    }

    fun selectCoin(symbol: String?) {
        _uiState.value = _uiState.value.copy(selectedCoinSymbol = symbol)
    }

    fun setTimeframe(timeframe: Timeframe) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(selectedTimeframe = timeframe) }
            triggerScan(speakAlerts = false, forceSummaryIfQuiet = false)
        }
    }

    fun toggleVoiceAlerts(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(voiceAlertsEnabled = enabled) }
            if (!enabled) voiceManager.stopSpeaking()
        }
    }

    fun toggleAutoScan(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(autoScanEnabled = enabled) }
        }
    }

    fun toggleChime(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(chimeBeforeVoice = enabled) }
        }
    }

    fun toggleAnnounceNear(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(announceNearSignals = enabled) }
        }
    }

    fun updateScanInterval(seconds: Int) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(scanIntervalSeconds = seconds) }
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(speechRate = rate) }
        }
    }

    fun updateRsiThresholds(buyThreshold: Float, sellThreshold: Float) {
        viewModelScope.launch {
            prefsStore.updateSettings {
                it.copy(
                    rsiBuyThreshold = buyThreshold.coerceIn(18f, 45f),
                    rsiSellThreshold = sellThreshold.coerceIn(55f, 85f),
                )
            }
            triggerScan(speakAlerts = false, forceSummaryIfQuiet = false)
        }
    }

    fun toggleTrackedCoin(symbol: String) {
        viewModelScope.launch {
            prefsStore.updateSettings { current ->
                val updated = current.trackedSymbols.toMutableSet()
                if (symbol in updated) {
                    if (updated.size > 1) updated.remove(symbol)
                } else {
                    updated.add(symbol)
                }
                current.copy(trackedSymbols = updated)
            }
        }
    }

    fun toggleDarkTheme(dark: Boolean) {
        viewModelScope.launch {
            prefsStore.updateSettings { it.copy(darkTheme = dark) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.shutdown()
    }
}
