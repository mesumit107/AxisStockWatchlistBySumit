package com.axis.watchlist.data.remote.simulator

import com.axis.watchlist.domain.model.PriceDirection
import com.axis.watchlist.domain.model.SimulationSpeed
import com.axis.watchlist.domain.model.StockTicker
import com.axis.watchlist.domain.model.StreamSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Seed metadata for an instrument in the watchlist.
 */
data class InstrumentSeed(
    val symbol: String,
    val displaySymbol: String,
    val companyName: String,
    val exchange: String,
    val basePrice: Double,
    val openPrice: Double,
    val highPrice: Double,
    val lowPrice: Double,
    val baseVolume: Double,
    val volatilityBps: Double,
    val tickStep: Double,
    val defaultPinned: Boolean = false
)

/**
 * Emits realistic, high-frequency orderbook ticks for either NSE Indian Equities
 * or Binance Crypto instruments (used when NSE feed is selected or as an automatic
 * resilience fallback when live WebSocket connectivity is unavailable).
 */
@Singleton
class MarketSimulatorDataSource @Inject constructor() {

    companion object {
        val BINANCE_INSTRUMENTS = listOf(
            InstrumentSeed("BTCUSDT", "BTC/USDT", "Bitcoin • Spot", "BINANCE", 91450.00, 89800.00, 92150.00, 89200.00, 28450.5, 18.0, 0.50, defaultPinned = true),
            InstrumentSeed("ETHUSDT", "ETH/USDT", "Ethereum • Spot", "BINANCE", 3125.40, 3040.00, 3168.00, 3015.00, 184210.0, 22.0, 0.05, defaultPinned = true),
            InstrumentSeed("SOLUSDT", "SOL/USDT", "Solana • Spot", "BINANCE", 188.65, 181.20, 192.40, 179.80, 945120.0, 28.0, 0.01),
            InstrumentSeed("BNBUSDT", "BNB/USDT", "BNB Chain • Spot", "BINANCE", 642.80, 635.00, 649.50, 631.00, 142300.0, 16.0, 0.05),
            InstrumentSeed("XRPUSDT", "XRP/USDT", "Ripple • Spot", "BINANCE", 2.4180, 2.3100, 2.4850, 2.2800, 84500000.0, 30.0, 0.0005),
            InstrumentSeed("ADAUSDT", "ADA/USDT", "Cardano • Spot", "BINANCE", 0.9840, 0.9520, 1.0120, 0.9410, 46200000.0, 26.0, 0.0005),
            InstrumentSeed("DOGEUSDT", "DOGE/USDT", "Dogecoin • Spot", "BINANCE", 0.3645, 0.3510, 0.3780, 0.3480, 128000000.0, 32.0, 0.0001),
            InstrumentSeed("AVAXUSDT", "AVAX/USDT", "Avalanche • Spot", "BINANCE", 41.75, 39.90, 42.60, 39.40, 2150000.0, 25.0, 0.01),
            InstrumentSeed("DOTUSDT", "DOT/USDT", "Polkadot • Spot", "BINANCE", 8.64, 8.42, 8.85, 8.31, 4890000.0, 24.0, 0.01),
            InstrumentSeed("LINKUSDT", "LINK/USDT", "Chainlink • Spot", "BINANCE", 22.45, 21.60, 23.10, 21.30, 3720000.0, 25.0, 0.01)
        )

        val NSE_INSTRUMENTS = listOf(
            InstrumentSeed("AXISBANK", "AXISBANK", "Axis Bank Ltd.", "NSE", 1168.45, 1152.00, 1176.80, 1148.50, 8425100.0, 14.0, 0.05, defaultPinned = true),
            InstrumentSeed("RELIANCE", "RELIANCE", "Reliance Industries Ltd.", "NSE", 1294.60, 1281.00, 1304.20, 1277.40, 11240500.0, 12.0, 0.05, defaultPinned = true),
            InstrumentSeed("HDFCBANK", "HDFCBANK", "HDFC Bank Ltd.", "NSE", 1792.30, 1778.50, 1801.00, 1772.00, 9650200.0, 11.0, 0.05),
            InstrumentSeed("TCS", "TCS", "Tata Consultancy Services", "NSE", 4385.75, 4340.00, 4412.00, 4332.00, 2410800.0, 13.0, 0.05),
            InstrumentSeed("INFY", "INFY", "Infosys Ltd.", "NSE", 1918.20, 1895.00, 1929.50, 1890.00, 5830000.0, 15.0, 0.05),
            InstrumentSeed("ICICIBANK", "ICICIBANK", "ICICI Bank Ltd.", "NSE", 1314.85, 1306.00, 1322.40, 1299.50, 7940000.0, 13.0, 0.05),
            InstrumentSeed("SBIN", "SBIN", "State Bank of India", "NSE", 856.40, 848.00, 862.90, 844.10, 14320000.0, 16.0, 0.05),
            InstrumentSeed("BHARTIARTL", "BHARTIARTL", "Bharti Airtel Ltd.", "NSE", 1642.10, 1654.00, 1660.00, 1635.20, 4210000.0, 14.0, 0.05),
            InstrumentSeed("ITC", "ITC", "ITC Ltd.", "NSE", 474.55, 478.20, 479.80, 471.90, 10850000.0, 10.0, 0.05),
            InstrumentSeed("LT", "LT", "Larsen & Toubro Ltd.", "NSE", 3784.90, 3745.00, 3805.00, 3738.00, 1890000.0, 15.0, 0.05)
        )
    }

