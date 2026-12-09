package com.axis.watchlist.presentation.model

import com.axis.watchlist.domain.model.StockTicker
import com.axis.watchlist.domain.model.StreamSource
import java.util.Locale
import kotlin.math.abs

/**
 * Maps domain [StockTicker] models into pre-formatted, [@Immutable] [StockRowUiModel] instances
 * on a background worker thread so Jetpack Compose never performs string formatting or locale
 * allocations during composition.
 */
object StockUiMapper {

    fun mapToUiModel(ticker: StockTicker, source: StreamSource): StockRowUiModel {
        val currency = source.currencySymbol
        val decimals = resolveDecimals(ticker.price)
        val pricePattern = "$currency%,.${decimals}f"
        val signedPattern = "%+,.${decimals}f"

        val formattedPrice = String.format(Locale.US, pricePattern, ticker.price)
        val formattedChange = String.format(Locale.US, signedPattern, ticker.priceChange)
        val formattedPct = String.format(Locale.US, "%+.2f%%", ticker.priceChangePercent)
        val formattedDelta = String.format(Locale.US, signedPattern, ticker.lastTickDelta)

        val rangeSpan = (ticker.highPrice - ticker.lowPrice).coerceAtLeast(1e-6)
        val dayFraction = ((ticker.price - ticker.lowPrice) / rangeSpan).toFloat().coerceIn(0f, 1f)

        val normalizedSparkline = normalizeSparkline(ticker.sparklinePoints)

        return StockRowUiModel(
            symbol = ticker.symbol,
            displaySymbol = ticker.displaySymbol,
            companyName = ticker.companyName,
            exchange = ticker.exchange,
            currencySymbol = currency,
            rawPrice = ticker.price,
            formattedPrice = formattedPrice,
            formattedPriceChange = formattedChange,
            formattedPercentChange = formattedPct,
            formattedTickDelta = formattedDelta,
            formattedVolume = formatCompactVolume(ticker.volume, currency),
            formattedHigh = String.format(Locale.US, pricePattern, ticker.highPrice),
            formattedLow = String.format(Locale.US, pricePattern, ticker.lowPrice),
            formattedOpen = String.format(Locale.US, pricePattern, ticker.openPrice),
            formattedBid = String.format(Locale.US, pricePattern, ticker.bidPrice),
            formattedAsk = String.format(Locale.US, pricePattern, ticker.askPrice),
            dayRangeFraction = dayFraction,
            isPositiveDayChange = ticker.priceChangePercent >= 0.0,
            direction = ticker.direction,
            tickSequence = ticker.tickSequence,
            isPinned = ticker.isPinned,
            sparkline = normalizedSparkline
        )
    }

    fun computeMarketBreadth(tickers: List<StockTicker>): MarketBreadthUiModel {
        if (tickers.isEmpty()) return MarketBreadthUiModel()
        var gainers = 0
        var losers = 0
        var unchanged = 0

        for (t in tickers) {
            when {
                t.priceChangePercent > 0.001 -> gainers++
                t.priceChangePercent < -0.001 -> losers++
                else -> unchanged++
            }
        }

        val topGainer = tickers.maxByOrNull { it.priceChangePercent }
        val topLoser = tickers.minByOrNull { it.priceChangePercent }

        return MarketBreadthUiModel(
            totalCount = tickers.size,
            gainersCount = gainers,
            losersCount = losers,
            unchangedCount = unchanged,
            topGainerSymbol = topGainer?.displaySymbol ?: "--",
            topGainerPercent = topGainer?.let { String.format(Locale.US, "%+.2f%%", it.priceChangePercent) } ?: "0.00%",
            topLoserSymbol = topLoser?.displaySymbol ?: "--",
            topLoserPercent = topLoser?.let { String.format(Locale.US, "%+.2f%%", it.priceChangePercent) } ?: "0.00%"
        )
    }

    private fun resolveDecimals(price: Double): Int {
        val absPrice = abs(price)
        return when {
            absPrice >= 100.0 -> 2
            absPrice >= 1.0 -> 3
            else -> 4
        }
    }

    private fun formatCompactVolume(volume: Double, currency: String): String {
        return when {
            volume >= 1_000_000_000.0 -> String.format(Locale.US, "%s%.2fB", currency, volume / 1_000_000_000.0)
            volume >= 1_000_000.0 -> String.format(Locale.US, "%s%.2fM", currency, volume / 1_000_000.0)
            volume >= 1_000.0 -> String.format(Locale.US, "%s%.1fK", currency, volume / 1_000.0)
            else -> String.format(Locale.US, "%.0f", volume)
        }
    }

    private fun normalizeSparkline(points: List<Double>): ImmutableFloatList {
        if (points.isEmpty()) return ImmutableFloatList(FloatArray(0))
        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 1.0
        val span = (maxVal - minVal).coerceAtLeast(1e-6)
        val array = FloatArray(points.size) { idx ->
            ((points[idx] - minVal) / span).toFloat().coerceIn(0.05f, 0.95f)
        }
        return ImmutableFloatList(array)
    }
}
