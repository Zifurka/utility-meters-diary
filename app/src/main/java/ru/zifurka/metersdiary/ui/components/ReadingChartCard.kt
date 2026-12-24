package ru.zifurka.metersdiary.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.model.ReadingWithMeter
import ru.zifurka.metersdiary.domain.ChartPoint
import ru.zifurka.metersdiary.domain.NormalizedChartPoint
import ru.zifurka.metersdiary.domain.ReadingChart
import ru.zifurka.metersdiary.util.Formatters

private fun lerpOffset(a: Offset, b: Offset, fraction: Float): Offset =
    Offset(
        x = a.x + (b.x - a.x) * fraction,
        y = a.y + (b.y - a.y) * fraction,
    )

/**
 * Карточка с анимированным графиком изменения показаний выбранного счётчика.
 * График рисуется вручную на Canvas: линия «прорисовывается» слева направо
 * через Animatable, область под линией заливается градиентом, точки появляются
 * по мере раскрытия линии.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingChartCard(
    readings: List<ReadingWithMeter>,
    modifier: Modifier = Modifier,
) {
    val meters = remember(readings) {
        readings.map { it.meter }
            .distinctBy { it.id }
            .sortedBy { it.name.lowercase() }
    }
    var selectedMeterId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedMeter = meters.firstOrNull { it.id == selectedMeterId } ?: meters.firstOrNull()

    val plainReadings = remember(readings) { readings.map { it.reading } }
    val points = remember(selectedMeter?.id, plainReadings) {
        selectedMeter?.let { meter -> ReadingChart.pointsFor(meter.id, plainReadings) } ?: emptyList()
    }
    val normalized = remember(points) { ReadingChart.normalize(points) }
    val valueRange = remember(points) { ReadingChart.valueRange(points) }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(selectedMeter?.id, points) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        )
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.chart_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (selectedMeter != null) {
                            stringResource(
                                R.string.chart_meter_subtitle,
                                selectedMeter.name,
                                selectedMeter.unit,
                            )
                        } else {
                            stringResource(R.string.chart_select_meter)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            if (meters.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    meters.forEach { meter ->
                        AppChoiceChip(
                            label = meter.name,
                            selected = meter.id == selectedMeter?.id,
                            onClick = { selectedMeterId = meter.id },
                        )
                    }
                }
            }

            if (points.isEmpty() || normalized.isEmpty() || valueRange == null || selectedMeter == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.chart_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .width(58.dp)
                            .height(176.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = Formatters.formatNumber(valueRange.high, 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = Formatters.formatNumber(valueRange.middle, 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = Formatters.formatNumber(valueRange.low, 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        val primary = MaterialTheme.colorScheme.primary
                        val surface = MaterialTheme.colorScheme.surface
                        val gridColor = MaterialTheme.colorScheme.outlineVariant
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(172.dp),
                        ) {
                            val leftInset = 10.dp.toPx()
                            val rightInset = 10.dp.toPx()
                            val verticalInset = 10.dp.toPx()
                            val chartWidth = (size.width - leftInset - rightInset).coerceAtLeast(1f)
                            val chartHeight = (size.height - verticalInset * 2).coerceAtLeast(1f)
                            val bottomY = size.height - verticalInset

                            // Горизонтальная сетка.
                            for (line in 0..4) {
                                val y = size.height * line / 4f
                                drawLine(
                                    color = gridColor.copy(alpha = 0.55f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }

                            fun toOffset(point: NormalizedChartPoint): Offset = Offset(
                                x = leftInset + point.x * chartWidth,
                                y = verticalInset + (1f - point.y) * chartHeight,
                            )

                            val animated = progress.value
                            if (normalized.size == 1) {
                                val p = toOffset(normalized.first())
                                val reveal = animated.coerceIn(0f, 1f)
                                drawCircle(
                                    color = primary.copy(alpha = 0.18f * reveal),
                                    radius = 10.dp.toPx() * reveal,
                                    center = p,
                                )
                                drawCircle(
                                    color = surface,
                                    radius = 6.dp.toPx() * reveal,
                                    center = p,
                                )
                                drawCircle(
                                    color = primary,
                                    radius = 4.5.dp.toPx() * reveal,
                                    center = p,
                                )
                            } else {
                                val rawPosition = animated.coerceIn(0f, 1f) * (normalized.size - 1)
                                val fullIndex = rawPosition.toInt().coerceIn(0, normalized.size - 2)
                                val fraction = (rawPosition - fullIndex).coerceIn(0f, 1f)
                                val pixelPoints = normalized.map(::toOffset)
                                val lastPoint = lerpOffset(
                                    pixelPoints[fullIndex],
                                    pixelPoints[fullIndex + 1],
                                    fraction,
                                )

                                // Область под уже нарисованной частью линии.
                                val areaPath = Path().apply {
                                    moveTo(pixelPoints.first().x, bottomY)
                                    lineTo(pixelPoints.first().x, pixelPoints.first().y)
                                    for (index in 1..fullIndex) {
                                        lineTo(pixelPoints[index].x, pixelPoints[index].y)
                                    }
                                    if (fraction > 0f) {
                                        lineTo(lastPoint.x, lastPoint.y)
                                    }
                                    lineTo(lastPoint.x, bottomY)
                                    close()
                                }
                                drawPath(
                                    path = areaPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            primary.copy(alpha = 0.30f),
                                            primary.copy(alpha = 0.02f),
                                        ),
                                        startY = verticalInset,
                                        endY = bottomY,
                                    ),
                                )

                                // Линия графика.
                                val linePath = Path().apply {
                                    moveTo(pixelPoints.first().x, pixelPoints.first().y)
                                    for (index in 1..fullIndex) {
                                        lineTo(pixelPoints[index].x, pixelPoints[index].y)
                                    }
                                    lineTo(lastPoint.x, lastPoint.y)
                                }
                                drawPath(
                                    path = linePath,
                                    color = primary,
                                    style = Stroke(
                                        width = 3.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                    ),
                                )

                                // Уже появившиеся точки.
                                for (index in 0..fullIndex) {
                                    val point = pixelPoints[index]
                                    drawCircle(
                                        color = surface,
                                        radius = 6.dp.toPx(),
                                        center = point,
                                    )
                                    drawCircle(
                                        color = primary,
                                        radius = 4.dp.toPx(),
                                        center = point,
                                    )
                                }

                                // «Бегунок» на конце анимируемой линии.
                                drawCircle(
                                    color = primary.copy(alpha = 0.18f),
                                    radius = 10.dp.toPx(),
                                    center = lastPoint,
                                )
                                drawCircle(
                                    color = surface,
                                    radius = 6.dp.toPx(),
                                    center = lastPoint,
                                )
                                drawCircle(
                                    color = primary,
                                    radius = 4.5.dp.toPx(),
                                    center = lastPoint,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = Formatters.formatDate(points.first().date),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (points.size > 1) {
                                Text(
                                    text = Formatters.formatDate(points.last().date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                val totalChange = points.last().value - points.first().value
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.chart_points_count, points.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (points.size > 1) {
                        val sign = if (totalChange >= 0) "+" else ""
                        Text(
                            text = stringResource(
                                R.string.chart_change,
                                sign,
                                Formatters.formatNumber(totalChange, 3),
                                selectedMeter.unit,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
