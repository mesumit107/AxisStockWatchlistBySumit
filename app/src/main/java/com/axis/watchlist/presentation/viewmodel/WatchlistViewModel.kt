package com.axis.watchlist.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axis.watchlist.domain.model.SimulationSpeed
import com.axis.watchlist.domain.model.SortOption
import com.axis.watchlist.domain.model.StreamSource
import com.axis.watchlist.domain.usecase.ManageWatchlistStreamUseCase
import com.axis.watchlist.domain.usecase.ObserveWatchlistStreamUseCase
import com.axis.watchlist.presentation.model.StockUiMapper
import com.axis.watchlist.presentation.model.WatchlistUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * MVVM ViewModel managing the reactive state of the Watchlist screen.
 *
 * Uses Kotlin Coroutines & [StateFlow] with [conflate] and [flowOn] so that
 * high-frequency price updates are filtered, sorted, and mapped to [@Immutable]
 * [com.axis.watchlist.presentation.model.StockRowUiModel] instances on a background
 * worker thread before reaching Jetpack Compose.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WatchlistViewModel(
    private val observeWatchlistStreamUseCase: ObserveWatchlistStreamUseCase,
    private val manageWatchlistStreamUseCase: ManageWatchlistStreamUseCase,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private data class FilterConfig(
        val searchQuery: String = "",
        val sortOption: SortOption = SortOption.DEFAULT,
        val onlyPinned: Boolean = false
    )

    private data class UiControlsState(
        val selectedSymbol: String? = null,
        val isPaused: Boolean = false,
        val showPerformanceHud: Boolean = true
    )

    private val filterConfig = MutableStateFlow(FilterConfig())
    private val uiControls = MutableStateFlow(UiControlsState())

    private val filteredTickersFlow = filterConfig.flatMapLatest { config ->
        observeWatchlistStreamUseCase(
            searchQuery = config.searchQuery,
            sortOption = config.sortOption,
            onlyPinned = config.onlyPinned
        )
    }

    val uiState: StateFlow<WatchlistUiState> = combine(
        filteredTickersFlow,
        manageWatchlistStreamUseCase.observeConnectionState(),
        manageWatchlistStreamUseCase.observeActiveSource(),
        manageWatchlistStreamUseCase.observeSimulationSpeed(),
        manageWatchlistStreamUseCase.observeTicksPerSecond()
    ) { tickers, connectionState, activeSource, simulationSpeed, ticksPerSec ->
        val uiModels = tickers.map { ticker ->
            StockUiMapper.mapToUiModel(ticker, activeSource)
        }
        val breadth = StockUiMapper.computeMarketBreadth(tickers)
        WatchlistUiState(
            stocks = uiModels,
            connectionState = connectionState,
            activeSource = activeSource,
            simulationSpeed = simulationSpeed,
            ticksPerSecond = ticksPerSec,
            marketBreadth = breadth
        )
    }
        .combine(filterConfig) { baseState, config ->
            baseState.copy(
                searchQuery = config.searchQuery,
                sortOption = config.sortOption,
                onlyPinned = config.onlyPinned
            )
        }
        .combine(uiControls) { state, controls ->
            state.copy(
                selectedStockSymbol = controls.selectedSymbol,
                isStreamPaused = controls.isPaused,
                showPerformanceHud = controls.showPerformanceHud
            )
        }
        .conflate()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WatchlistUiState()
        )

    init {
        manageWatchlistStreamUseCase.startStream()
    }

    fun onSearchQueryChanged(query: String) {
        filterConfig.value = filterConfig.value.copy(searchQuery = query)
    }

    fun onSortOptionSelected(option: SortOption) {
        filterConfig.value = filterConfig.value.copy(sortOption = option)
    }

    fun onToggleOnlyPinned() {
        filterConfig.value = filterConfig.value.copy(onlyPinned = !filterConfig.value.onlyPinned)
    }

    fun onTogglePinStock(symbol: String) {
        viewModelScope.launch {
            manageWatchlistStreamUseCase.togglePinStock(symbol)
        }
    }

    fun onSelectStock(symbol: String) {
        uiControls.value = uiControls.value.copy(selectedSymbol = symbol)
    }

    fun onDismissStockDetail() {
        uiControls.value = uiControls.value.copy(selectedSymbol = null)
    }

    fun onSwitchStreamSource(source: StreamSource) {
        viewModelScope.launch {
            uiControls.value = uiControls.value.copy(selectedSymbol = null, isPaused = false)
            manageWatchlistStreamUseCase.switchSource(source)
        }
    }

    fun onChangeSimulationSpeed(speed: SimulationSpeed) {
        viewModelScope.launch {
            manageWatchlistStreamUseCase.setSimulationSpeed(speed)
        }
    }

    fun onToggleStreamPause() {
        val currentlyPaused = uiControls.value.isPaused
        if (currentlyPaused) {
            uiControls.value = uiControls.value.copy(isPaused = false)
            manageWatchlistStreamUseCase.startStream()
        } else {
            uiControls.value = uiControls.value.copy(isPaused = true)
            manageWatchlistStreamUseCase.stopStream()
        }
    }

    fun onReconnect() {
        viewModelScope.launch {
            uiControls.value = uiControls.value.copy(isPaused = false)
            manageWatchlistStreamUseCase.reconnect()
        }
    }

    fun onTogglePerformanceHud() {
        uiControls.value = uiControls.value.copy(
            showPerformanceHud = !uiControls.value.showPerformanceHud
        )
    }

    override fun onCleared() {
        super.onCleared()
        manageWatchlistStreamUseCase.stopStream()
    }
}
