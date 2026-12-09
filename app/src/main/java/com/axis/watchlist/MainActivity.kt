package com.axis.watchlist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.axis.watchlist.presentation.ui.WatchlistScreen
import com.axis.watchlist.presentation.ui.theme.AxisWatchlistTheme
import com.axis.watchlist.presentation.viewmodel.WatchlistViewModel

/**
 * Single-Activity host rendering the Jetpack Compose Real-Time Stock Watchlist.
 */
class MainActivity : ComponentActivity() {

    private val watchlistViewModel: WatchlistViewModel by viewModels {
        (application as WatchlistApplication).appContainer.viewModelFactory
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#090D16")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#090D16"))
        )
        setContent {
            AxisWatchlistTheme {
                WatchlistScreen(viewModel = watchlistViewModel)
            }
        }
    }
}
