package com.axis.watchlist.domain.repository

import com.axis.watchlist.domain.model.ConnectionState
import com.axis.watchlist.domain.model.SimulationSpeed
import com.axis.watchlist.domain.model.StockTicker
import com.axis.watchlist.domain.model.StreamSource
import kotlinx.coroutines.flow.Flow

/**
 * Domain Repository contract for streaming real-time stock watchlist updates.
 */
interface StockWatchlistRepository {
    fun observeWatchlist(): Flow<List<StockTicker>>
    fun observeConnectionState(): Flow<ConnectionState>
    fun observeActiveSource(): Flow<StreamSource>
    fun observeSimulationSpeed(): Flow<SimulationSpeed>
    fun observeTicksPerSecond(): Flow<Int>

    fun startStream()
    fun stopStream()
    suspend fun reconnect()
    suspend fun switchStreamSource(source: StreamSource)
    suspend fun setSimulationSpeed(speed: SimulationSpeed)
    suspend fun togglePinStock(symbol: String)
}
