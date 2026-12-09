package com.axis.watchlist.domain.model

/**
 * Represents the direction of the most recent tick movement relative to the previous price.
 * Used by the presentation layer to trigger directional visual flash animations:
 * - [UP] -> Green flash animation
 * - [DOWN] -> Red flash animation
 * - [UNCHANGED] -> Neutral / no flash
 */
enum class PriceDirection {
    UP,
    DOWN,
    UNCHANGED;

    companion object {
        fun fromPrices(previousPrice: Double, newPrice: Double, epsilon: Double = 1e-8): PriceDirection {
            val delta = newPrice - previousPrice
            return when {
                delta > epsilon -> UP
                delta < -epsilon -> DOWN
                else -> UNCHANGED
            }
        }
    }
}
