package com.axis.watchlist.data.remote.dto

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data Transfer Object representing a real-time ticker update from the Binance Public WebSocket API.
 * Supports both `@miniTicker` and `@ticker` stream payloads as well as combined stream wrappers.
 */
data class BinanceTickerDto(
    @SerializedName("s") val symbol: String,
    @SerializedName("c") val closePrice: Double,
    @SerializedName("o") val openPrice: Double,
    @SerializedName("h") val highPrice: Double,
    @SerializedName("l") val lowPrice: Double,
    @SerializedName("v") val baseVolume: Double,
    @SerializedName("q") val quoteVolume: Double,
    @SerializedName("E") val eventTimeMs: Long
)

/**
 * Stateless JSON parser that decodes Binance combined stream (`{"stream": "...", "data": {...}}`)
 * or raw ticker payloads into [BinanceTickerDto].
 */
@Singleton
class BinanceTickerParser @Inject constructor(
    private val gson: Gson
) {
    fun parse(rawJson: String): BinanceTickerDto? {
        return try {
            val root = gson.fromJson(rawJson, JsonObject::class.java) ?: return null
            val dataObj = if (root.has("data") && root.get("data").isJsonObject) {
                root.getAsJsonObject("data")
            } else {
                root
            }

            val symbol = dataObj.get("s")?.asString ?: return null
            val closePrice = dataObj.get("c")?.asString?.toDoubleOrNull()
                ?: dataObj.get("p")?.asString?.toDoubleOrNull()
                ?: return null

            val openPrice = dataObj.get("o")?.asString?.toDoubleOrNull() ?: closePrice
            val highPrice = dataObj.get("h")?.asString?.toDoubleOrNull() ?: maxOf(closePrice, openPrice)
            val lowPrice = dataObj.get("l")?.asString?.toDoubleOrNull() ?: minOf(closePrice, openPrice)
            val baseVolume = dataObj.get("v")?.asString?.toDoubleOrNull() ?: 0.0
            val quoteVolume = dataObj.get("q")?.asString?.toDoubleOrNull() ?: 0.0
            val eventTime = dataObj.get("E")?.asLong ?: System.currentTimeMillis()

            BinanceTickerDto(
                symbol = symbol.uppercase(),
                closePrice = closePrice,
                openPrice = openPrice,
                highPrice = highPrice,
                lowPrice = lowPrice,
                baseVolume = baseVolume,
                quoteVolume = quoteVolume,
                eventTimeMs = eventTime
            )
        } catch (_: Exception) {
            null
        }
    }
}
