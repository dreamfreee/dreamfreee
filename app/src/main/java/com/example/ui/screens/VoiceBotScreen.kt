package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.analysis.SignalAnalyzer
import com.example.domain.model.BotSettings
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.DefaultCoins
import com.example.domain.model.SignalType
import com.example.ui.components.SignalBadge
import com.example.ui.components.VoiceSpeakingBanner
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralSell
import com.example.ui.theme.EmeraldBuy
import com.example.ui.viewmodel.MarketUiState
import com.example.voice.VoiceBotState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceBotScreen(
    uiState: MarketUiState,
    settings: BotSettings,
    voiceState: VoiceBotState,
    onToggleVoice: (Boolean) -> Unit,
    onToggleAutoScan: (Boolean) -> Unit,
    onScanAndSpeak: () -> Unit,
    onSpeakSummary: () -> Unit,
    onTestVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleTrackedCoin: (String) -> Unit,
    onCoinClick: (CoinAnalysis) -> Unit,
    onSpeakCoin: (CoinAnalysis) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = "Sesli Sinyal Botu",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Hero Bot Radar Card with generated artwork
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(
                    1.dp,
                    if (settings.voiceAlertsEnabled) EmeraldBuy.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(22.dp),
                ),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_bot_banner_1796253133777),
                contentDescription = "Sesli sinyal botu radarı",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xAA080C14),
                                Color(0xD8080C14),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0x99101724))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = if (voiceState.isSpeaking) Icons.Rounded.GraphicEq else Icons.Rounded.Radar,
                            contentDescription = null,
                            tint = if (settings.voiceAlertsEnabled) EmeraldBuy else AmberSignal,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (settings.voiceAlertsEnabled) "Sesli Uyarı Aktif" else "Sesli Uyarı Sessizde",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }

                    Text(
                        text = if (settings.autoScanEnabled) "${uiState.secondsUntilNextScan}sn" else "Beklemede",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberSignal,
                    )
                }

                Column {
                    Text(
                        text = voiceState.statusMessage,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Dip (AL) veya Tavan (SAT) yakalandığında bot otomatik olarak Türkçe sesli bildirim okur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        VoiceSpeakingBanner(
            isSpeaking = voiceState.isSpeaking,
            lastSpokenText = voiceState.lastSpokenText,
            onStopClick = onStopVoice,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons Row
        Button(
            onClick = onScanAndSpeak,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("bot_scan_speak_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldBuy),
        ) {
            Icon(
                imageVector = Icons.Rounded.Campaign,
                contentDescription = null,
                tint = Color(0xFF06150E),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Şimdi Tara ve Sesli Bildir",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF06150E),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onSpeakSummary,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("bot_summary_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = AmberSignal,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Özeti Oku", color = MaterialTheme.colorScheme.onSurface)
            }

            OutlinedButton(
                onClick = if (voiceState.isSpeaking) onStopVoice else onTestVoice,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("bot_test_voice_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = if (voiceState.isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (voiceState.isSpeaking) CoralSell else EmeraldBuy,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (voiceState.isSpeaking) "Sustur" else "Sesi Test Et",
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Toggles Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sesli Bildirimler", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Yeni dip/tavan sinyallerini otomatik seslendir",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.voiceAlertsEnabled,
                        onCheckedChange = onToggleVoice,
                        modifier = Modifier.testTag("switch_voice_alerts"),
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldBuy),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Otomatik Periyodik Tarama", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Her ${settings.scanIntervalSeconds} saniyede bir piyasayı denetle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.autoScanEnabled,
                        onCheckedChange = onToggleAutoScan,
                        modifier = Modifier.testTag("switch_auto_scan"),
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldBuy),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Active Actionable Signals Queue
        val actionable = uiState.allCoins.filter {
            it.signalType == SignalType.STRONG_BUY ||
                it.signalType == SignalType.STRONG_SELL ||
                it.signalType == SignalType.NEAR_BUY ||
                it.signalType == SignalType.NEAR_SELL
        }

        Text(
            text = "Aktif Dip & Tavan Fırsatları (${actionable.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (actionable.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
            ) {
                Text(
                    text = "Şu anda güçlü dip veya tavan eşiğinde coin bulunmuyor. Bot izlemeye devam ediyor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                actionable.forEach { coin ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            .clickable { onCoinClick(coin) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${coin.spec.baseAsset} • ${SignalAnalyzer.formatCompactPrice(coin.currentPrice)}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SignalBadge(signalType = coin.signalType)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "AL: ${SignalAnalyzer.formatCompactPrice(coin.buyPoint)}  |  SAT: ${SignalAnalyzer.formatCompactPrice(coin.sellPoint)}  |  RSI ${coin.rsi14.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onSpeakCoin(coin) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = "${coin.spec.nameTr} sesli oku",
                                    tint = EmeraldBuy,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Sesli Takipteki Coinler",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DefaultCoins.all.forEach { coin ->
                val tracked = coin.symbol in settings.trackedSymbols
                FilterChip(
                    selected = tracked,
                    onClick = { onToggleTrackedCoin(coin.symbol) },
                    label = { Text(coin.baseAsset) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldBuy.copy(alpha = 0.2f),
                        selectedLabelColor = EmeraldBuy,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
