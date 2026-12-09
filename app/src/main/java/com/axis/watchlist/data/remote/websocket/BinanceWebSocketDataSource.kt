package com.axis.watchlist.data.remote.websocket

import com.axis.watchlist.data.remote.dto.BinanceTickerDto
import com.axis.watchlist.data.remote.dto.BinanceTickerParser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Events emitted by [BinanceWebSocketDataSource].
 */
sealed interface WebSocketStreamEvent {
    data object Connecting : WebSocketStreamEvent
    data class Connected(val endpointUrl: String) : WebSocketStreamEvent
    data class TickerUpdate(val dto: BinanceTickerDto) : WebSocketStreamEvent
    data class Disconnected(val code: Int, val reason: String) : WebSocketStreamEvent
    data class Error(val message: String, val throwable: Throwable? = null) : WebSocketStreamEvent
}

/**
 * Connects to the public Binance Combined WebSocket Stream (`@miniTicker` and `@ticker`)
 * using [OkHttpClient] and exposes a cold [Flow] of [WebSocketStreamEvent].
 *
 * When collected, opens the WebSocket connection; when cancelled, cleanly closes the socket
 * with RFC 6455 normal closure code `1000`.
 */
@Singleton
class BinanceWebSocketDataSource @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val tickerParser: BinanceTickerParser
) {
    companion object {
        val DEFAULT_STREAMS = listOf(
            "btcusdt@miniTicker",
            "ethusdt@miniTicker",
            "solusdt@miniTicker",
            "bnbusdt@miniTicker",
            "xrpusdt@miniTicker",
            "adausdt@miniTicker",
            "dogeusdt@miniTicker",
            "avaxusdt@miniTicker",
            "dotusdt@miniTicker",
            "linkusdt@miniTicker"
        )

        val ENDPOINTS = listOf(
            "wss://data-stream.binance.vision/stream",
            "wss://stream.binance.com:9443/stream",
            "wss://stream.binance.com:443/stream"
        )
    }

    fun connectStream(endpointIndex: Int = 0): Flow<WebSocketStreamEvent> = callbackFlow {
        val baseUrl = ENDPOINTS[endpointIndex.mod(ENDPOINTS.size)]
        val streamsParam = DEFAULT_STREAMS.joinToString("/")
        val fullUrl = "$baseUrl?streams=$streamsParam"

        trySend(WebSocketStreamEvent.Connecting)

        val request = Request.Builder()
            .url(fullUrl)
            .build()

        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                trySend(WebSocketStreamEvent.Connected(baseUrl))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                tickerParser.parse(text)?.let { dto ->
                    trySend(WebSocketStreamEvent.TickerUpdate(dto))
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
                trySend(WebSocketStreamEvent.Disconnected(code, reason))
                close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                trySend(WebSocketStreamEvent.Disconnected(code, reason))
                close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                trySend(
                    WebSocketStreamEvent.Error(
                        message = t.localizedMessage ?: "WebSocket connection failed",
                        throwable = t
                    )
                )
                close()
            }
        }

        val webSocket = okHttpClient.newWebSocket(request, listener)

        awaitClose {
            webSocket.close(1000, "Watchlist stream collector cancelled")
        }
    }
}
