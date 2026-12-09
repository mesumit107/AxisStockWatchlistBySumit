package com.axis.watchlist.domain.model

/**
 * Represents the real-time WebSocket / data feed lifecycle state.
 */
sealed interface ConnectionState {
    data object Connecting : ConnectionState

    data class Connected(
        val endpointLabel: String,
        val isSimulatedFallback: Boolean = false
    ) : ConnectionState

    data class Reconnecting(
        val attempt: Int,
        val nextRetryInMs: Long,
        val reason: String
    ) : ConnectionState

    data class Disconnected(
        val reason: String? = null
    ) : ConnectionState
}
