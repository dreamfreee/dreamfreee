package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class BinanceTicker24hDto(
    @Json(name = "symbol") val symbol: String,
    @Json(name = "lastPrice") val lastPrice: String,
    @Json(name = "priceChangePercent") val priceChangePercent: String,
    @Json(name = "highPrice") val highPrice: String,
    @Json(name = "lowPrice") val lowPrice: String,
    @Json(name = "quoteVolume") val quoteVolume: String,
)

interface BinanceMarketApi {
    @GET("api/v3/ticker/24hr")
    suspend fun getTickers24h(
        @Query("symbols") symbolsJson: String,
    ): List<BinanceTicker24hDto>

    @GET("api/v3/klines")
    suspend fun getKlines(
        @Query("symbol") symbol: String,
        @Query("interval") interval: String,
        @Query("limit") limit: Int = 64,
    ): List<List<Any>>
}

@JsonClass(generateAdapter = true)
data class CoinGeckoMarketDto(
    @Json(name = "id") val id: String,
    @Json(name = "symbol") val symbol: String,
    @Json(name = "current_price") val currentPrice: Double,
    @Json(name = "price_change_percentage_24h") val priceChangePercent24h: Double?,
    @Json(name = "high_24h") val high24h: Double?,
    @Json(name = "low_24h") val low24h: Double?,
    @Json(name = "total_volume") val totalVolume: Double?,
)

interface CoinGeckoMarketApi {
    @GET("api/v3/coins/markets")
    suspend fun getMarkets(
        @Query("vs_currency") vsCurrency: String = "usd",
        @Query("ids") ids: String,
        @Query("price_change_percentage") priceChangePct: String = "24h",
    ): List<CoinGeckoMarketDto>

    @GET("api/v3/coins/{id}/ohlc")
    suspend fun getOhlc(
        @retrofit2.http.Path("id") id: String,
        @Query("vs_currency") vsCurrency: String = "usd",
        @Query("days") days: String = "1",
    ): List<List<Double>>
}
