package com.axis.watchlist.data.repository

import com.axis.watchlist.data.remote.dto.BinanceTickerDto
import com.axis.watchlist.data.remote.simulator.MarketSimulatorDataSource
import com.axis.watchlist.data.remote.websocket.BinanceWebSocketDataSource
import com.axis.watchlist.data.remote.websocket.WebSocketStreamEvent
import com.axis.watchlist.domain.model.ConnectionState
import com.axis.watchlist.domain.model.PriceDirection
import com.axis.watchlist.domain.model.SimulationSpeed
import com.axis.watchlist.domain.model.StockTicker
import com.axis.watchlist.domain.model.StreamSource
import com.axis.watchlist.domain.repository.StockWatchlistRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

/**
 * Concrete implementation of [StockWatchlistRepository] adhering to Clean Architecture.
 *
 * Responsibilities:
 * 1. Connects to the live Binance WebSocket stream (`wss://data-stream.binance.vision/stream` with
 *    failover to `wss://stream.binance.com:9443/stream`) and parses incoming ticker updates.
 * 2. Provides automatic resilience: if the live WebSocket fails (e.g. corporate firewall or offline),
 *    seamlessly activates fallback market simulation while scheduling exponential-backoff reconnects.
 * 3. Supports switching to the NSE Indian Equities high-frequency stream (`AXISBANK`, `RELIANCE`, etc.).
 * 4. Computes tick-over-tick [PriceDirection] (`UP` / `DOWN` / `UNCHANGED`) and increments [StockTicker.tickSequence]
 *    so Jetpack Compose rows trigger directional green/red flash animations with zero unnecessary recompositions.
 */
