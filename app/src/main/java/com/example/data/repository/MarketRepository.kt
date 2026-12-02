package com.example.data.repository

import com.example.data.local.SignalHistoryDao
import com.example.data.local.SignalHistoryEntity
import com.example.data.remote.BinanceMarketApi
import com.example.data.remote.MarketNetworkClient
import com.example.domain.analysis.SignalAnalyzer
import com.example.domain.model.BotSettings
import com.example.domain.model.CandleBar
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.CoinSpec
import com.example.domain.model.DefaultCoins
import com.example.domain.model.SignalAlertRecord
import com.example.domain.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MarketRepository(
    private val signalHistoryDao: SignalHistoryDao,
) {
    val signalHistoryFlow: Flow<List<SignalAlertRecord>> =
        signalHistoryDao.observeHistory().map { list -> list.map { it.toDomain() } }

    suspend fun fetchMarketAnalyses(
        coins: List<CoinSpec> = DefaultCoins.all,
        settings: BotSettings,
    ): List<CoinAnalysis> = withContext(Dispatchers.IO) {
        // Primary: Binance Vision public market data mirror; Fallback 1: Binance Main; Fallback 2: CoinGecko
        runCatching {
            fetchFromBinance(MarketNetworkClient.binanceVisionApi, coins, settings)
        }.recoverCatching {
            fetchFromBinance(MarketNetworkClient.binanceMainApi, coins, settings)
        }.recoverCatching {
            fetchFromCoinGecko(coins, settings)
        }.getOrThrow()
    }

    private suspend fun fetchFromBinance(
        api: BinanceMarketApi,
        coins: List<CoinSpec>,
        settings: BotSettings,
    ): List<CoinAnalysis> = coroutineScope {
        val symbolsParam = coins.joinToString(prefix = "[", postfix = "]") { "\"${it.symbol}\"" }
        val tickers = api.getTickers24h(symbolsParam).associateBy { it.symbol }

        val klinesJobs = coins.map { spec ->
            async {
                val rawKlines = api.getKlines(
                    symbol = spec.symbol,
                    interval = settings.selectedTimeframe.apiInterval,
                    limit = 64,
                )
                val candles = rawKlines.mapNotNull { row -> parseBinanceKline(row) }
                spec to candles
            }
        }

        val klinesBySymbol = klinesJobs.awaitAll().toMap()

        coins.mapNotNull { spec ->
            val ticker = tickers[spec.symbol] ?: return@mapNotNull null
            val candles = klinesBySymbol[spec].orEmpty()
            val lastPrice = ticker.lastPrice.toDoubleOrNull() ?: candles.lastOrNull()?.close ?: return@mapNotNull null
            val changePct = ticker.priceChangePercent.toDoubleOrNull() ?: 0.0
            val high24h = ticker.highPrice.toDoubleOrNull() ?: lastPrice
            val low24h = ticker.lowPrice.toDoubleOrNull() ?: lastPrice
            val quoteVol = ticker.quoteVolume.toDoubleOrNull() ?: 0.0

            SignalAnalyzer.analyze(
                spec = spec,
                currentPrice = lastPrice,
                change24hPercent = changePct,
                high24h = high24h,
                low24h = low24h,
                volume24hUsdt = quoteVol,
                candles = candles,
                rsiBuyThreshold = settings.rsiBuyThreshold,
                rsiSellThreshold = settings.rsiSellThreshold,
            )
        }
    }

    private suspend fun fetchFromCoinGecko(
        coins: List<CoinSpec>,
        settings: BotSettings,
    ): List<CoinAnalysis> = coroutineScope {
        val idsParam = coins.joinToString(",") { it.coingeckoId }
        val markets = MarketNetworkClient.coinGeckoApi.getMarkets(ids = idsParam).associateBy { it.id }

        val ohlcJobs = coins.map { spec ->
            async {
                val rawOhlc = runCatching {
                    MarketNetworkClient.coinGeckoApi.getOhlc(
                        id = spec.coingeckoId,
                        days = settings.selectedTimeframe.coingeckoDays,
                    )
                }.getOrDefault(emptyList())
                val candles = rawOhlc.mapNotNull { row ->
                    if (row.size >= 5) {
                        CandleBar(
                            openTimeMillis = row[0].toLong(),
                            open = row[1],
                            high = row[2],
                            low = row[3],
                            close = row[4],
                            volume = 0.0,
                        )
                    } else null
                }
                spec to candles
            }
        }

        val candlesByCoin = ohlcJobs.awaitAll().toMap()

        coins.mapNotNull { spec ->
            val market = markets[spec.coingeckoId] ?: return@mapNotNull null
            val candles = candlesByCoin[spec].orEmpty()
            val currentPrice = market.currentPrice
            val high24h = market.high24h ?: currentPrice
            val low24h = market.low24h ?: currentPrice

            SignalAnalyzer.analyze(
                spec = spec,
                currentPrice = currentPrice,
                change24hPercent = market.priceChangePercent24h ?: 0.0,
                high24h = high24h,
                low24h = low24h,
                volume24hUsdt = market.totalVolume ?: 0.0,
                candles = candles,
                rsiBuyThreshold = settings.rsiBuyThreshold,
                rsiSellThreshold = settings.rsiSellThreshold,
            )
        }
    }

    private fun parseBinanceKline(row: List<Any>): CandleBar? {
        if (row.size < 6) return null
        val openTime = (row[0] as? Number)?.toLong() ?: row[0].toString().toDoubleOrNull()?.toLong() ?: return null
        val open = row[1].toString().toDoubleOrNull() ?: return null
        val high = row[2].toString().toDoubleOrNull() ?: return null
        val low = row[3].toString().toDoubleOrNull() ?: return null
        val close = row[4].toString().toDoubleOrNull() ?: return null
        val volume = row[5].toString().toDoubleOrNull() ?: 0.0
        return CandleBar(openTime, open, high, low, close, volume)
    }

    suspend fun logSignal(analysis: CoinAnalysis, timeframe: Timeframe) {
        signalHistoryDao.insert(
            SignalHistoryEntity(
                symbol = analysis.spec.symbol,
                coinName = analysis.spec.nameTr,
                signalTypeName = analysis.signalType.name,
                priceAtSignal = analysis.currentPrice,
                buyTarget = analysis.buyPoint,
                sellTarget = analysis.sellPoint,
                rsi = analysis.rsi14,
                timeframeLabel = timeframe.labelTr,
                messageTr = analysis.voiceAnnouncementTr,
                timestampMillis = analysis.updatedAtMillis,
            ),
        )
    }

    suspend fun clearHistory() {
        signalHistoryDao.clearAll()
    }
}
