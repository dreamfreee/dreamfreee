package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.analysis.SignalAnalyzer
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.Timeframe
import com.example.ui.components.DipTavanRangeBar
import com.example.ui.components.InteractiveSignalChart
import com.example.ui.components.SignalBadge
import com.example.ui.components.signalAccentColor
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralSell
import com.example.ui.theme.EmeraldBuy
import java.util.Locale

@Composable
fun CoinDetailScreen(
    coin: CoinAnalysis,
    selectedTimeframe: Timeframe,
    isTracked: Boolean,
    onTimeframeSelect: (Timeframe) -> Unit,
    onSpeakCoin: () -> Unit,
    onToggleTracked: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val accent = signalAccentColor(coin.signalType)

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        // Top navigation bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("detail_back_button")
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Geri dön",
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${coin.spec.nameTr} (${coin.spec.baseAsset}/USDT)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(2.dp))
                SignalBadge(signalType = coin.signalType)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = SignalAnalyzer.formatCompactPrice(coin.currentPrice),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = String.format(Locale.US, "%+.2f%% (24s)", coin.change24hPercent),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (coin.change24hPercent >= 0) EmeraldBuy else CoralSell,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Timeframe selector row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Timeframe.entries.forEach { tf ->
                val selected = selectedTimeframe == tf
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selected) AmberSignal.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surface,
                        )
                        .border(
                            1.dp,
                            if (selected) AmberSignal else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(10.dp),
                        )
                        .clickable { onTimeframeSelect(tf) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tf.labelTr,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) AmberSignal else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Interactive Candlestick + Bollinger + Dip/Tavan Pivot Chart
        InteractiveSignalChart(
            candles = coin.candles,
            pivots = coin.pivots,
            buyPoint = coin.buyPoint,
            sellPoint = coin.sellPoint,
            bollinger = coin.bollinger,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Actionable Buy / Sell / Stop-Loss Matrix
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Dip • Tavan ve Al • Sat Noktaları",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PriceLevelTile(
                        title = "Alış Noktası (Dip)",
                        price = SignalAnalyzer.formatCompactPrice(coin.buyPoint),
                        subtitle = String.format(Locale.US, "Dibe mesafe: %.2f%%", coin.distanceToBuyPercent),
                        color = EmeraldBuy,
                        modifier = Modifier.weight(1f),
                    )
                    PriceLevelTile(
                        title = "Satış Noktası (Tavan)",
                        price = SignalAnalyzer.formatCompactPrice(coin.sellPoint),
                        subtitle = String.format(Locale.US, "Hedef marj: +%.2f%%", coin.distanceToSellPercent),
                        color = CoralSell,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PriceLevelTile(
                        title = "Stop-Loss Koruması",
                        price = SignalAnalyzer.formatCompactPrice(coin.stopLossPoint),
                        subtitle = "Dip altı kırılım sınırı",
                        color = AmberSignal,
                        modifier = Modifier.weight(1f),
                    )
                    PriceLevelTile(
                        title = "Sinyal Güveni",
                        price = "%${coin.confidenceScore}",
                        subtitle = coin.signalType.shortTag,
                        color = accent,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                DipTavanRangeBar(
                    buyPoint = coin.buyPoint,
                    sellPoint = coin.sellPoint,
                    position = coin.positionInRange,
                    rsi = coin.rsi14,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Technical Indicators & Reason Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Teknik Analiz Özeti",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = coin.reasonTr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(12.dp))

                IndicatorRow("RSI (14)", String.format(Locale.US, "%.1f", coin.rsi14))
                IndicatorRow("Bollinger Alt / Üst", "${SignalAnalyzer.formatCompactPrice(coin.bollinger.lower)} / ${SignalAnalyzer.formatCompactPrice(coin.bollinger.upper)}")
                IndicatorRow("EMA 9 / EMA 21", if (coin.ema9 >= coin.ema21) "Pozitif Kesişim (Yukarı)" else "Negatif Baskı (Aşağı)")
                IndicatorRow("24s En Düşük / Yüksek", "${SignalAnalyzer.formatCompactPrice(coin.low24h)} / ${SignalAnalyzer.formatCompactPrice(coin.high24h)}")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Voice Bot Actions
        Button(
            onClick = onSpeakCoin,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("detail_speak_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldBuy),
        ) {
            Icon(
                imageVector = Icons.Rounded.RecordVoiceOver,
                contentDescription = null,
                tint = Color(0xFF06150E),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Bu Coini Sesli Oku",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF06150E),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onToggleTracked,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("detail_track_toggle"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(
                imageVector = if (isTracked) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = if (isTracked) EmeraldBuy else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isTracked) "Otomatik Sesli Takipte (Çıkar)" else "Otomatik Sesli Takibe Al",
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun PriceLevelTile(
    title: String,
    price: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.09f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = price,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IndicatorRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
