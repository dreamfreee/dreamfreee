package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.BotSettings
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralSell
import com.example.ui.theme.EmeraldBuy
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: BotSettings,
    onToggleChime: (Boolean) -> Unit,
    onToggleAnnounceNear: (Boolean) -> Unit,
    onUpdateSpeechRate: (Float) -> Unit,
    onUpdateScanInterval: (Int) -> Unit,
    onUpdateRsiThresholds: (Float, Float) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
    }

    var localBuyRsi by remember(settings.rsiBuyThreshold) { mutableStateOf(settings.rsiBuyThreshold) }
    var localSellRsi by remember(settings.rsiSellThreshold) { mutableStateOf(settings.rsiSellThreshold) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = "Bot & Uyarı Ayarları",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Voice settings card
        SettingsCard(title = "Sesli Bildirim Ayarları") {
            Text(
                text = String.format(Locale.US, "Konuşma Hızı: %.1fx", settings.speechRate),
                style = MaterialTheme.typography.titleSmall,
            )
            Slider(
                value = settings.speechRate,
                onValueChange = onUpdateSpeechRate,
                valueRange = 0.7f..1.5f,
                colors = SliderDefaults.colors(thumbColor = EmeraldBuy, activeTrackColor = EmeraldBuy),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Uyarı Sesi (Bip) Çal", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Sesli okumadan önce dikkat çekici sinyal tonu çalar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.chimeBeforeVoice,
                    onCheckedChange = onToggleChime,
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldBuy),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Yaklaşan Sinyalleri de Oku", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Dibe veya tavana yaklaşan coinlerde ön uyarı ver",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.announceNearSignals,
                    onCheckedChange = onToggleAnnounceNear,
                    colors = SwitchDefaults.colors(checkedTrackColor = AmberSignal),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onTestVoice,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_test_voice_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = EmeraldBuy,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ses Hızını Test Et", color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Dip & Tavan RSI Thresholds
        SettingsCard(title = "Dip (AL) ve Tavan (SAT) Eşikleri") {
            Text(
                text = "Dip Alış Eşiği: RSI ≤ ${localBuyRsi.toInt()}",
                style = MaterialTheme.typography.titleSmall,
                color = EmeraldBuy,
            )
            Slider(
                value = localBuyRsi,
                onValueChange = { localBuyRsi = it },
                onValueChangeFinished = { onUpdateRsiThresholds(localBuyRsi, localSellRsi) },
                valueRange = 20f..42f,
                colors = SliderDefaults.colors(thumbColor = EmeraldBuy, activeTrackColor = EmeraldBuy),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Tavan Satış Eşiği: RSI ≥ ${localSellRsi.toInt()}",
                style = MaterialTheme.typography.titleSmall,
                color = CoralSell,
            )
            Slider(
                value = localSellRsi,
                onValueChange = { localSellRsi = it },
                onValueChangeFinished = { onUpdateRsiThresholds(localBuyRsi, localSellRsi) },
                valueRange = 58f..80f,
                colors = SliderDefaults.colors(thumbColor = CoralSell, activeTrackColor = CoralSell),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scan interval & System Notifications
        SettingsCard(title = "Tarama Sıklığı ve Bildirimler") {
            Text(
                text = "Otomatik Tarama Aralığı",
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(15, 30, 60, 180).forEach { seconds ->
                    val selected = settings.scanIntervalSeconds == seconds
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) EmeraldBuy.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                            )
                            .border(
                                1.dp,
                                if (selected) EmeraldBuy else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onUpdateScanInterval(seconds) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (seconds >= 60) "${seconds / 60}dk" else "${seconds}sn",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) EmeraldBuy else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Spacer(modifier = Modifier.height(14.dp))
                if (hasNotificationPermission) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = EmeraldBuy,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sistem bildirim izni aktif",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldBuy,
                        )
                    }
                } else {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("request_notification_permission_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberSignal),
                    ) {
                        Text(
                            text = "Bildirim İzni Ver",
                            color = Color(0xFF080C14),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Koyu Terminal Teması", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = settings.darkTheme,
                    onCheckedChange = onToggleDarkTheme,
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldBuy),
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
