package com.axis.watchlist.domain.model

/**
 * Sorting strategies available on the Watchlist screen.
 */
enum class SortOption(val label: String) {
    DEFAULT("Default"),
    PRICE_DESC("Price ↓"),
    PRICE_ASC("Price ↑"),
    CHANGE_DESC("Gainers %"),
    CHANGE_ASC("Losers %"),
    VOLUME_DESC("Volume ↓"),
    SYMBOL_ASC("A–Z")
}
