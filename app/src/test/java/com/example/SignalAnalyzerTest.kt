package com.example

import com.example.domain.analysis.SignalAnalyzer
import com.example.domain.model.CandleBar
import com.example.domain.model.CoinSpec
import com.example.domain.model.PivotKind
import com.example.domain.model.SignalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalAnalyzerTest {

    private val btcSpec = CoinSpec("BTCUSDT", "BTC", "Bitcoin", "bitcoin")

    @Test
    fun `detects strong buy signal on oversold dip`() {
        val candles = (0 until 40).map { i ->
            val close = 100.0 - i * 1.4
            CandleBar(
                openTimeMillis = i * 60_000L,
                open = close + 0.5,
                high = close + 0.8,
                low = close - 0.5,
                close = close,
                volume = 1000.0,
            )
        }
        val latest = candles.last().close
        val result = SignalAnalyzer.analyze(
            spec = btcSpec,
            currentPrice = latest,
            change24hPercent = -12.0,
            high24h = 102.0,
            low24h = latest,
            volume24hUsdt = 10_000_000.0,
            candles = candles,
            rsiBuyThreshold = 33f,
            rsiSellThreshold = 67f,
        )

        assertTrue("RSI should be oversold, was ${result.rsi14}", result.rsi14 < 33.0)
        assertEquals(SignalType.STRONG_BUY, result.signalType)
        assertTrue(result.sellPoint > result.currentPrice)
        assertTrue(result.voiceAnnouncementTr.contains("AL sinyali"))
    }

    @Test
    fun `detects strong sell signal on overbought top`() {
        val candles = (0 until 40).map { i ->
            val close = 50.0 + i * 1.6
            CandleBar(
                openTimeMillis = i * 60_000L,
                open = close - 0.5,
                high = close + 0.6,
                low = close - 0.8,
                close = close,
                volume = 1000.0,
            )
        }
        val latest = candles.last().close
        val result = SignalAnalyzer.analyze(
            spec = btcSpec,
            currentPrice = latest,
            change24hPercent = 14.5,
            high24h = latest,
            low24h = 49.0,
            volume24hUsdt = 10_000_000.0,
            candles = candles,
            rsiBuyThreshold = 33f,
            rsiSellThreshold = 67f,
        )

        assertTrue("RSI should be overbought, was ${result.rsi14}", result.rsi14 > 67.0)
        assertEquals(SignalType.STRONG_SELL, result.signalType)
        assertTrue(result.buyPoint < result.currentPrice)
        assertTrue(result.voiceAnnouncementTr.contains("SAT sinyali"))
    }

    @Test
    fun `detects alternating dip and tavan swing pivots`() {
        val prices = listOf(
            100.0, 98.0, 96.0, 92.0, 95.0, 98.0, 102.0,
            108.0, 115.0, 110.0, 106.0, 102.0, 97.0, 90.0,
            94.0, 99.0, 103.0, 106.0, 104.0, 101.0,
        )
        val candles = prices.mapIndexed { idx, p ->
            CandleBar(
                openTimeMillis = idx * 60_000L,
                open = p,
                high = p + 1.0,
                low = p - 1.0,
                close = p,
                volume = 500.0,
            )
        }

        val pivots = SignalAnalyzer.detectSwingPivots(candles, window = 3)
        assertTrue(pivots.any { it.kind == PivotKind.DIP })
        assertTrue(pivots.any { it.kind == PivotKind.TAVAN })
    }
}
