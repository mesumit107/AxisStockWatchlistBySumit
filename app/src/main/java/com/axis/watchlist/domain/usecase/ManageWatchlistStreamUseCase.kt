package com.axis.watchlist.domain.usecase

import com.axis.watchlist.domain.model.ConnectionState
import com.axis.watchlist.domain.model.SimulationSpeed
import com.axis.watchlist.domain.model.StreamSource
import com.axis.watchlist.domain.repository.StockWatchlistRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case encapsulating stream connection management, source switching,
 * simulation speed adjustments, and stock pinning.
 */
class ManageWatchlistStreamUseCase @Inject constructor(
    private val repository: StockWatchlistRepository
) {
    fun observeConnectionState(): Flow<ConnectionState> = repository.observeConnectionState()
    fun observeActiveSource(): Flow<StreamSource> = repository.observeActiveSource()
    fun observeSimulationSpeed(): Flow<SimulationSpeed> = repository.observeSimulationSpeed()
    fun observeTicksPerSecond(): Flow<Int> = repository.observeTicksPerSecond()

    fun startStream() = repository.startStream()
    fun stopStream() = repository.stopStream()

    suspend fun reconnect() = repository.reconnect()
    suspend fun switchSource(source: StreamSource) = repository.switchStreamSource(source)
    suspend fun setSimulationSpeed(speed: SimulationSpeed) = repository.setSimulationSpeed(speed)
    suspend fun togglePinStock(symbol: String) = repository.togglePinStock(symbol)
}
