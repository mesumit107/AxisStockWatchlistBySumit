package com.axis.watchlist.presentation.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axis.watchlist.domain.model.ConnectionState
import com.axis.watchlist.domain.model.SimulationSpeed
import com.axis.watchlist.domain.model.SortOption
import com.axis.watchlist.domain.model.StreamSource
import com.axis.watchlist.presentation.model.MarketBreadthUiModel
import com.axis.watchlist.presentation.ui.theme.AccentCyan
import com.axis.watchlist.presentation.ui.theme.AxisBurgundy
import com.axis.watchlist.presentation.ui.theme.AxisBurgundyLight
import com.axis.watchlist.presentation.ui.theme.BearishRed
import com.axis.watchlist.presentation.ui.theme.BullishGreen
import com.axis.watchlist.presentation.ui.theme.GoldPin
import com.axis.watchlist.presentation.ui.theme.SlateBorder
import com.axis.watchlist.presentation.ui.theme.SlateCardElevated
import com.axis.watchlist.presentation.ui.theme.SlateSurface
import com.axis.watchlist.presentation.ui.theme.TextMuted
import com.axis.watchlist.presentation.ui.theme.TextPrimary
import com.axis.watchlist.presentation.ui.theme.TextSecondary

@Composable
fun WatchlistHeader(
    connectionState: ConnectionState,
    activeSource: StreamSource,
    simulationSpeed: SimulationSpeed,
    sortOption: SortOption,
    searchQuery: String,
    onlyPinned: Boolean,
    isStreamPaused: Boolean,
    showPerformanceHud: Boolean,
    ticksPerSecond: Int,
    marketBreadth: MarketBreadthUiModel,
    onSwitchSource: (StreamSource) -> Unit,
    onChangeSimulationSpeed: (SimulationSpeed) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionSelect: (SortOption) -> Unit,
    onToggleOnlyPinned: () -> Unit,
    onToggleStreamPause: () -> Unit,
    onReconnect: () -> Unit,
    onTogglePerformanceHud: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Brand Row + Live Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = AxisBurgundy,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "AXIS DIRECT",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "Real-Time Watchlist",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                ConnectionStatusBadge(
                    connectionState = connectionState,
                    ticksPerSecond = ticksPerSecond,
                    isStreamPaused = isStreamPaused
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Perf HUD toggle button
                IconButton(
                    onClick = onTogglePerformanceHud,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showPerformanceHud) AccentCyan.copy(alpha = 0.18f) else SlateCardElevated)
                ) {
                    Icon(
                        imageVector = WatchlistIcons.Speedometer,
                        contentDescription = "Toggle Recomposition HUD",
                        tint = if (showPerformanceHud) AccentCyan else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Pause / Resume stream button
                IconButton(
                    onClick = onToggleStreamPause,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SlateCardElevated)
                ) {
                    Icon(
                        imageVector = if (isStreamPaused) Icons.Default.PlayArrow else WatchlistIcons.Pause,
                        contentDescription = if (isStreamPaused) "Resume Stream" else "Pause Stream",
                        tint = if (isStreamPaused) BullishGreen else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Reconnect button
                IconButton(
                    onClick = onReconnect,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SlateCardElevated)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reconnect WebSocket",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Data Stream Switcher + Tick Speed Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StreamSource.entries.forEach { source ->
                val selected = source == activeSource
                Surface(
                    color = if (selected) AxisBurgundy else SlateCardElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = 1.dp,
                            color = if (selected) AxisBurgundyLight else SlateBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSwitchSource(source) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = source.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = source.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) TextPrimary.copy(alpha = 0.8f) else TextMuted,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Market Breadth Summary & Simulation Cadence Pills
        Surface(
            color = SlateCardElevated,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "▲ ${marketBreadth.gainersCount} Up",
                            style = MaterialTheme.typography.labelMedium,
                            color = BullishGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "▼ ${marketBreadth.losersCount} Down",
                            style = MaterialTheme.typography.labelMedium,
                            color = BearishRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Top: ${marketBreadth.topGainerSymbol} (${marketBreadth.topGainerPercent})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    // Speed pills for stress testing Compose UI
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SimulationSpeed.entries.forEach { speed ->
                            val isSelected = speed == simulationSpeed
                            Surface(
                                color = if (isSelected) AccentCyan.copy(alpha = 0.22f) else SlateSurface,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .clickable { onChangeSimulationSpeed(speed) }
                            ) {
                                Text(
                                    text = speed.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) AccentCyan else TextMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Visual Market Breadth Ratio Bar
                val total = (marketBreadth.gainersCount + marketBreadth.losersCount).coerceAtLeast(1)
                val greenRatio = (marketBreadth.gainersCount.toFloat() / total).coerceIn(0.1f, 0.9f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(greenRatio)
                            .height(4.dp)
                            .background(BullishGreen)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f - greenRatio)
                            .height(4.dp)
                            .background(BearishRed)
                    )
                }
            }
        }

        // Search Box + Sort Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SlateCardElevated)
                    .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search symbol or company (e.g. BTC, AXIS)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = TextPrimary,
                                fontSize = 12.sp
                            ),
                            cursorBrush = SolidColor(AxisBurgundyLight),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                    }
                }
            }
        }

        // Sort & Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pinned filter chip
            Surface(
                color = if (onlyPinned) GoldPin.copy(alpha = 0.2f) else SlateCardElevated,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = if (onlyPinned) GoldPin else SlateBorder,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onToggleOnlyPinned() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = WatchlistIcons.PinFilled,
                        contentDescription = null,
                        tint = if (onlyPinned) GoldPin else TextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Pinned",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (onlyPinned) GoldPin else TextSecondary
                    )
                }
            }

            SortOption.entries.forEach { option ->
                val isSelected = option == sortOption
                Surface(
                    color = if (isSelected) AxisBurgundy.copy(alpha = 0.85f) else SlateCardElevated,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = if (isSelected) AxisBurgundyLight else SlateBorder,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onSortOptionSelect(option) }
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusBadge(
    connectionState: ConnectionState,
    ticksPerSecond: Int,
    isStreamPaused: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val (dotColor, statusText) = when {
        isStreamPaused -> Color(0xFFF59E0B) to "Stream Paused"
        connectionState is ConnectionState.Connected -> {
            BullishGreen to "${connectionState.endpointLabel} • $ticksPerSecond ticks/s"
        }
        connectionState is ConnectionState.Connecting -> {
            AccentCyan to "Connecting to WebSocket feed..."
        }
        connectionState is ConnectionState.Reconnecting -> {
            Color(0xFFF59E0B) to "Reconnecting (#${connectionState.attempt}) • ${connectionState.reason}"
        }
        connectionState is ConnectionState.Disconnected -> {
            BearishRed to (connectionState.reason ?: "Disconnected")
        }
        else -> TextMuted to "Idle"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .graphicsLayer {
                    alpha = if (isStreamPaused) 1f else pulseAlpha
                }
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            fontSize = 11.sp
        )
    }
}
