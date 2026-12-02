package com.habitflow.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.theme.HabitFlowThemeTokens
import com.habitflow.app.ui.theme.MonoMetricMedium

@Composable
fun ProgressRing(
    progress: Float,
    centerLabel: String,
    centerSubLabel: String? = null,
    size: Dp = 88.dp,
    strokeWidth: Dp = 8.dp,
    accentColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val tokens = HabitFlowThemeTokens.colors
    val activeColor = accentColor ?: tokens.vibrantAccent
    val trackColor = tokens.cardBorder
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "ringProgress"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MonoMetricMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (centerSubLabel != null) {
                Text(
                    text = centerSubLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )
            }
        }
    }
}

data class BarChartPoint(
    val label: String,
    val value: Float,
    val highlight: Boolean = false
)

@Composable
fun ForestBarChart(
    points: List<BarChartPoint>,
    unitSuffix: String,
    barColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val tokens = HabitFlowThemeTokens.colors
    val activeColor = barColor ?: tokens.vibrantAccent
    val inactiveColor = tokens.navActivePill
    val maxVal = (points.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val count = points.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.46f).coerceIn(10f, 36f)
            val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

            points.forEachIndexed { index, pt ->
                val ratio = (pt.value / maxVal).coerceIn(0f, 1f)
                val barHeight = (size.height * 0.9f * ratio).coerceAtLeast(if (pt.value > 0f) 10f else 4f)
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight

                // Track background
                drawRoundRect(
                    color = tokens.cardBorder.copy(alpha = 0.45f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = corner
                )
                // Active bar
                drawRoundRect(
                    color = if (pt.highlight || pt.value > 0f) activeColor else inactiveColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = corner
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.highlight) tokens.vibrantAccent else tokens.mutedText,
                        fontWeight = if (pt.highlight) FontWeight.Bold else FontWeight.Normal
                    )
                    if (pt.value > 0f) {
                        Text(
                            text = "${pt.value.toInt()}$unitSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

data class DonutSegment(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
fun SegmentedDistributionBar(
    segments: List<DonutSegment>,
    modifier: Modifier = Modifier
) {
    val tokens = HabitFlowThemeTokens.colors
    val total = segments.sumOf { it.count }.coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = tokens.cardBorder,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            if (total > 0) {
                var currentX = 0f
                segments.forEach { seg ->
                    if (seg.count > 0) {
                        val segWidth = (seg.count.toFloat() / total.toFloat()) * size.width
                        drawRoundRect(
                            color = seg.color,
                            topLeft = Offset(currentX, 0f),
                            size = Size(segWidth.coerceAtLeast(6f), size.height),
                            cornerRadius = radius
                        )
                        currentX += segWidth
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            segments.forEach { seg ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(seg.color)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${seg.label} (${seg.count})",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }
        }
    }
}
