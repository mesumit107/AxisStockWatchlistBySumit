package com.axis.watchlist.presentation.model

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.axis.watchlist.domain.model.ConnectionState
import com.axis.watchlist.domain.model.PriceDirection
import com.axis.watchlist.domain.model.SimulationSpeed
import com.axis.watchlist.domain.model.SortOption
import com.axis.watchlist.domain.model.StreamSource

/**
 * Immutable UI representation of a single stock row in the Watchlist.
 *
 * Annotated with [@Immutable] and backed strictly by primitive/String fields and an
 * immutable [FloatArrayWrapper] so the Jetpack Compose compiler treats this model as
 * 100% stable and skips recomposition of any row whose [tickSequence] and [isPinned]
 * have not changed.
 */
@Immutable
data class StockRowUiModel(
    val symbol: String,
    val displaySymbol: String,
    val companyName: String,
    val exchange: String,
    val currencySymbol: String,
    val rawPrice: Double,
    val formattedPrice: String,
    val formattedPriceChange: String,
    val formattedPercentChange: String,
    val formattedTickDelta: String,
    val formattedVolume: String,
    val formattedHigh: String,
    val formattedLow: String,
    val formattedOpen: String,
    val formattedBid: String,
    val formattedAsk: String,
    val dayRangeFraction: Float,
    val isPositiveDayChange: Boolean,
    val direction: PriceDirection,
    val tickSequence: Long,
    val isPinned: Boolean,
    val sparkline: ImmutableFloatList
)

/**
 * Value wrapper around a [FloatArray] with structural equality to guarantee
 * Compose stability for sparkline points without List stability ambiguity.
 */
@Immutable
class ImmutableFloatList(private val values: FloatArray) {
    val size: Int get() = values.size
    operator fun get(index: Int): Float = values[index]

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ImmutableFloatList) return false
        return values.contentEquals(other.values)
    }

    override fun hashCode(): Int = values.contentHashCode()
}

@Immutable
data class MarketBreadthUiModel(
    val totalCount: Int = 0,
    val gainersCount: Int = 0,
    val losersCount: Int = 0,
    val unchangedCount: Int = 0,
    val topGainerSymbol: String = "--",
    val topGainerPercent: String = "0.00%",
    val topLoserSymbol: String = "--",
    val topLoserPercent: String = "0.00%"
)

/**
 * Complete unidirectional UI state for the Watchlist screen.
 */
@Stable
data class WatchlistUiState(
    val stocks: List<StockRowUiModel> = emptyList(),
    val selectedStockSymbol: String? = null,
    val connectionState: ConnectionState = ConnectionState.Connecting,
    val activeSource: StreamSource = StreamSource.BINANCE_LIVE,
    val simulationSpeed: SimulationSpeed = SimulationSpeed.NORMAL,
    val sortOption: SortOption = SortOption.DEFAULT,
    val searchQuery: String = "",
    val onlyPinned: Boolean = false,
    val isStreamPaused: Boolean = false,
    val showPerformanceHud: Boolean = true,
    val ticksPerSecond: Int = 0,
    val marketBreadth: MarketBreadthUiModel = MarketBreadthUiModel()
) {
    val selectedStock: StockRowUiModel?
        get() = selectedStockSymbol?.let { sym -> stocks.firstOrNull { it.symbol == sym } }
}
