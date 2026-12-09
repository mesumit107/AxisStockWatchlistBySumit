package com.axis.watchlist.presentation.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axis.watchlist.domain.model.PriceDirection
import com.axis.watchlist.presentation.model.ImmutableFloatList
import com.axis.watchlist.presentation.model.StockRowUiModel
import com.axis.watchlist.presentation.ui.theme.BearishFlashOverlay
import com.axis.watchlist.presentation.ui.theme.BearishRed
import com.axis.watchlist.presentation.ui.theme.BearishRedDim
import com.axis.watchlist.presentation.ui.theme.BullishFlashOverlay
import com.axis.watchlist.presentation.ui.theme.BullishGreen
import com.axis.watchlist.presentation.ui.theme.BullishGreenDim
import com.axis.watchlist.presentation.ui.theme.GoldPin
import com.axis.watchlist.presentation.ui.theme.SlateBorder
import com.axis.watchlist.presentation.ui.theme.SlateCardElevated
import com.axis.watchlist.presentation.ui.theme.TextMuted
import com.axis.watchlist.presentation.ui.theme.TextPrimary
import com.axis.watchlist.presentation.ui.theme.TextSecondary

/**
 * Non-observable holder used strictly for telemetry to count how many times a specific row composable
 * has recomposed without triggering additional recompositions itself.
 */
private class RecompositionCounter(var count: Int = 0)

/**
 * High-frequency optimized Watchlist row item.
 *
 * Key Jetpack Compose Performance Optimizations:
 * 1. **Skippable Parameters**: [item] is [@Immutable], allowing Compose to skip this composable completely
 *    whenever other stocks in the Watchlist emit price updates.
 * 2. **Draw-Phase Flash Animation**: The 650ms green/red price-change flash is driven by [flashProgress]
 *    and read exclusively inside [Modifier.drawBehind] and [Modifier.graphicsLayer]. This means all 39+
 *    animation frames execute directly on the RenderNode/Canvas during the Draw phase with **zero**
 *    composable recompositions.
 * 3. **Tabular Numerals (`tnum`)**: Prevents digit width fluctuations from triggering layout invalidation.
 */
@Composable
fun StockWatchlistRow(
    item: StockRowUiModel,
    showPerformanceHud: Boolean,
    onRowClick: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val flashProgress = remember { Animatable(0f) }
    val recompositionCounter = remember { RecompositionCounter(0) }

    SideEffect {
        recompositionCounter.count++
    }

    // Trigger directional flash animation only when a new tick arrives for THIS stock
    LaunchedEffect(item.tickSequence) {
        if (item.tickSequence > 0L && item.direction != PriceDirection.UNCHANGED) {
            flashProgress.snapTo(1f)
            flashProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 650,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val flashBaseColor = when (item.direction) {
        PriceDirection.UP -> BullishFlashOverlay
        PriceDirection.DOWN -> BearishFlashOverlay
        PriceDirection.UNCHANGED -> Color.Transparent
    }

    val dayAccentColor = if (item.isPositiveDayChange) BullishGreen else BearishRed
    val dayChipBackground = if (item.isPositiveDayChange) BullishGreenDim else BearishRedDim
    val cardShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(width = 1.dp, color = SlateBorder, shape = cardShape)
            .drawBehind {
                // Base card background
                drawRoundRect(
                    color = SlateCardElevated,
                    cornerRadius = CornerRadius(14.dp.toPx())
                )

                // Directional price flash overlay read SOLELY in the Draw phase (0 recompositions)
                val progress = flashProgress.value
                if (progress > 0.005f && flashBaseColor != Color.Transparent) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                flashBaseColor.copy(alpha = 0.10f * progress),
                                flashBaseColor.copy(alpha = 0.28f * progress),
                                flashBaseColor.copy(alpha = 0.36f * progress)
                            )
                        ),
                        cornerRadius = CornerRadius(14.dp.toPx())
                    )

                    // Left edge directional pulse bar
                    val barWidth = 4.dp.toPx()
                    drawRoundRect(
                        color = flashBaseColor.copy(alpha = (0.4f + 0.6f * progress).coerceIn(0f, 1f)),
                        topLeft = Offset.Zero,
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(barWidth)
                    )
                }
            }
            .clickable { onRowClick(item.symbol) }
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pin / Favorite button
            IconButton(
                onClick = { onTogglePin(item.symbol) },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (item.isPinned) WatchlistIcons.PinFilled else WatchlistIcons.PinOutlined,
                    contentDescription = if (item.isPinned) "Unpin ${item.displaySymbol}" else "Pin ${item.displaySymbol}",
                    tint = if (item.isPinned) GoldPin else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Symbol, Exchange badge & Company Name
            Column(
                modifier = Modifier.weight(1.15f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.displaySymbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = SlateBorder,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = item.exchange,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 9.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = item.companyName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Vol ${item.formattedVolume}",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                    if (showPerformanceHud) {
                        Text(
                            text = "• Recomp #${recompositionCounter.count}",
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 10.sp,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }

            // Mini Sparkline Chart
            MiniSparklineCanvas(
                points = item.sparkline,
                lineColor = dayAccentColor,
                modifier = Modifier
                    .width(68.dp)
                    .height(34.dp)
                    .padding(horizontal = 4.dp)
            )

            // Live Price, Direction Indicator & 24h Change
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1.05f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.graphicsLayer {
                        val boost = flashProgress.value * 0.04f
                        scaleX = 1f + boost
                        scaleY = 1f + boost
                    }
                ) {
                    val directionArrow = when (item.direction) {
                        PriceDirection.UP -> "▲ "
                        PriceDirection.DOWN -> "▼ "
                        PriceDirection.UNCHANGED -> ""
                    }
                    val priceTextColor = when (item.direction) {
                        PriceDirection.UP -> BullishGreen
                        PriceDirection.DOWN -> BearishRed
                        PriceDirection.UNCHANGED -> TextPrimary
                    }

                    if (directionArrow.isNotEmpty()) {
                        Text(
                            text = directionArrow,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = priceTextColor
                        )
                    }

                    Text(
                        text = item.formattedPrice,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = priceTextColor,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.formattedPriceChange,
                        style = MaterialTheme.typography.labelMedium,
                        color = dayAccentColor,
                        fontSize = 11.sp
                    )

                    Surface(
                        color = dayChipBackground,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.formattedPercentChange,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = dayAccentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniSparklineCanvas(
    points: ImmutableFloatList,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = points.size
        if (count < 2) return@Canvas

        val path = Path()
        val fillPath = Path()
        val stepX = size.width / (count - 1).coerceAtLeast(1)

        for (i in 0 until count) {
            val x = i * stepX
            val y = size.height * (1f - points[i])
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }

        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.25f),
                    lineColor.copy(alpha = 0.0f)
                )
            )
        )

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
