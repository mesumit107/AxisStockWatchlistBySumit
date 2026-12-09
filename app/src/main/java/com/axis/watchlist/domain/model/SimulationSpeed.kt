package com.axis.watchlist.domain.model

/**
 * Configurable tick emission cadence for stress-testing Compose recomposition efficiency.
 */
enum class SimulationSpeed(
    val label: String,
    val intervalMs: Long
) {
    NORMAL("1x Live", 650L),
    FAST("3x Rapid", 250L),
    TURBO("10x Stress", 90L)
}
