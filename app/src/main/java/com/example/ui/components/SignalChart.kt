package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.analysis.SignalAnalyzer
import com.example.domain.model.BollingerSnapshot
import com.example.domain.model.CandleBar
import com.example.domain.model.PivotKind
import com.example.domain.model.PivotMarker
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralSell
import com.example.ui.theme.CyanChart
import com.example.ui.theme.EmeraldBuy
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun InteractiveSignalChart(
    candles: List<CandleBar>,
    pivots: List<PivotMarker>,
    buyPoint: Double,
    sellPoint: Double,
    bollinger: BollingerSnapshot,
    modifier: Modifier = Modifier,
) {
    if (candles.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Grafik verisi yükleniyor...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    var selectedIndex by remember(candles) { mutableStateOf<Int?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceHighColor = MaterialTheme.colorScheme.surfaceVariant
    val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dateFormatter = remember { SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR")) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surfaceColor)
            .border(1.dp, outlineColor, RoundedCornerShape(20.dp))
            .padding(14.dp),
    ) {
        // Legend / Inspected candle bar header
        val inspected = selectedIndex?.let { candles.getOrNull(it) }
        if (inspected != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(surfaceHighColor)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateFormatter.format(Date(inspected.openTimeMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "A:${SignalAnalyzer.formatCompactPrice(inspected.open)}  K:${SignalAnalyzer.formatCompactPrice(inspected.close)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (inspected.close >= inspected.open) EmeraldBuy else CoralSell,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(color = EmeraldBuy, label = "Dip • AL")
                LegendDot(color = CoralSell, label = "Tavan • SAT")
                LegendDot(color = CyanChart, label = "Bollinger")
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Dokun & İncele",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .pointerInput(candles) {
                    detectTapGestures { offset ->
                        val step = size.width.toFloat() / max(1, candles.size)
                        val idx = (offset.x / step).toInt().coerceIn(0, candles.lastIndex)
                        selectedIndex = if (selectedIndex == idx) null else idx
                    }
                }
                .pointerInput(candles) {
                    detectDragGestures(
                        onDragEnd = { selectedIndex = null },
                        onDragCancel = { selectedIndex = null },
                    ) { change, _ ->
                        change.consume()
                        val step = size.width.toFloat() / max(1, candles.size)
                        selectedIndex = (change.position.x / step).toInt().coerceIn(0, candles.lastIndex)
                    }
                },
        ) {
            val topPad = 24.dp.toPx()
            val bottomPad = 24.dp.toPx()
            val rightAxisReserve = 4.dp.toPx()
            val chartWidth = size.width - rightAxisReserve
            val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(10f)

            val minLow = minOf(
                candles.minOf { it.low },
                buyPoint,
                bollinger.lower,
            )
            val maxHigh = maxOf(
                candles.maxOf { it.high },
                sellPoint,
                bollinger.upper,
            )
            val range = (maxHigh - minLow).coerceAtLeast(maxHigh * 0.004)
            val paddedMin = minLow - range * 0.06
            val paddedMax = maxHigh + range * 0.06
            val totalSpan = (paddedMax - paddedMin).coerceAtLeast(1e-9)

            fun priceToY(price: Double): Float {
                val ratio = ((price - paddedMin) / totalSpan).toFloat()
                return topPad + chartHeight * (1f - ratio)
            }

            // Grid lines
            val dashGrid = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
            for (g in 0..3) {
                val y = topPad + (chartHeight / 3f) * g
                drawLine(
                    color = outlineColor.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashGrid,
                )
            }

            // Bollinger band shaded zone
            val upperY = priceToY(bollinger.upper).coerceIn(topPad, topPad + chartHeight)
            val lowerY = priceToY(bollinger.lower).coerceIn(topPad, topPad + chartHeight)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CyanChart.copy(alpha = 0.08f),
                        CyanChart.copy(alpha = 0.02f),
                        CyanChart.copy(alpha = 0.08f),
                    ),
                    startY = upperY,
                    endY = lowerY,
                ),
                topLeft = Offset(0f, min(upperY, lowerY)),
                size = Size(chartWidth, kotlin.math.abs(lowerY - upperY)),
            )

            // Horizontal TAVAN / SAT line
            val sellY = priceToY(sellPoint).coerceIn(topPad, topPad + chartHeight)
            drawLine(
                color = CoralSell.copy(alpha = 0.85f),
                start = Offset(0f, sellY),
                end = Offset(chartWidth, sellY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
            )
            val sellLabel = textMeasurer.measure(
                text = "SAT ${SignalAnalyzer.formatCompactPrice(sellPoint)}",
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                ),
            )
            val sellBadgeW = sellLabel.size.width + 14.dp.toPx()
            val sellBadgeH = sellLabel.size.height + 6.dp.toPx()
            drawRoundRect(
                color = CoralSell.copy(alpha = 0.92f),
                topLeft = Offset(chartWidth - sellBadgeW, (sellY - sellBadgeH - 2.dp.toPx()).coerceAtLeast(0f)),
                size = Size(sellBadgeW, sellBadgeH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawText(
                textLayoutResult = sellLabel,
                topLeft = Offset(
                    chartWidth - sellBadgeW + 7.dp.toPx(),
                    (sellY - sellBadgeH - 2.dp.toPx()).coerceAtLeast(0f) + 3.dp.toPx(),
                ),
            )

            // Horizontal DIP / AL line
            val buyY = priceToY(buyPoint).coerceIn(topPad, topPad + chartHeight)
            drawLine(
                color = EmeraldBuy.copy(alpha = 0.85f),
                start = Offset(0f, buyY),
                end = Offset(chartWidth, buyY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
            )
            val buyLabel = textMeasurer.measure(
                text = "AL ${SignalAnalyzer.formatCompactPrice(buyPoint)}",
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF06150E),
                ),
            )
            val buyBadgeW = buyLabel.size.width + 14.dp.toPx()
            val buyBadgeH = buyLabel.size.height + 6.dp.toPx()
            val buyBadgeY = (buyY + 3.dp.toPx()).coerceAtMost(size.height - buyBadgeH)
            drawRoundRect(
                color = EmeraldBuy.copy(alpha = 0.95f),
                topLeft = Offset(chartWidth - buyBadgeW, buyBadgeY),
                size = Size(buyBadgeW, buyBadgeH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawText(
                textLayoutResult = buyLabel,
                topLeft = Offset(
                    chartWidth - buyBadgeW + 7.dp.toPx(),
                    buyBadgeY + 3.dp.toPx(),
                ),
            )

            // Candlesticks + Close smooth line overlay
            val stepX = chartWidth / candles.size.toFloat()
            val candleWidth = (stepX * 0.56f).coerceIn(2.5.dp.toPx(), 10.dp.toPx())
            val linePath = Path()

            candles.forEachIndexed { index, bar ->
                val centerX = stepX * index + stepX / 2f
                val openY = priceToY(bar.open)
                val closeY = priceToY(bar.close)
                val highY = priceToY(bar.high)
                val lowY = priceToY(bar.low)
                val isBullish = bar.close >= bar.open
                val barColor = if (isBullish) EmeraldBuy else CoralSell

                if (index == 0) {
                    linePath.moveTo(centerX, closeY)
                } else {
                    linePath.lineTo(centerX, closeY)
                }

                // Wick
                drawLine(
                    color = barColor.copy(alpha = 0.75f),
                    start = Offset(centerX, highY),
                    end = Offset(centerX, lowY),
                    strokeWidth = 1.4.dp.toPx(),
                )

                // Body
                val bodyTop = min(openY, closeY)
                val bodyHeight = max(2.dp.toPx(), kotlin.math.abs(closeY - openY))
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(centerX - candleWidth / 2f, bodyTop),
                    size = Size(candleWidth, bodyHeight),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                )
            }

            // Subtle trendline over closes
            drawPath(
                path = linePath,
                color = labelTextColor.copy(alpha = 0.25f),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Plot DIP & TAVAN swing pivot markers directly on chart
            pivots.forEach { marker ->
                val cx = stepX * marker.index + stepX / 2f
                val cy = priceToY(marker.price)
                val isDip = marker.kind == PivotKind.DIP
                val dotColor = if (isDip) EmeraldBuy else CoralSell
                val tag = if (isDip) "DİP" else "TAVAN"

                drawCircle(
                    color = dotColor.copy(alpha = 0.28f),
                    radius = 8.dp.toPx(),
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = dotColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(cx, cy),
                )

                val measuredTag = textMeasurer.measure(
                    text = tag,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDip) Color(0xFF06150E) else Color.White,
                    ),
                )
                val pillW = measuredTag.size.width + 8.dp.toPx()
                val pillH = measuredTag.size.height + 4.dp.toPx()
                val pillX = (cx - pillW / 2f).coerceIn(0f, chartWidth - pillW)
                val pillY = if (isDip) {
                    (cy + 8.dp.toPx()).coerceAtMost(size.height - pillH)
                } else {
                    (cy - pillH - 8.dp.toPx()).coerceAtLeast(0f)
                }

                drawRoundRect(
                    color = dotColor,
                    topLeft = Offset(pillX, pillY),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                drawText(
                    textLayoutResult = measuredTag,
                    topLeft = Offset(pillX + 4.dp.toPx(), pillY + 2.dp.toPx()),
                )
            }

            // Selected crosshair
            selectedIndex?.let { idx ->
                val bar = candles.getOrNull(idx) ?: return@let
                val cx = stepX * idx + stepX / 2f
                val cy = priceToY(bar.close)
                drawLine(
                    color = AmberSignal.copy(alpha = 0.8f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                )
                drawCircle(
                    color = AmberSignal,
                    radius = 5.dp.toPx(),
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

@Composable
fun MiniSparklineChart(
    candles: List<CandleBar>,
    buyPoint: Double,
    sellPoint: Double,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (candles.size < 2) return@Canvas
        val closes = candles.takeLast(28).map { it.close }
        val minVal = min(closes.min(), buyPoint)
        val maxVal = max(closes.max(), sellPoint)
        val span = (maxVal - minVal).coerceAtLeast(1e-9)

        val path = Path()
        val fillPath = Path()
        val stepX = size.width / (closes.size - 1).coerceAtLeast(1)

        closes.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = size.height * (1f - ((value - minVal) / span).toFloat())
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == closes.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
            ),
        )
        drawPath(
            path = path,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
