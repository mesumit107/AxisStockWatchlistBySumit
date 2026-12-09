package com.axis.watchlist.domain.model

/**
 * Available real-time streaming sources.
 * - [BINANCE_LIVE]: Connects to Binance's public WebSocket API (`wss://data-stream.binance.vision` / `wss://stream.binance.com:9443`)
 *   with automatic fallback if the device is offline or behind a firewall.
 * - [NSE_SIMULATED]: High-frequency Indian Equity market tick engine (AXISBANK, RELIANCE, HDFCBANK, TCS, etc.)
 *   for deterministic high-frequency UI stress testing at any hour.
 */
enum class StreamSource(
    val title: String,
    val subtitle: String,
    val currencySymbol: String
) {
    BINANCE_LIVE(
        title = "Binance Live WebSocket",
        subtitle = "wss://data-stream.binance.vision/stream",
        currencySymbol = "$"
    ),
    NSE_SIMULATED(
        title = "NSE Equities Feed",
        subtitle = "High-Frequency Market Tick Engine",
        currencySymbol = "₹"
    )
}
