package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.BotSettings
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.SignalFilter
import com.example.domain.model.Timeframe
import com.example.ui.components.CoinSignalCard
import com.example.ui.components.VoiceSpeakingBanner
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralSell
import com.example.ui.theme.EmeraldBuy
import com.example.ui.viewmodel.MarketUiState
import com.example.voice.VoiceBotState

@Composable
fun MarketScreen(
    uiState: MarketUiState,
    filteredCoins: List<CoinAnalysis>,
    settings: BotSettings,
    voiceState: VoiceBotState,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (SignalFilter) -> Unit,
    onTimeframeSelect: (Timeframe) -> Unit,
    onScanNow: () -> Unit,
    onSpeakSummary: () -> Unit,
    onStopVoice: () -> Unit,
    onCoinClick: (CoinAnalysis) -> Unit,
    onSpeakCoin: (CoinAnalysis) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Header + Quick Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "KriptoBot Radar",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                val statusLabel = when {
                    uiState.isScanning -> "Canlı veriler taranıyor..."
                    settings.autoScanEnabled -> "Otomatik tarama: ${uiState.secondsUntilNextScan}sn"
                    else -> "Manuel tarama modu"
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.isScanning) EmeraldBuy else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onSpeakSummary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("market_speak_summary_button")
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = "Piyasa özetini sesli oku",
                    tint = AmberSignal,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onScanNow,
                enabled = !uiState.isScanning,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("market_refresh_button")
                    .clip(CircleShape)
                    .background(EmeraldBuy.copy(alpha = 0.16f)),
            ) {
                if (uiState.isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = EmeraldBuy,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Piyasayı şimdi tara",
                        tint = EmeraldBuy,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Summary KPI Row (Dip/AL vs Tavan/SAT)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SignalSummaryTile(
                title = "Dip • AL Fırsatı",
                count = uiState.buySignalCount,
                accentColor = EmeraldBuy,
                onClick = { onFilterSelect(SignalFilter.BUY) },
                modifier = Modifier.weight(1f),
            )
            SignalSummaryTile(
                title = "Tavan • SAT Uyarısı",
                count = uiState.sellSignalCount,
                accentColor = CoralSell,
                onClick = { onFilterSelect(SignalFilter.SELL) },
                modifier = Modifier.weight(1f),
            )
        }

        if (voiceState.isSpeaking || voiceState.lastSpokenText != null) {
            Spacer(modifier = Modifier.height(10.dp))
            VoiceSpeakingBanner(
                isSpeaking = voiceState.isSpeaking,
                lastSpokenText = voiceState.lastSpokenText,
                onStopClick = onStopVoice,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search input
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_coin_input"),
            singleLine = true,
            placeholder = {
                Text(
                    text = "Coin ara (BTC, ETH, SOL...)",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Aramayı temizle",
                        )
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldBuy,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter & Timeframe row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SignalFilter.entries.forEach { filter ->
                val selected = uiState.activeFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterSelect(filter) },
                    label = { Text(filter.labelTr, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("filter_${filter.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = when (filter) {
                            SignalFilter.BUY -> EmeraldBuy.copy(alpha = 0.2f)
                            SignalFilter.SELL -> CoralSell.copy(alpha = 0.2f)
                            SignalFilter.ALL -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        selectedLabelColor = when (filter) {
                            SignalFilter.BUY -> EmeraldBuy
                            SignalFilter.SELL -> CoralSell
                            SignalFilter.ALL -> MaterialTheme.colorScheme.onSurface
                        },
                    ),
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.outline),
            )

            Timeframe.entries.forEach { tf ->
                val selected = settings.selectedTimeframe == tf
                Box(
                    modifier = Modifier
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
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = tf.labelTr,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) AmberSignal else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main list / Loading / Error states
        when {
            uiState.isInitialLoading && uiState.allCoins.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = EmeraldBuy)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Canlı coin grafikleri ve dip/tavan noktaları hesaplanıyor...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            uiState.errorMessage != null && uiState.allCoins.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CoralSell.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = CoralSell,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Piyasa Bağlantısı Kurulamadı",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onScanNow,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBuy),
                            ) {
                                Text("Tekrar Dene", color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }

            filteredCoins.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Bu filtreye uygun coin bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = filteredCoins,
                        key = { it.spec.symbol },
                    ) { coin ->
                        CoinSignalCard(
                            coin = coin,
                            isTracked = coin.spec.symbol in settings.trackedSymbols,
                            onClick = { onCoinClick(coin) },
                            onSpeakClick = { onSpeakCoin(coin) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SignalSummaryTile(
    title: String,
    count: Int,
    accentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = accentColor.copy(alpha = 0.08f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$count Coin",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                )
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
        }
    }
}
