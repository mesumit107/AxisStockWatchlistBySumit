package com.axis.watchlist.domain.model

/**
 * Core Domain Model representing a live streaming financial instrument on the Watchlist.
 *
 * Pure Kotlin immutable data class with zero Android or UI framework dependencies.
 */
data class StockTicker(
    val symbol: String,
    val displaySymbol: String,
    val companyName: String,
    val exchange: String,
    val price: Double,
    val previousPrice: Double,
    val openPrice: Double,
    val highPrice: Double,
    val lowPrice: Double,
    val priceChange: Double,
    val priceChangePercent: Double,
    val volume: Double,
    val bidPrice: Double,
    val askPrice: Double,
    val direction: PriceDirection,
    val lastTickDelta: Double,
    val lastUpdatedEpochMs: Long,
    val tickSequence: Long,
    val sparklinePoints: List<Double>,
    val isPinned: Boolean = false
)
