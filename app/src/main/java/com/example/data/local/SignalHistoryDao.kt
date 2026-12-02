package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.domain.model.SignalAlertRecord
import com.example.domain.model.SignalType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "signal_history")
data class SignalHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val coinName: String,
    val signalTypeName: String,
    val priceAtSignal: Double,
    val buyTarget: Double,
    val sellTarget: Double,
    val rsi: Double,
    val timeframeLabel: String,
    val messageTr: String,
    val timestampMillis: Long,
) {
    fun toDomain(): SignalAlertRecord = SignalAlertRecord(
        id = id,
        symbol = symbol,
        coinName = coinName,
        signalType = runCatching { SignalType.valueOf(signalTypeName) }.getOrDefault(SignalType.NEUTRAL),
        priceAtSignal = priceAtSignal,
        buyTarget = buyTarget,
        sellTarget = sellTarget,
        rsi = rsi,
        timeframeLabel = timeframeLabel,
        messageTr = messageTr,
        timestampMillis = timestampMillis,
    )
}

@Dao
interface SignalHistoryDao {
    @Query("SELECT * FROM signal_history ORDER BY timestampMillis DESC LIMIT 100")
    fun observeHistory(): Flow<List<SignalHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SignalHistoryEntity)

    @Query("DELETE FROM signal_history")
    suspend fun clearAll()
}
