package com.axis.watchlist.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axis.watchlist.presentation.ui.components.StockDetailBottomSheet
import com.axis.watchlist.presentation.ui.components.StockWatchlistRow
import com.axis.watchlist.presentation.ui.components.WatchlistHeader
import com.axis.watchlist.presentation.ui.theme.ObsidianBackground
import com.axis.watchlist.presentation.ui.theme.TextMuted
import com.axis.watchlist.presentation.ui.theme.TextSecondary
import com.axis.watchlist.presentation.viewmodel.WatchlistViewModel

/**
 * Main Watchlist Screen stateful entry point.
 *
 * Uses [collectAsStateWithLifecycle] to automatically pause UI state collection
 * when the app goes into the background, and passes stable method references
 * to child composables to prevent unnecessary lambda allocations or recompositions.
 */
@Composable
fun WatchlistScreen(
    viewModel: WatchlistViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val onRowClick = remember(viewModel) { viewModel::onSelectStock }
    val onTogglePin = remember(viewModel) { viewModel::onTogglePinStock }
    val onSwitchSource = remember(viewModel) { viewModel::onSwitchStreamSource }
    val onChangeSpeed = remember(viewModel) { viewModel::onChangeSimulationSpeed }
    val onSearchChange = remember(viewModel) { viewModel::onSearchQueryChanged }
    val onSortSelect = remember(viewModel) { viewModel::onSortOptionSelected }
    val onToggleOnlyPinned = remember(viewModel) { viewModel::onToggleOnlyPinned }
    val onTogglePause = remember(viewModel) { viewModel::onToggleStreamPause }
    val onReconnect = remember(viewModel) { viewModel::onReconnect }
    val onTogglePerfHud = remember(viewModel) { viewModel::onTogglePerformanceHud }
    val onDismissDetail = remember(viewModel) { viewModel::onDismissStockDetail }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBackground)
                .padding(innerPadding)
        ) {
            WatchlistHeader(
                connectionState = uiState.connectionState,
                activeSource = uiState.activeSource,
                simulationSpeed = uiState.simulationSpeed,
                sortOption = uiState.sortOption,
                searchQuery = uiState.searchQuery,
                onlyPinned = uiState.onlyPinned,
                isStreamPaused = uiState.isStreamPaused,
                showPerformanceHud = uiState.showPerformanceHud,
                ticksPerSecond = uiState.ticksPerSecond,
                marketBreadth = uiState.marketBreadth,
                onSwitchSource = onSwitchSource,
                onChangeSimulationSpeed = onChangeSpeed,
                onSearchQueryChange = onSearchChange,
                onSortOptionSelect = onSortSelect,
                onToggleOnlyPinned = onToggleOnlyPinned,
                onToggleStreamPause = onTogglePause,
                onReconnect = onReconnect,
                onTogglePerformanceHud = onTogglePerfHud
            )

            // Column Header Labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "INSTRUMENT / VOL",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = "TREND (24T)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = "LAST PRICE / 24H CHG",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }

            if (uiState.stocks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No instruments match your filter criteria.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = uiState.stocks,
                        key = { stock -> stock.symbol },
                        contentType = { "watchlist_stock_row" }
                    ) { stockItem ->
                        StockWatchlistRow(
                            item = stockItem,
                            showPerformanceHud = uiState.showPerformanceHud,
                            onRowClick = onRowClick,
                            onTogglePin = onTogglePin
                        )
                    }
                }
            }
        }

        // Interactive Stock Detail Bottom Sheet
        uiState.selectedStock?.let { selected ->
            StockDetailBottomSheet(
                stock = selected,
                onDismiss = onDismissDetail,
                onTogglePin = onTogglePin
            )
        }
    }
}
