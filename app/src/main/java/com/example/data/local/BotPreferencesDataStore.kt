package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.BotSettings
import com.example.domain.model.DefaultCoins
import com.example.domain.model.Timeframe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.botDataStore: DataStore<Preferences> by preferencesDataStore(name = "kriptobot_settings")

class BotPreferencesDataStore(private val context: Context) {

    private object Keys {
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val AUTO_SCAN_ENABLED = booleanPreferencesKey("auto_scan_enabled")
        val CHIME_ENABLED = booleanPreferencesKey("chime_enabled")
        val ANNOUNCE_NEAR = booleanPreferencesKey("announce_near")
        val SCAN_INTERVAL_SEC = intPreferencesKey("scan_interval_sec")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val RSI_BUY_THRESHOLD = floatPreferencesKey("rsi_buy_threshold")
        val RSI_SELL_THRESHOLD = floatPreferencesKey("rsi_sell_threshold")
        val TIMEFRAME = stringPreferencesKey("timeframe")
        val TRACKED_SYMBOLS = stringSetPreferencesKey("tracked_symbols")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    private val defaultTracked = DefaultCoins.all.map { it.symbol }.toSet()

    val settingsFlow: Flow<BotSettings> = context.botDataStore.data.map { prefs ->
        val tfName = prefs[Keys.TIMEFRAME] ?: Timeframe.H1.name
        val timeframe = runCatching { Timeframe.valueOf(tfName) }.getOrDefault(Timeframe.H1)
        BotSettings(
            voiceAlertsEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
            autoScanEnabled = prefs[Keys.AUTO_SCAN_ENABLED] ?: true,
            chimeBeforeVoice = prefs[Keys.CHIME_ENABLED] ?: true,
            announceNearSignals = prefs[Keys.ANNOUNCE_NEAR] ?: false,
            scanIntervalSeconds = prefs[Keys.SCAN_INTERVAL_SEC] ?: 30,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            rsiBuyThreshold = prefs[Keys.RSI_BUY_THRESHOLD] ?: 33f,
            rsiSellThreshold = prefs[Keys.RSI_SELL_THRESHOLD] ?: 67f,
            selectedTimeframe = timeframe,
            trackedSymbols = prefs[Keys.TRACKED_SYMBOLS]?.takeIf { it.isNotEmpty() } ?: defaultTracked,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
        )
    }

    suspend fun updateSettings(transform: (BotSettings) -> BotSettings) {
        context.botDataStore.edit { prefs ->
            val currentTf = runCatching {
                Timeframe.valueOf(prefs[Keys.TIMEFRAME] ?: Timeframe.H1.name)
            }.getOrDefault(Timeframe.H1)

            val current = BotSettings(
                voiceAlertsEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
                autoScanEnabled = prefs[Keys.AUTO_SCAN_ENABLED] ?: true,
                chimeBeforeVoice = prefs[Keys.CHIME_ENABLED] ?: true,
                announceNearSignals = prefs[Keys.ANNOUNCE_NEAR] ?: false,
                scanIntervalSeconds = prefs[Keys.SCAN_INTERVAL_SEC] ?: 30,
                speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
                rsiBuyThreshold = prefs[Keys.RSI_BUY_THRESHOLD] ?: 33f,
                rsiSellThreshold = prefs[Keys.RSI_SELL_THRESHOLD] ?: 67f,
                selectedTimeframe = currentTf,
                trackedSymbols = prefs[Keys.TRACKED_SYMBOLS]?.takeIf { it.isNotEmpty() } ?: defaultTracked,
                darkTheme = prefs[Keys.DARK_THEME] ?: true,
            )
            val updated = transform(current)
            prefs[Keys.VOICE_ENABLED] = updated.voiceAlertsEnabled
            prefs[Keys.AUTO_SCAN_ENABLED] = updated.autoScanEnabled
            prefs[Keys.CHIME_ENABLED] = updated.chimeBeforeVoice
            prefs[Keys.ANNOUNCE_NEAR] = updated.announceNearSignals
            prefs[Keys.SCAN_INTERVAL_SEC] = updated.scanIntervalSeconds
            prefs[Keys.SPEECH_RATE] = updated.speechRate
            prefs[Keys.RSI_BUY_THRESHOLD] = updated.rsiBuyThreshold
            prefs[Keys.RSI_SELL_THRESHOLD] = updated.rsiSellThreshold
            prefs[Keys.TIMEFRAME] = updated.selectedTimeframe.name
            prefs[Keys.TRACKED_SYMBOLS] = updated.trackedSymbols
            prefs[Keys.DARK_THEME] = updated.darkTheme
        }
    }
}
