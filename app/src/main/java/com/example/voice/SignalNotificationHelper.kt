package com.example.voice

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.CoinAnalysis
import com.example.domain.model.SignalType

class SignalNotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "kriptobot_signals"
    }

    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dip & Tavan Sinyalleri",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alış (Dip) ve Satış (Tavan) bot uyarıları"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postSignalNotification(analysis: CoinAnalysis) {
        if (!hasPermission()) return

        val title = when (analysis.signalType) {
            SignalType.STRONG_BUY -> "DİP • AL Sinyali: ${analysis.spec.baseAsset}"
            SignalType.STRONG_SELL -> "TAVAN • SAT Sinyali: ${analysis.spec.baseAsset}"
            else -> "${analysis.spec.baseAsset} Sinyal Uyarısı"
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            analysis.spec.symbol.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(analysis.voiceAnnouncementTr)
            .setStyle(NotificationCompat.BigTextStyle().bigText(analysis.voiceAnnouncementTr))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                analysis.spec.symbol.hashCode(),
                notification,
            )
        }
    }
}
