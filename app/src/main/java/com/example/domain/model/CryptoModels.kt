package com.example.domain.model

import androidx.compose.runtime.Immutable

enum class Timeframe(val apiInterval: String, val labelTr: String, val coingeckoDays: String) {
    M15("15m", "15dk", "1"),
    H1("1h", "1sa", "7"),
    H4("4h", "4sa", "14"),
    D1("1d", "1g", "30"),
}

enum class SignalType(val labelTr: String, val shortTag: String, val isActionable: Boolean) {
    STRONG_BUY("DİP • AL SİNYALİ", "DİP AL", true),
    NEAR_BUY("DİBE YAKIN", "DİP YAKIN", false),
    NEUTRAL("İZLEMEDE", "NÖTR", false),
    NEAR_SELL("TAVANA YAKIN", "TAVAN YAKIN", false),
    STRONG_SELL("TAVAN • SAT SİNYALİ", "TAVAN SAT", true),
}

enum class PivotKind {
    DIP,
    TAVAN,
}

@Immutable
data class CoinSpec(
    val symbol: String,
    val baseAsset: String,
    val nameTr: String,
    val coingeckoId: String,
)

@Immutable
data class CandleBar(
    val openTimeMillis: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
)

@Immutable
data class PivotMarker(
    val index: Int,
    val timestampMillis: Long,
    val price: Double,
    val kind: PivotKind,
)

@Immutable
data class BollingerSnapshot(
    val upper: Double,
    val middle: Double,
    val lower: Double,
)

@Immutable
data class CoinAnalysis(
    val spec: CoinSpec,
    val currentPrice: Double,
    val change24hPercent: Double,
    val high24h: Double,
    val low24h: Double,
    val volume24hUsdt: Double,
    val candles: List<CandleBar>,
    val pivots: List<PivotMarker>,
    val signalType: SignalType,
    val confidenceScore: Int,
    val rsi14: Double,
    val bollinger: BollingerSnapshot,
    val ema9: Double,
    val ema21: Double,
    val buyPoint: Double,
    val sellPoint: Double,
    val stopLossPoint: Double,
    val distanceToBuyPercent: Double,
    val distanceToSellPercent: Double,
    val positionInRange: Float, // 0f = at Dip/Buy, 1f = at Tavan/Sell
    val reasonTr: String,
    val voiceAnnouncementTr: String,
    val updatedAtMillis: Long,
)

@Immutable
data class BotSettings(
    val voiceAlertsEnabled: Boolean = true,
    val autoScanEnabled: Boolean = true,
    val chimeBeforeVoice: Boolean = true,
    val announceNearSignals: Boolean = false,
    val scanIntervalSeconds: Int = 30,
    val speechRate: Float = 1.0f,
    val rsiBuyThreshold: Float = 33f,
    val rsiSellThreshold: Float = 67f,
    val selectedTimeframe: Timeframe = Timeframe.H1,
    val trackedSymbols: Set<String> = DefaultCoins.all.map { it.symbol }.toSet(),
    val darkTheme: Boolean = true,
)

@Immutable
data class SignalAlertRecord(
    val id: Long = 0,
    val symbol: String,
    val coinName: String,
    val signalType: SignalType,
    val priceAtSignal: Double,
    val buyTarget: Double,
    val sellTarget: Double,
    val rsi: Double,
    val timeframeLabel: String,
    val messageTr: String,
    val timestampMillis: Long,
)

enum class SignalFilter(val labelTr: String) {
    ALL("Tümü"),
    BUY("Al / Dip"),
    SELL("Sat / Tavan"),
}

object DefaultCoins {
    val all: List<CoinSpec> = listOf(
        CoinSpec("BTCUSDT", "BTC", "Bitcoin", "bitcoin"),
        CoinSpec("ETHUSDT", "ETH", "Ethereum", "ethereum"),
        CoinSpec("SOLUSDT", "SOL", "Solana", "solana"),
        CoinSpec("BNBUSDT", "BNB", "BNB", "binancecoin"),
        CoinSpec("XRPUSDT", "XRP", "Ripple", "ripple"),
        CoinSpec("AVAXUSDT", "AVAX", "Avalanche", "avalanche-2"),
        CoinSpec("ADAUSDT", "ADA", "Cardano", "cardano"),
        CoinSpec("DOGEUSDT", "DOGE", "Dogecoin", "dogecoin"),
        CoinSpec("LINKUSDT", "LINK", "Chainlink", "chainlink"),
        CoinSpec("DOTUSDT", "DOT", "Polkadot", "polkadot"),
        CoinSpec("NEARUSDT", "NEAR", "NEAR Protocol", "near"),
        CoinSpec("SUIUSDT", "SUI", "Sui", "sui"),
    )
}
