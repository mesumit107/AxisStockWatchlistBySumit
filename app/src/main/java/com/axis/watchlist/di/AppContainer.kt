package com.axis.watchlist.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.axis.watchlist.data.remote.dto.BinanceTickerParser
import com.axis.watchlist.data.remote.simulator.MarketSimulatorDataSource
import com.axis.watchlist.data.remote.websocket.BinanceWebSocketDataSource
import com.axis.watchlist.data.repository.StockWatchlistRepositoryImpl
import com.axis.watchlist.domain.repository.StockWatchlistRepository
import com.axis.watchlist.domain.usecase.ManageWatchlistStreamUseCase
import com.axis.watchlist.domain.usecase.ObserveWatchlistStreamUseCase
import com.axis.watchlist.presentation.viewmodel.WatchlistViewModel
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Clean Architecture Dependency Injection Container providing singleton Data, Domain,
 * and Presentation dependencies without runtime reflection overhead.
 */
class AppContainer {

    val gson: Gson by lazy {
        Gson()
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS) // Required for persistent WebSockets
            .pingInterval(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val tickerParser: BinanceTickerParser by lazy {
        BinanceTickerParser(gson = gson)
    }

    val binanceWebSocketDataSource: BinanceWebSocketDataSource by lazy {
        BinanceWebSocketDataSource(
            okHttpClient = okHttpClient,
            tickerParser = tickerParser
        )
    }

    val marketSimulatorDataSource: MarketSimulatorDataSource by lazy {
        MarketSimulatorDataSource()
    }

    val stockWatchlistRepository: StockWatchlistRepository by lazy {
        StockWatchlistRepositoryImpl(
            binanceWebSocketDataSource = binanceWebSocketDataSource,
            simulatorDataSource = marketSimulatorDataSource,
            ioDispatcher = Dispatchers.IO
        )
    }

    val observeWatchlistStreamUseCase: ObserveWatchlistStreamUseCase by lazy {
        ObserveWatchlistStreamUseCase(repository = stockWatchlistRepository)
    }

    val manageWatchlistStreamUseCase: ManageWatchlistStreamUseCase by lazy {
        ManageWatchlistStreamUseCase(repository = stockWatchlistRepository)
    }

    val viewModelFactory: ViewModelProvider.Factory by lazy {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(WatchlistViewModel::class.java)) {
                    return WatchlistViewModel(
                        observeWatchlistStreamUseCase = observeWatchlistStreamUseCase,
                        manageWatchlistStreamUseCase = manageWatchlistStreamUseCase
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
