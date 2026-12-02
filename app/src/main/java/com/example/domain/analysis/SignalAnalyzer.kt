package com.example.domain.analysis

import com.example.domain.model.BollingerSnapshot
import com.example.domain.model.CandleBar
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.CoinSpec
import com.example.domain.model.PivotKind
import com.example.domain.model.PivotMarker
import com.example.domain.model.SignalType
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

object SignalAnalyzer {

    fun analyze(
        spec: CoinSpec,
        currentPrice: Double,
        change24hPercent: Double,
        high24h: Double,
        low24h: Double,
        volume24hUsdt: Double,
        candles: List<CandleBar>,
        rsiBuyThreshold: Float,
        rsiSellThreshold: Float,
    ): CoinAnalysis {
        val closes = candles.map { it.close }
        val rsi = computeRsi14(closes)
        val bollinger = computeBollinger20(closes, currentPrice)
        val ema9 = computeEma(closes, 9)
        val ema21 = computeEma(closes, 21)
        val pivots = detectSwingPivots(candles)

        val recentDipPivot = pivots.lastOrNull { it.kind == PivotKind.DIP }?.price
        val recentTavanPivot = pivots.lastOrNull { it.kind == PivotKind.TAVAN }?.price

        val periodLow = candles.minOfOrNull { it.low } ?: low24h
        val periodHigh = candles.maxOfOrNull { it.high } ?: high24h

        // Combine swing pivots, Bollinger bands, and period extremes for actionable Al/Sat levels
        val rawBuyPoint = listOfNotNull(
            recentDipPivot,
            bollinger.lower,
            periodLow,
        ).let { candidates ->
            // Pick the strongest realistic support at or below current price (or nearest lower band)
            val below = candidates.filter { it <= currentPrice * 1.005 }
            if (below.isNotEmpty()) below.max() else candidates.min()
        }

        val rawSellPoint = listOfNotNull(
            recentTavanPivot,
            bollinger.upper,
            periodHigh,
        ).let { candidates ->
            val above = candidates.filter { it >= currentPrice * 0.995 }
            if (above.isNotEmpty()) above.min() else candidates.max()
        }

        val buyPoint = min(rawBuyPoint, currentPrice * 0.998).coerceAtLeast(periodLow * 0.98)
        val sellPoint = max(rawSellPoint, currentPrice * 1.002).coerceAtMost(periodHigh * 1.03)
        val stopLossPoint = (buyPoint * 0.968).coerceAtLeast(periodLow * 0.95)

        val span = (sellPoint - buyPoint).coerceAtLeast(currentPrice * 0.005)
        val positionInRange = ((currentPrice - buyPoint) / span).toFloat().coerceIn(0f, 1f)

        val distToBuyPct = ((currentPrice - buyPoint) / currentPrice) * 100.0
        val distToSellPct = ((sellPoint - currentPrice) / currentPrice) * 100.0

        val isAtLowerBand = currentPrice <= bollinger.lower * 1.006
        val isAtUpperBand = currentPrice >= bollinger.upper * 0.994
        val bullishEmaCross = ema9 > ema21
        val bearishEmaCross = ema9 < ema21

        val (signalType, confidence, reasonTr) = classifySignal(
            currentPrice = currentPrice,
            rsi = rsi,
            rsiBuyThreshold = rsiBuyThreshold.toDouble(),
            rsiSellThreshold = rsiSellThreshold.toDouble(),
            isAtLowerBand = isAtLowerBand,
            isAtUpperBand = isAtUpperBand,
            distToBuyPct = distToBuyPct,
            distToSellPct = distToSellPct,
            bullishEmaCross = bullishEmaCross,
            bearishEmaCross = bearishEmaCross,
            buyPoint = buyPoint,
            sellPoint = sellPoint,
        )

        val voiceMsg = buildVoiceMessage(
            spec = spec,
            signalType = signalType,
            currentPrice = currentPrice,
            rsi = rsi,
            buyPoint = buyPoint,
            sellPoint = sellPoint,
        )

        return CoinAnalysis(
            spec = spec,
            currentPrice = currentPrice,
            change24hPercent = change24hPercent,
            high24h = high24h,
            low24h = low24h,
            volume24hUsdt = volume24hUsdt,
            candles = candles,
            pivots = pivots,
            signalType = signalType,
            confidenceScore = confidence,
            rsi14 = rsi,
            bollinger = bollinger,
            ema9 = ema9,
            ema21 = ema21,
            buyPoint = buyPoint,
            sellPoint = sellPoint,
            stopLossPoint = stopLossPoint,
            distanceToBuyPercent = distToBuyPct,
            distanceToSellPercent = distToSellPct,
            positionInRange = positionInRange,
            reasonTr = reasonTr,
            voiceAnnouncementTr = voiceMsg,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    private fun classifySignal(
        currentPrice: Double,
        rsi: Double,
        rsiBuyThreshold: Double,
        rsiSellThreshold: Double,
        isAtLowerBand: Boolean,
        isAtUpperBand: Boolean,
        distToBuyPct: Double,
        distToSellPct: Double,
        bullishEmaCross: Boolean,
        bearishEmaCross: Boolean,
        buyPoint: Double,
        sellPoint: Double,
    ): Triple<SignalType, Int, String> {
        var buyScore = 0
        var sellScore = 0
        val buyReasons = mutableListOf<String>()
        val sellReasons = mutableListOf<String>()

        if (rsi <= rsiBuyThreshold) {
            buyScore += 45
            buyReasons += "RSI ${rsi.toInt()} aşırı satım (dip) bölgesinde"
        } else if (rsi <= rsiBuyThreshold + 7.0) {
            buyScore += 22
            buyReasons += "RSI ${rsi.toInt()} dip sınırına yaklaşıyor"
        }

        if (rsi >= rsiSellThreshold) {
            sellScore += 45
            sellReasons += "RSI ${rsi.toInt()} aşırı alım (tavan) bölgesinde"
        } else if (rsi >= rsiSellThreshold - 7.0) {
            sellScore += 22
            sellReasons += "RSI ${rsi.toInt()} tavan sınırına yaklaşıyor"
        }

        if (isAtLowerBand) {
            buyScore += 30
            buyReasons += "Fiyat alt Bollinger bandına temas etti"
        }
        if (isAtUpperBand) {
            sellScore += 30
            sellReasons += "Fiyat üst Bollinger bandına temas etti"
        }

        if (distToBuyPct <= 1.2) {
            buyScore += 25
            buyReasons += "Dip destek seviyesi (${formatCompactPrice(buyPoint)}) üzerinde"
        } else if (distToBuyPct <= 2.8) {
            buyScore += 12
        }

        if (distToSellPct <= 1.2) {
            sellScore += 25
            sellReasons += "Tavan direnç seviyesi (${formatCompactPrice(sellPoint)}) test ediliyor"
        } else if (distToSellPct <= 2.8) {
            sellScore += 12
        }

        if (bullishEmaCross && buyScore > 0) buyScore += 10
        if (bearishEmaCross && sellScore > 0) sellScore += 10

        return when {
            buyScore >= 50 && buyScore >= sellScore -> Triple(
                SignalType.STRONG_BUY,
                buyScore.coerceIn(60, 98),
                buyReasons.joinToString(" • ").ifEmpty { "Güçlü dip dönüşü tespit edildi." },
            )
            sellScore >= 50 && sellScore > buyScore -> Triple(
                SignalType.STRONG_SELL,
                sellScore.coerceIn(60, 98),
                sellReasons.joinToString(" • ").ifEmpty { "Tavan direncinde kâr alımı sinyali." },
            )
            buyScore >= 25 && buyScore >= sellScore -> Triple(
                SignalType.NEAR_BUY,
                (buyScore + 25).coerceIn(45, 78),
                buyReasons.joinToString(" • ").ifEmpty { "Fiyat alış bölgesine yaklaşıyor." },
            )
            sellScore >= 25 && sellScore > buyScore -> Triple(
                SignalType.NEAR_SELL,
                (sellScore + 25).coerceIn(45, 78),
                sellReasons.joinToString(" • ").ifEmpty { "Fiyat satış bölgesine yaklaşıyor." },
            )
            else -> Triple(
                SignalType.NEUTRAL,
                40,
                "Fiyat dip (${formatCompactPrice(buyPoint)}) ile tavan (${formatCompactPrice(sellPoint)}) arasında dengeli seyrediyor.",
            )
        }
    }

    fun computeRsi14(closes: List<Double>, period: Int = 14): Double {
        if (closes.size <= period) return 50.0
        var avgGain = 0.0
        var avgLoss = 0.0
        for (i in 1..period) {
            val delta = closes[i] - closes[i - 1]
            if (delta >= 0) avgGain += delta else avgLoss += abs(delta)
        }
        avgGain /= period
        avgLoss /= period

        for (i in (period + 1) until closes.size) {
            val delta = closes[i] - closes[i - 1]
            val gain = if (delta >= 0) delta else 0.0
            val loss = if (delta < 0) abs(delta) else 0.0
            avgGain = ((avgGain * (period - 1)) + gain) / period
            avgLoss = ((avgLoss * (period - 1)) + loss) / period
        }

        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(0.0, 100.0)
    }

    fun computeBollinger20(closes: List<Double>, fallbackPrice: Double, period: Int = 20): BollingerSnapshot {
        if (closes.isEmpty()) {
            return BollingerSnapshot(fallbackPrice * 1.03, fallbackPrice, fallbackPrice * 0.97)
        }
        val window = closes.takeLast(min(period, closes.size))
        val mean = window.average()
        val variance = window.sumOf { (it - mean).pow(2) } / window.size
        val stdDev = sqrt(variance)
        return BollingerSnapshot(
            upper = mean + 2.0 * stdDev,
            middle = mean,
            lower = (mean - 2.0 * stdDev).coerceAtLeast(0.0),
        )
    }

    fun computeEma(closes: List<Double>, period: Int): Double {
        if (closes.isEmpty()) return 0.0
        val k = 2.0 / (period + 1)
        var ema = closes.first()
        for (i in 1 until closes.size) {
            ema = closes[i] * k + ema * (1.0 - k)
        }
        return ema
    }

    fun detectSwingPivots(candles: List<CandleBar>, window: Int = 3): List<PivotMarker> {
        if (candles.size < window * 2 + 1) return emptyList()
        val rawMarkers = mutableListOf<PivotMarker>()

        for (i in window until (candles.size - window)) {
            val current = candles[i]
            var isDip = true
            var isTavan = true
            for (offset in 1..window) {
                if (candles[i - offset].low < current.low || candles[i + offset].low < current.low) {
                    isDip = false
                }
                if (candles[i - offset].high > current.high || candles[i + offset].high > current.high) {
                    isTavan = false
                }
            }
            if (isDip) {
                rawMarkers += PivotMarker(i, current.openTimeMillis, current.low, PivotKind.DIP)
            }
            if (isTavan) {
                rawMarkers += PivotMarker(i, current.openTimeMillis, current.high, PivotKind.TAVAN)
            }
        }

        // Filter out back-to-back markers of the same kind so the chart stays crisp and readable
        val filtered = mutableListOf<PivotMarker>()
        for (marker in rawMarkers) {
            val last = filtered.lastOrNull()
            if (last == null || last.kind != marker.kind) {
                filtered += marker
            } else {
                val replaceLast = when (marker.kind) {
                    PivotKind.DIP -> marker.price < last.price
                    PivotKind.TAVAN -> marker.price > last.price
                }
                if (replaceLast) {
                    filtered[filtered.lastIndex] = marker
                }
            }
        }
        return filtered.takeLast(8)
    }

    fun buildVoiceMessage(
        spec: CoinSpec,
        signalType: SignalType,
        currentPrice: Double,
        rsi: Double,
        buyPoint: Double,
        sellPoint: Double,
    ): String {
        val priceText = formatPriceForSpeech(currentPrice)
        val buyText = formatPriceForSpeech(buyPoint)
        val sellText = formatPriceForSpeech(sellPoint)
        val rsiInt = rsi.toInt()

        return when (signalType) {
            SignalType.STRONG_BUY ->
                "Dikkat! ${spec.nameTr} dip bölgesinde, AL sinyali oluştu. Güncel fiyat $priceText. RSI $rsiInt. Hedef satış noktası $sellText."
            SignalType.NEAR_BUY ->
                "${spec.nameTr} dip alış noktasına yaklaşıyor. Güncel fiyat $priceText. Alış hedefi $buyText, RSI $rsiInt."
            SignalType.STRONG_SELL ->
                "Uyarı! ${spec.nameTr} tavan direncine ulaştı, SAT sinyali aktif. Güncel fiyat $priceText. RSI $rsiInt. Destek alış noktası $buyText."
            SignalType.NEAR_SELL ->
                "${spec.nameTr} tavan satış bölgesine yaklaşıyor. Güncel fiyat $priceText. Satış hedefi $sellText, RSI $rsiInt."
            SignalType.NEUTRAL ->
                "${spec.nameTr} şu an $priceText seviyesinde izlemede. Dip alış noktası $buyText, tavan satış noktası $sellText."
        }
    }

    fun formatCompactPrice(price: Double): String = when {
        price >= 1000.0 -> String.format(Locale.US, "$%,.0f", price)
        price >= 10.0 -> String.format(Locale.US, "$%,.2f", price)
        price >= 1.0 -> String.format(Locale.US, "$%.3f", price)
        else -> String.format(Locale.US, "$%.4f", price)
    }

    fun formatPriceForSpeech(price: Double): String = when {
        price >= 1000.0 -> "${price.toLong()} dolar"
        price >= 10.0 -> String.format(Locale("tr", "TR"), "%.2f dolar", price)
        price >= 1.0 -> String.format(Locale("tr", "TR"), "%.3f dolar", price)
        else -> String.format(Locale("tr", "TR"), "%.4f dolar", price)
    }
}
