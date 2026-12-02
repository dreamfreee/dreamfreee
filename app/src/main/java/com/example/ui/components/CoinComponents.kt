package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.analysis.SignalAnalyzer
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.SignalType
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralOnContainer
import com.example.ui.theme.CoralSell
import com.example.ui.theme.CoralSellContainer
import com.example.ui.theme.EmeraldBuy
import com.example.ui.theme.EmeraldBuyContainer
import com.example.ui.theme.EmeraldOnContainer
import java.util.Locale

@Composable
fun signalAccentColor(signalType: SignalType): Color = when (signalType) {
    SignalType.STRONG_BUY, SignalType.NEAR_BUY -> EmeraldBuy
    SignalType.STRONG_SELL, SignalType.NEAR_SELL -> CoralSell
    SignalType.NEUTRAL -> AmberSignal
}

@Composable
fun SignalBadge(signalType: SignalType, modifier: Modifier = Modifier) {
    val (bgColor, textColor) = when (signalType) {
        SignalType.STRONG_BUY -> EmeraldBuy to Color(0xFF051810)
        SignalType.NEAR_BUY -> EmeraldBuyContainer to EmeraldOnContainer
        SignalType.STRONG_SELL -> CoralSell to Color.White
        SignalType.NEAR_SELL -> CoralSellContainer to CoralOnContainer
        SignalType.NEUTRAL -> AmberContainer to AmberOnContainer
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = signalType.labelTr,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
fun CoinSignalCard(
    coin: CoinAnalysis,
    isTracked: Boolean,
    onClick: () -> Unit,
    onSpeakClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = signalAccentColor(coin.signalType)
    val borderColor by animateColorAsState(
        targetValue = if (coin.signalType.isActionable) {
            accent.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.outline
        },
        label = "card_border",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("coin_card_${coin.spec.baseAsset.lowercase()}")
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Coin Avatar Monogram
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                            ),
                        )
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = coin.spec.baseAsset.take(4),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = coin.spec.baseAsset,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = coin.spec.nameTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    SignalBadge(signalType = coin.signalType)
                }

                // Mini sparkline
                MiniSparklineChart(
                    candles = coin.candles,
                    buyPoint = coin.buyPoint,
                    sellPoint = coin.sellPoint,
                    accentColor = accent,
                    modifier = Modifier
                        .width(64.dp)
                        .height(34.dp),
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = SignalAnalyzer.formatCompactPrice(coin.currentPrice),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val changeColor = if (coin.change24hPercent >= 0) EmeraldBuy else CoralSell
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (coin.change24hPercent >= 0) {
                                Icons.AutoMirrored.Rounded.TrendingUp
                            } else {
                                Icons.AutoMirrored.Rounded.TrendingDown
                            },
                            contentDescription = null,
                            tint = changeColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%+.2f%%", coin.change24hPercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = changeColor,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dip -> Tavan Position Bar
            DipTavanRangeBar(
                buyPoint = coin.buyPoint,
                sellPoint = coin.sellPoint,
                position = coin.positionInRange,
                rsi = coin.rsi14,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TargetPill(
                        label = "DİP AL",
                        value = SignalAnalyzer.formatCompactPrice(coin.buyPoint),
                        color = EmeraldBuy,
                    )
                    TargetPill(
                        label = "TAVAN SAT",
                        value = SignalAnalyzer.formatCompactPrice(coin.sellPoint),
                        color = CoralSell,
                    )
                }

                IconButton(
                    onClick = onSpeakClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("speak_coin_${coin.spec.baseAsset.lowercase()}")
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "${coin.spec.nameTr} sesli oku",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (!isTracked) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Otomatik sesli takipte değil",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun DipTavanRangeBar(
    buyPoint: Double,
    sellPoint: Double,
    position: Float,
    rsi: Double,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Dip Konumu",
                style = MaterialTheme.typography.bodySmall,
                color = EmeraldBuy,
            )
            Text(
                text = "RSI ${rsi.toInt()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = when {
                    rsi <= 35 -> EmeraldBuy
                    rsi >= 65 -> CoralSell
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = "Tavan",
                style = MaterialTheme.typography.bodySmall,
                color = CoralSell,
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            EmeraldBuy.copy(alpha = 0.8f),
                            AmberSignal.copy(alpha = 0.65f),
                            CoralSell.copy(alpha = 0.85f),
                        ),
                    ),
                ),
        ) {
            val clamped = position.coerceIn(0.02f, 0.98f)
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.weight(clamped))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.5.dp, Color(0xFF080C14), CircleShape),
                )
                Spacer(modifier = Modifier.weight(1f - clamped))
            }
        }
    }
}

@Composable
fun TargetPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun VoiceSpeakingBanner(
    isSpeaking: Boolean,
    lastSpokenText: String?,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isSpeaking && lastSpokenText == null) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                1.dp,
                if (isSpeaking) EmeraldBuy else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(14.dp),
            ),
        color = if (isSpeaking) EmeraldBuyContainer else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isSpeaking) Icons.Rounded.GraphicEq else Icons.Rounded.RecordVoiceOver,
                contentDescription = null,
                tint = if (isSpeaking) EmeraldBuy else AmberSignal,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSpeaking) "Sesli Bot Konuşuyor..." else "Son Sesli Uyarı",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSpeaking) EmeraldBuy else AmberSignal,
                )
                if (lastSpokenText != null) {
                    Text(
                        text = lastSpokenText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isSpeaking) {
                Text(
                    text = "Durdur",
                    style = MaterialTheme.typography.labelLarge,
                    color = CoralSell,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onStopClick)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}