@Singleton
class StockWatchlistRepositoryImpl @Inject constructor(
    private val binanceWebSocketDataSource: BinanceWebSocketDataSource,
    private val simulatorDataSource: MarketSimulatorDataSource,
    private val ioDispatcher: CoroutineDispatcher
) : StockWatchlistRepository {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val stateMutex = Mutex()

    private val _activeSource = MutableStateFlow(StreamSource.BINANCE_LIVE)
    private val _simulationSpeed = MutableStateFlow(SimulationSpeed.NORMAL)
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Connecting)
    private val _ticksPerSecond = MutableStateFlow(0)

    private val pinnedSymbols = mutableSetOf("BTCUSDT", "ETHUSDT", "AXISBANK", "RELIANCE")
    private val tickerMap = LinkedHashMap<String, StockTicker>()

    private val _watchlistState = MutableStateFlow<List<StockTicker>>(emptyList())

    private var activeStreamJob: Job? = null
    private var fallbackSimulatorJob: Job? = null
    private var telemetryJob: Job? = null
    private val tickCounterThisSecond = AtomicInteger(0)

    init {
        initializeSeedData(StreamSource.BINANCE_LIVE)
        startTelemetryLoop()
    }

    override fun observeWatchlist(): Flow<List<StockTicker>> = _watchlistState.asStateFlow()

    override fun observeConnectionState(): Flow<ConnectionState> = _connectionState.asStateFlow()

    override fun observeActiveSource(): Flow<StreamSource> = _activeSource.asStateFlow()

    override fun observeSimulationSpeed(): Flow<SimulationSpeed> = _simulationSpeed.asStateFlow()

    override fun observeTicksPerSecond(): Flow<Int> = _ticksPerSecond.asStateFlow()

    override fun startStream() {
        if (activeStreamJob?.isActive == true) return
        restartStreamForCurrentSource()
    }

    override fun stopStream() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        fallbackSimulatorJob?.cancel()
        fallbackSimulatorJob = null
        _connectionState.value = ConnectionState.Disconnected("Stream paused by user")
    }

    override suspend fun reconnect() {
        restartStreamForCurrentSource()
    }

    override suspend fun switchStreamSource(source: StreamSource) {
        if (_activeSource.value == source && activeStreamJob?.isActive == true) return
        _activeSource.value = source
        stateMutex.withLock {
            initializeSeedData(source)
        }
        restartStreamForCurrentSource()
    }

    override suspend fun setSimulationSpeed(speed: SimulationSpeed) {
        _simulationSpeed.value = speed
    }

    override suspend fun togglePinStock(symbol: String) {
        stateMutex.withLock {
            if (!pinnedSymbols.remove(symbol)) {
                pinnedSymbols.add(symbol)
            }
            val existing = tickerMap[symbol] ?: return@withLock
            tickerMap[symbol] = existing.copy(isPinned = symbol in pinnedSymbols)
            _watchlistState.value = tickerMap.values.toList()
        }
    }

    private fun initializeSeedData(source: StreamSource) {
        tickerMap.clear()
        val initialList = simulatorDataSource.buildInitialTickers(source, pinnedSymbols)
        for (ticker in initialList) {
            tickerMap[ticker.symbol] = ticker
        }
        _watchlistState.value = tickerMap.values.toList()
    }

    private fun restartStreamForCurrentSource() {
        activeStreamJob?.cancel()
        fallbackSimulatorJob?.cancel()

        val source = _activeSource.value
        activeStreamJob = scope.launch {
            when (source) {
                StreamSource.BINANCE_LIVE -> runBinanceWebSocketWithFallback()
                StreamSource.NSE_SIMULATED -> runSimulatedEquityStream()
            }
        }
    }

    private suspend fun runBinanceWebSocketWithFallback() {
        var attempt = 0
        while (scope.isActive && _activeSource.value == StreamSource.BINANCE_LIVE) {
            val endpointIdx = attempt % BinanceWebSocketDataSource.ENDPOINTS.size
            var receivedLiveTick = false

            binanceWebSocketDataSource.connectStream(endpointIdx).collect { event ->
                when (event) {
                    is WebSocketStreamEvent.Connecting -> {
                        if (attempt == 0) {
                            _connectionState.value = ConnectionState.Connecting
                        }
                    }

                    is WebSocketStreamEvent.Connected -> {
                        attempt = 0
                        fallbackSimulatorJob?.cancel()
                        fallbackSimulatorJob = null
                        _connectionState.value = ConnectionState.Connected(
                            endpointLabel = "Binance WS (${event.endpointUrl.substringAfter("wss://").substringBefore("/")})",
                            isSimulatedFallback = false
                        )
                    }

                    is WebSocketStreamEvent.TickerUpdate -> {
                        receivedLiveTick = true
                        applyBinanceDtoUpdate(event.dto)
                    }

                    is WebSocketStreamEvent.Disconnected -> {
                        startFallbackSimulatorIfNeeded()
                    }

                    is WebSocketStreamEvent.Error -> {
                        startFallbackSimulatorIfNeeded()
                    }
                }
            }

            if (!scope.isActive || _activeSource.value != StreamSource.BINANCE_LIVE) break

            attempt++
            val backoffMs = min(15_000L, 1_500L * (1L shl min(attempt, 4)))
            if (!receivedLiveTick) {
                startFallbackSimulatorIfNeeded()
            }
            _connectionState.value = ConnectionState.Reconnecting(
                attempt = attempt,
                nextRetryInMs = backoffMs,
                reason = "Live stream interrupted • auto-simulating ticks"
            )
            delay(backoffMs)
        }
    }

    private fun startFallbackSimulatorIfNeeded() {
        if (fallbackSimulatorJob?.isActive == true) return
        fallbackSimulatorJob = scope.launch {
            _connectionState.value = ConnectionState.Connected(
                endpointLabel = "Binance Feed (Auto-Fallback Simulator)",
                isSimulatedFallback = true
            )
            simulatorDataSource.streamSimulatedTicks(
                source = StreamSource.BINANCE_LIVE,
                speedProvider = { _simulationSpeed.value }
            ).collect { (symbol, newPrice) ->
                applySimulatedTick(symbol, newPrice)
            }
        }
    }

    private suspend fun runSimulatedEquityStream() {
        _connectionState.value = ConnectionState.Connecting
        delay(250L)
        _connectionState.value = ConnectionState.Connected(
            endpointLabel = "NSE Live Orderbook Simulator",
            isSimulatedFallback = false
        )
        simulatorDataSource.streamSimulatedTicks(
            source = StreamSource.NSE_SIMULATED,
            speedProvider = { _simulationSpeed.value }
        ).collect { (symbol, newPrice) ->
            applySimulatedTick(symbol, newPrice)
        }
    }

    internal suspend fun applyBinanceDtoUpdate(dto: BinanceTickerDto) {
        stateMutex.withLock {
            val current = tickerMap[dto.symbol] ?: return@withLock
            val direction = PriceDirection.fromPrices(current.price, dto.closePrice)
            if (direction == PriceDirection.UNCHANGED && dto.closePrice == current.price) {
                return@withLock
            }

            val tickDelta = dto.closePrice - current.price
            val open = if (dto.openPrice > 0.0) dto.openPrice else current.openPrice
            val change = dto.closePrice - open
            val changePct = if (open > 0.0) (change / open) * 100.0 else 0.0
            val high = max(current.highPrice, dto.highPrice)
            val low = if (current.lowPrice > 0.0) min(current.lowPrice, dto.lowPrice) else dto.lowPrice
            val spread = max(0.0001, dto.closePrice * 0.0002)

            val updatedSparkline = (current.sparklinePoints + dto.closePrice).takeLast(24)

            val updated = current.copy(
                price = dto.closePrice,
                previousPrice = current.price,
                openPrice = open,
                highPrice = high,
                lowPrice = low,
                priceChange = change,
                priceChangePercent = changePct,
                volume = if (dto.quoteVolume > 0.0) dto.quoteVolume else dto.baseVolume,
                bidPrice = dto.closePrice - spread,
                askPrice = dto.closePrice + spread,
                direction = direction,
                lastTickDelta = tickDelta,
                lastUpdatedEpochMs = dto.eventTimeMs,
                tickSequence = current.tickSequence + 1L,
                sparklinePoints = updatedSparkline,
                isPinned = dto.symbol in pinnedSymbols
            )

            tickerMap[dto.symbol] = updated
            tickCounterThisSecond.incrementAndGet()
            _watchlistState.value = tickerMap.values.toList()
        }
    }

    internal suspend fun applySimulatedTick(symbol: String, newPrice: Double) {
        stateMutex.withLock {
            val current = tickerMap[symbol] ?: return@withLock
            val direction = PriceDirection.fromPrices(current.price, newPrice)
            if (direction == PriceDirection.UNCHANGED) return@withLock

            val tickDelta = newPrice - current.price
            val change = newPrice - current.openPrice
            val changePct = if (current.openPrice > 0.0) (change / current.openPrice) * 100.0 else 0.0
            val high = max(current.highPrice, newPrice)
            val low = min(current.lowPrice, newPrice)
            val spread = max(0.01, newPrice * 0.0003)
            val volumeIncrement = max(10.0, current.volume * 0.0004)
            val updatedSparkline = (current.sparklinePoints + newPrice).takeLast(24)

            val updated = current.copy(
                price = newPrice,
                previousPrice = current.price,
                highPrice = high,
                lowPrice = low,
                priceChange = change,
                priceChangePercent = changePct,
                volume = current.volume + volumeIncrement,
                bidPrice = newPrice - spread,
                askPrice = newPrice + spread,
                direction = direction,
                lastTickDelta = tickDelta,
                lastUpdatedEpochMs = System.currentTimeMillis(),
                tickSequence = current.tickSequence + 1L,
                sparklinePoints = updatedSparkline,
                isPinned = symbol in pinnedSymbols
            )

            tickerMap[symbol] = updated
            tickCounterThisSecond.incrementAndGet()
            _watchlistState.value = tickerMap.values.toList()
        }
    }

    private fun startTelemetryLoop() {
        telemetryJob?.cancel()
        telemetryJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                _ticksPerSecond.value = tickCounterThisSecond.getAndSet(0)
            }
        }
    }
}
