package com.axis.watchlist.presentation.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axis.watchlist.domain.model.PriceDirection
import com.axis.watchlist.presentation.model.StockRowUiModel
import com.axis.watchlist.presentation.ui.theme.AxisBurgundy
import com.axis.watchlist.presentation.ui.theme.BearishRed
import com.axis.watchlist.presentation.ui.theme.BearishRedDim
import com.axis.watchlist.presentation.ui.theme.BullishGreen
import com.axis.watchlist.presentation.ui.theme.BullishGreenDim
import com.axis.watchlist.presentation.ui.theme.GoldPin
import com.axis.watchlist.presentation.ui.theme.SlateBorder
import com.axis.watchlist.presentation.ui.theme.SlateCardElevated
import com.axis.watchlist.presentation.ui.theme.SlateSurface
import com.axis.watchlist.presentation.ui.theme.TextMuted
import com.axis.watchlist.presentation.ui.theme.TextPrimary
import com.axis.watchlist.presentation.ui.theme.TextSecondary

/**
 * Interactive real-time stock detail bottom sheet showing live streaming price chart,
 * Day's Low-to-High range indicator, Bid/Ask orderbook spread, and OHLCV metrics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailBottomSheet(
    stock: StockRowUiModel,
    onDismiss: () -> Unit,
    onTogglePin: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accentColor = if (stock.isPositiveDayChange) BullishGreen else BearishRed
    val chipBg = if (stock.isPositiveDayChange) BullishGreenDim else BearishRedDim

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header: Symbol + Live Streaming Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stock.displaySymbol,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Surface(
                            color = SlateCardElevated,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = stock.exchange,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stock.companyName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    val directionPrefix = when (stock.direction) {
                        PriceDirection.UP -> "▲ "
                        PriceDirection.DOWN -> "▼ "
                        PriceDirection.UNCHANGED -> ""
                    }
                    val tickColor = when (stock.direction) {
                        PriceDirection.UP -> BullishGreen
                        PriceDirection.DOWN -> BearishRed
                        PriceDirection.UNCHANGED -> TextPrimary
                    }

                    Text(
                        text = "$directionPrefix${stock.formattedPrice}",
                        style = MaterialTheme.typography.titleLarge,
                        color = tickColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = chipBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${stock.formattedPriceChange} (${stock.formattedPercentChange})",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Live Streaming Area Chart Card
            Surface(
                color = SlateCardElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "LIVE TICK TRAJECTORY (LAST 24 TICKS)",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "Last Δ: ${stock.formattedTickDelta} • Tick #${stock.tickSequence}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val pts = stock.sparkline
                        if (pts.size < 2) return@Canvas

                        // Subtle horizontal grid lines
                        for (row in 1..3) {
                            val yGrid = size.height * (row / 4f)
                            drawLine(
                                color = SlateBorder.copy(alpha = 0.6f),
                                start = Offset(0f, yGrid),
                                end = Offset(size.width, yGrid),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val linePath = Path()
                        val fillPath = Path()
                        val stepX = size.width / (pts.size - 1).coerceAtLeast(1)

                        for (i in 0 until pts.size) {
                            val x = i * stepX
                            val y = size.height * (1f - pts[i])
                            if (i == 0) {
                                linePath.moveTo(x, y)
                                fillPath.moveTo(x, size.height)
                                fillPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                fillPath.lineTo(x, y)
                            }
                        }

                        fillPath.lineTo(size.width, size.height)
                        fillPath.close()

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.32f),
                                    Color.Transparent
                                )
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Day's Low-to-High Range Indicator
            Surface(
                color = SlateCardElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "24h Low: ${stock.formattedLow}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BearishRed
                        )
                        Text(
                            text = "Day's Range",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                        Text(
                            text = "24h High: ${stock.formattedHigh}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BullishGreen
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(SlateSurface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(stock.dayRangeFraction.coerceIn(0.05f, 1f))
                                .height(6.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(BearishRed, BullishGreen)
                                    )
                                )
                        )
                    }
                }
            }

            // OHLC & Orderbook Spread Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "OPEN PRICE",
                    value = stock.formattedOpen,
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "24H VOLUME",
                    value = stock.formattedVolume,
                    valueColor = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "BEST BID",
                    value = stock.formattedBid,
                    valueColor = BullishGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "BEST ASK",
                    value = stock.formattedAsk,
                    valueColor = BearishRed,
                    modifier = Modifier.weight(1f)
                )
            }

            // Pin / Unpin Button
            Button(
                onClick = { onTogglePin(stock.symbol) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (stock.isPinned) SlateCardElevated else AxisBurgundy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (stock.isPinned) "★ Pinned to Top of Watchlist (Tap to Unpin)" else "Pin ${stock.displaySymbol} to Top of Watchlist",
                    color = if (stock.isPinned) GoldPin else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateCardElevated,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