    fun buildInitialTickers(
        source: StreamSource,
        pinnedSymbols: Set<String> = emptySet()
    ): List<StockTicker> {
        val seeds = when (source) {
            StreamSource.BINANCE_LIVE -> BINANCE_INSTRUMENTS
            StreamSource.NSE_SIMULATED -> NSE_INSTRUMENTS
        }
        val now = System.currentTimeMillis()
        return seeds.map { seed ->
            val change = seed.basePrice - seed.openPrice
            val changePct = if (seed.openPrice > 0) (change / seed.openPrice) * 100.0 else 0.0
            val sparkline = generateInitialSparkline(seed.openPrice, seed.basePrice, seed.tickStep)
            val isPinned = if (pinnedSymbols.isEmpty()) seed.defaultPinned else seed.symbol in pinnedSymbols
            StockTicker(
                symbol = seed.symbol,
                displaySymbol = seed.displaySymbol,
                companyName = seed.companyName,
                exchange = seed.exchange,
                price = seed.basePrice,
                previousPrice = seed.basePrice,
                openPrice = seed.openPrice,
                highPrice = seed.highPrice,
                lowPrice = seed.lowPrice,
                priceChange = change,
                priceChangePercent = changePct,
                volume = seed.baseVolume,
                bidPrice = max(0.0001, seed.basePrice - seed.tickStep),
                askPrice = seed.basePrice + seed.tickStep,
                direction = PriceDirection.UNCHANGED,
                lastTickDelta = 0.0,
                lastUpdatedEpochMs = now,
                tickSequence = 0L,
                sparklinePoints = sparkline,
                isPinned = isPinned
            )
        }
    }

    fun streamSimulatedTicks(
        source: StreamSource,
        speedProvider: () -> SimulationSpeed
    ): Flow<Pair<String, Double>> = flow {
        val seeds = when (source) {
            StreamSource.BINANCE_LIVE -> BINANCE_INSTRUMENTS
            StreamSource.NSE_SIMULATED -> NSE_INSTRUMENTS
        }
        val currentPrices = seeds.associate { it.symbol to it.basePrice }.toMutableMap()
        val random = Random(System.currentTimeMillis())

        while (true) {
            val speed = speedProvider()
            delay(speed.intervalMs)

            // Update 2 to 4 random stocks per frame to simulate realistic multi-stock orderbook bursts
            val burstCount = random.nextInt(2, 5)
            val selectedSeeds = seeds.shuffled(random).take(burstCount)

            for (seed in selectedSeeds) {
                val previous = currentPrices[seed.symbol] ?: seed.basePrice
                val pctMove = (random.nextDouble(-1.0, 1.02)) * (seed.volatilityBps / 10_000.0)
                val rawDelta = previous * pctMove
                val steppedDelta = if (abs(rawDelta) < seed.tickStep) {
                    if (random.nextBoolean()) seed.tickStep else -seed.tickStep
                } else {
                    (rawDelta / seed.tickStep).roundToLong() * seed.tickStep
                }
                val nextPrice = max(seed.tickStep * 5, previous + steppedDelta)
                currentPrices[seed.symbol] = nextPrice
                emit(seed.symbol to nextPrice)
            }
        }
    }

    private fun generateInitialSparkline(open: Double, current: Double, step: Double): List<Double> {
        val points = ArrayList<Double>(20)
        val totalSteps = 20
        val random = Random(open.toBits())
        for (i in 0 until totalSteps) {
            val progress = i.toDouble() / (totalSteps - 1)
            val interpolated = open + (current - open) * progress
            val noise = if (i == 0 || i == totalSteps - 1) 0.0 else random.nextDouble(-4.0, 4.0) * step
            points.add(max(step, interpolated + noise))
        }
        return points
    }
}
