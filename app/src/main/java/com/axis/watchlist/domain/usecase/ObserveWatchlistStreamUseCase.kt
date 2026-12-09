package com.axis.watchlist.domain.usecase

import com.axis.watchlist.domain.model.SortOption
import com.axis.watchlist.domain.model.StockTicker
import com.axis.watchlist.domain.repository.StockWatchlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use case that observes the real-time stock stream and applies filtering,
 * pinning prioritization, and sorting without mutating upstream state.
 */
class ObserveWatchlistStreamUseCase @Inject constructor(
    private val repository: StockWatchlistRepository
) {
    operator fun invoke(
        searchQuery: String = "",
        sortOption: SortOption = SortOption.DEFAULT,
        onlyPinned: Boolean = false
    ): Flow<List<StockTicker>> {
        val normalizedQuery = searchQuery.trim().lowercase()
        return repository.observeWatchlist().map { stocks ->
            val filtered = stocks.filter { ticker ->
                val matchesPin = !onlyPinned || ticker.isPinned
                val matchesQuery = normalizedQuery.isEmpty() ||
                    ticker.symbol.lowercase().contains(normalizedQuery) ||
                    ticker.displaySymbol.lowercase().contains(normalizedQuery) ||
                    ticker.companyName.lowercase().contains(normalizedQuery)
                matchesPin && matchesQuery
            }

            sortStocks(filtered, sortOption)
        }
    }

    fun sortStocks(stocks: List<StockTicker>, sortOption: SortOption): List<StockTicker> {
        val comparator = when (sortOption) {
            SortOption.DEFAULT -> compareByDescending<StockTicker> { it.isPinned }
            SortOption.PRICE_DESC -> compareByDescending<StockTicker> { it.isPinned }
                .thenByDescending { it.price }
            SortOption.PRICE_ASC -> compareByDescending<StockTicker> { it.isPinned }
                .thenBy { it.price }
            SortOption.CHANGE_DESC -> compareByDescending<StockTicker> { it.isPinned }
                .thenByDescending { it.priceChangePercent }
            SortOption.CHANGE_ASC -> compareByDescending<StockTicker> { it.isPinned }
                .thenBy { it.priceChangePercent }
            SortOption.VOLUME_DESC -> compareByDescending<StockTicker> { it.isPinned }
                .thenByDescending { it.volume }
            SortOption.SYMBOL_ASC -> compareByDescending<StockTicker> { it.isPinned }
                .thenBy { it.displaySymbol }
        }
        return stocks.sortedWith(comparator)
    }
}
