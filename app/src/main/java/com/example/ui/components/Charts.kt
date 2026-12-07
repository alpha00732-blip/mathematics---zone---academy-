package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.CategorySlice
import com.example.ui.MonthlyCashFlowPoint
import com.example.ui.theme.MathZoneColors
import com.example.ui.theme.MonoTextStyles
import com.example.util.CurrencyFormatter
import java.util.Locale
import kotlin.math.max

@Composable
fun CashFlowBarChart(
    points: List<MonthlyCashFlowPoint>,
    currencyCode: String,
    modifier: Modifier = Modifier,
) {
    val ext = MathZoneColors.extended
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val maxVal = remember(points) {
        max(1.0, points.maxOfOrNull { max(it.income, it.expense) } ?: 1.0)
    }
    val hasData = remember(points) { points.any { it.income > 0.0 || it.expense > 0.0 } }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(color = ext.income, label = "Income")
                LegendDot(color = ext.expense, label = "Expenses")
            }
            if (hasData) {
                Text(
                    text = "Peak ${CurrencyFormatter.formatCompact(maxVal, currencyCode)}",
                    style = MonoTextStyles.AxisLabel,
                    color = labelColor,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) {
            val w = size.width
            val h = size.height
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            val lines = 3
            for (i in 0..lines) {
                val y = h - (h * i / lines.toFloat())
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (i == 0) 2f else 1.2f,
                    pathEffect = if (i == 0) null else dash,
                )
            }

            if (points.isEmpty()) return@Canvas
            val groupWidth = w / points.size
            val barWidth = (groupWidth * 0.28f).coerceIn(8f, 32f)
            val gap = (barWidth * 0.24f).coerceAtLeast(3f)
            val corner = CornerRadius(barWidth * 0.32f, barWidth * 0.32f)
            val anim = progress.value

            points.forEachIndexed { idx, pt ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val incHeight = if (hasData) {
                    ((pt.income / maxVal).toFloat() * (h - 10f) * anim)
                } else {
                    4f
                }
                val expHeight = if (hasData) {
                    ((pt.expense / maxVal).toFloat() * (h - 10f) * anim)
                } else {
                    4f
                }

                if (incHeight > 1f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(ext.income, ext.income.copy(alpha = 0.72f)),
                            startY = h - incHeight,
                            endY = h,
                        ),
                        topLeft = Offset(centerX - barWidth - gap / 2f, h - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = corner,
                    )
                }
                if (expHeight > 1f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(ext.expense, ext.expense.copy(alpha = 0.72f)),
                            startY = h - expHeight,
                            endY = h,
                        ),
                        topLeft = Offset(centerX + gap / 2f, h - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = corner,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MonoTextStyles.AxisLabel,
                    color = labelColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    slices: List<CategorySlice>,
    totalExpense: Double,
    currencyCode: String,
    modifier: Modifier = Modifier,
) {
    val palette = MathZoneColors.extended.chartPalette
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sweepAnim = remember { Animatable(0f) }

    LaunchedEffect(slices) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier.size(126.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(126.dp)) {
                val strokeWidth = size.minDimension * 0.19f
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth),
                )

                var start = -90f
                val gapDegrees = if (slices.size > 1) 2.5f else 0f
                slices.forEachIndexed { idx, slice ->
                    val rawSweep = (slice.percentage / 100f) * 360f * sweepAnim.value
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(0.5f)
                    if (rawSweep > 0.2f) {
                        drawArc(
                            color = palette[idx % palette.size],
                            startAngle = start + gapDegrees / 2f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                        )
                    }
                    start += rawSweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "SPENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = CurrencyFormatter.formatCompact(totalExpense, currencyCode),
                    style = MonoTextStyles.MetricMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            slices.forEachIndexed { idx, slice ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(palette[idx % palette.size])
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = slice.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = String.format(Locale.US, "%.0f%%", slice.percentage),
                        style = MonoTextStyles.AxisLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun ScoreTrendChart(
    percentages: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val anim = remember { Animatable(0f) }

    LaunchedEffect(percentages) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 14f
            val padY = 12f
            val usableW = (w - padX * 2).coerceAtLeast(1f)
            val usableH = (h - padY * 2).coerceAtLeast(1f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)

            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padY + usableH * (1f - frac)
                drawLine(
                    color = gridColor,
                    start = Offset(padX, y),
                    end = Offset(w - padX, y),
                    strokeWidth = 1.2f,
                    pathEffect = if (frac == 0f) null else dash,
                )
            }

            if (percentages.isEmpty()) return@Canvas
            val pts = percentages.mapIndexed { idx, pct ->
                val x = if (percentages.size == 1) w / 2f
                else padX + usableW * (idx.toFloat() / (percentages.size - 1).toFloat())
                val clamped = (pct.toFloat().coerceIn(0f, 100f) / 100f) * anim.value
                val y = padY + usableH * (1f - clamped)
                Offset(x, y)
            }

            if (pts.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(pts.first().x, padY + usableH)
                    pts.forEach { lineTo(it.x, it.y) }
                    lineTo(pts.last().x, padY + usableH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        startY = padY,
                        endY = padY + usableH,
                    ),
                )
                val strokePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(
                        width = 5f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }

            pts.forEachIndexed { idx, p ->
                val isLast = idx == pts.lastIndex
                drawCircle(
                    color = if (isLast) accentColor else lineColor,
                    radius = if (isLast) 9f else 6.5f,
                    center = p,
                )
                drawCircle(
                    color = Color.White,
                    radius = if (isLast) 4f else 2.8f,
                    center = p,
                )
            }
        }
        if (labels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = labels.first(),
                    style = MonoTextStyles.AxisLabel,
                    color = labelColor,
                )
                if (labels.size > 1) {
                    Text(
                        text = labels.last(),
                        style = MonoTextStyles.AxisLabel,
                        color = labelColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
