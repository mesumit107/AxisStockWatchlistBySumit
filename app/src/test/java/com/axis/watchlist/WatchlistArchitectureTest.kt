package com.axis.watchlist

import com.axis.watchlist.data.remote.dto.BinanceTickerDto
import com.axis.watchlist.data.remote.dto.BinanceTickerParser
import com.axis.watchlist.data.remote.simulator.MarketSimulatorDataSource
import com.axis.watchlist.data.remote.websocket.BinanceWebSocketDataSource
import com.axis.watchlist.data.repository.StockWatchlistRepositoryImpl
import com.axis.watchlist.domain.model.PriceDirection
import com.axis.watchlist.domain.model.SortOption
import com.axis.watchlist.domain.model.StreamSource
import com.axis.watchlist.domain.usecase.ManageWatchlistStreamUseCase
import com.axis.watchlist.domain.usecase.ObserveWatchlistStreamUseCase
import com.axis.watchlist.presentation.model.StockUiMapper
import com.google.gson.Gson
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WatchlistArchitectureTest {

    private val gson = Gson()
    private val parser = BinanceTickerParser(gson)

    @Test
    fun `PriceDirection resolves UP on price increase and DOWN on price decrease`() {
        assertEquals(PriceDirection.UP, PriceDirection.fromPrices(100.0, 101.25))
        assertEquals(PriceDirection.DOWN, PriceDirection.fromPrices(101.25, 99.80))
        assertEquals(PriceDirection.UNCHANGED, PriceDirection.fromPrices(100.0, 100.0))
    }

    @Test
    fun `BinanceTickerParser parses combined stream miniTicker payload accurately`() {
        val rawJson = """
            {
              "stream": "btcusdt@miniTicker",
              "data": {
                "e": "24hrMiniTicker",
                "E": 1700000123456,
                "s": "BTCUSDT",
                "c": "92450.75",
                "o": "90100.00",
                "h": "93000.00",
                "l": "89500.00",
                "v": "18420.5",
                "q": "1695000000.0"
              }
            }
        """.trimIndent()

        val dto = parser.parse(rawJson)
        assertNotNull(dto)
        assertEquals("BTCUSDT", dto?.symbol)
        assertEquals(92450.75, dto?.closePrice ?: 0.0, 0.001)
        assertEquals(90100.00, dto?.openPrice ?: 0.0, 0.001)
        assertEquals(93000.00, dto?.highPrice ?: 0.0, 0.001)
        assertEquals(89500.00, dto?.lowPrice ?: 0.0, 0.001)
        assertEquals(1700000123456L, dto?.eventTimeMs)
    }

    @Test
    fun `BinanceTickerParser returns null on malformed payload without crashing`() {
        assertNull(parser.parse("{invalid_json"))
        assertNull(parser.parse("""{"stream":"ping"}"""))
    }

    @Test
    fun `Repository updates PriceDirection and increments tickSequence on live ticks`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val simulator = MarketSimulatorDataSource()
        val wsDataSource = BinanceWebSocketDataSource(OkHttpClient(), parser)
        val repository = StockWatchlistRepositoryImpl(wsDataSource, simulator, testDispatcher)

        val initialBtc = repository.observeWatchlist().first().first { it.symbol == "BTCUSDT" }
        assertEquals(0L, initialBtc.tickSequence)

        // Apply upward tick -> should trigger PriceDirection.UP (green flash)
        val upwardPrice = initialBtc.price + 250.0
        repository.applyBinanceDtoUpdate(
            BinanceTickerDto(
                symbol = "BTCUSDT",
                closePrice = upwardPrice,
                openPrice = initialBtc.openPrice,
                highPrice = upwardPrice + 100.0,
                lowPrice = initialBtc.lowPrice,
                baseVolume = 30000.0,
                quoteVolume = 2700000000.0,
                eventTimeMs = 1700000200000L
            )
        )

        val afterUpTick = repository.observeWatchlist().first().first { it.symbol == "BTCUSDT" }
        assertEquals(PriceDirection.UP, afterUpTick.direction)
        assertEquals(1L, afterUpTick.tickSequence)
        assertEquals(upwardPrice, afterUpTick.price, 0.001)

        // Apply downward tick -> should trigger PriceDirection.DOWN (red flash)
        val downwardPrice = upwardPrice - 400.0
        repository.applyBinanceDtoUpdate(
            BinanceTickerDto(
                symbol = "BTCUSDT",
                closePrice = downwardPrice,
                openPrice = initialBtc.openPrice,
                highPrice = afterUpTick.highPrice,
                lowPrice = initialBtc.lowPrice,
                baseVolume = 31000.0,
                quoteVolume = 2800000000.0,
                eventTimeMs = 1700000205000L
            )
        )

        val afterDownTick = repository.observeWatchlist().first().first { it.symbol == "BTCUSDT" }
        assertEquals(PriceDirection.DOWN, afterDownTick.direction)
        assertEquals(2L, afterDownTick.tickSequence)
        assertEquals(downwardPrice, afterDownTick.price, 0.001)
    }

    @Test
    fun `ObserveWatchlistStreamUseCase filters by query and sorts while keeping pinned items first`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val simulator = MarketSimulatorDataSource()
        val wsDataSource = BinanceWebSocketDataSource(OkHttpClient(), parser)
        val repository = StockWatchlistRepositoryImpl(wsDataSource, simulator, testDispatcher)
        val observeUseCase = ObserveWatchlistStreamUseCase(repository)
        val manageUseCase = ManageWatchlistStreamUseCase(repository)

        manageUseCase.switchSource(StreamSource.NSE_SIMULATED)

        // Filter for "AXIS"
        val filtered = observeUseCase(searchQuery = "axis", sortOption = SortOption.DEFAULT).first()
        assertEquals(1, filtered.size)
        assertEquals("AXISBANK", filtered.first().symbol)

        // Verify sorting by Price Descending keeps pinned stocks first
        val sortedByPriceDesc = observeUseCase(searchQuery = "", sortOption = SortOption.PRICE_DESC).first()
        assertTrue(sortedByPriceDesc.size == 10)
        assertTrue(sortedByPriceDesc.first().isPinned)
    }

    @Test
    fun `StockUiMapper maps domain ticker to Immutable StockRowUiModel with normalized sparkline`() {
        val simulator = MarketSimulatorDataSource()
        val sampleTicker = simulator.buildInitialTickers(StreamSource.NSE_SIMULATED).first()
        val uiModel = StockUiMapper.mapToUiModel(sampleTicker, StreamSource.NSE_SIMULATED)

        assertEquals(sampleTicker.symbol, uiModel.symbol)
        assertTrue(uiModel.formattedPrice.startsWith("₹"))
        assertTrue(uiModel.sparkline.size >= 2)
    }
}
