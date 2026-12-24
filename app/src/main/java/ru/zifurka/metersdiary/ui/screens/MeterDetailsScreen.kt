package ru.zifurka.metersdiary.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.data.Meter
import ru.zifurka.metersdiary.domain.MeterCalculator
import ru.zifurka.metersdiary.ui.components.ConfirmDialog
import ru.zifurka.metersdiary.ui.components.MeterTypeIcon
import ru.zifurka.metersdiary.ui.components.visualFor
import ru.zifurka.metersdiary.util.Formatters
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterDetailsScreen(
    meter: Meter?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleteMeter: () -> Unit,
    onSaveReading: (YearMonth, Double) -> Unit,
    onDeleteReading: (YearMonth) -> Unit,
) {
    if (meter == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("Счётчик") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Назад",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Счётчик не найден",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onBack) {
                        Text("Вернуться назад")
                    }
                }
            }
        }
        return
    }

    val currentMonth = remember { YearMonth.now() }
    var showReadingDialog by remember(meter.id) { mutableStateOf(false) }
    var readingMonth by remember(meter.id) { mutableStateOf(currentMonth) }
    var pendingDeleteReading by remember(meter.id) { mutableStateOf<YearMonth?>(null) }
    var showDeleteMeterDialog by remember(meter.id) { mutableStateOf(false) }

    val readings = remember(meter.readings) {
        MeterCalculator.sortedReadings(meter).asReversed()
    }
    val currentReading = MeterCalculator.readingFor(meter, currentMonth)
    val currentConsumption = MeterCalculator.consumptionFor(meter, currentMonth)
    val currentCost = MeterCalculator.costFor(meter, currentMonth)
    val latest = MeterCalculator.latestReading(meter)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Счётчик",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Редактировать счётчик",
                        )
                    }
                    IconButton(onClick = { showDeleteMeterDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Удалить счётчик",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") {
                MeterHeroCard(meter = meter, latest = latest)
            }
            item(key = "stats") {
                MonthStatsRow(
                    consumption = currentConsumption,
                    cost = currentCost,
                    unit = meter.unit,
                    month = currentMonth,
                )
            }
            item(key = "action") {
                Button(
                    onClick = {
                        readingMonth = currentMonth
                        showReadingDialog = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = if (currentReading != null) {
                            Icons.Rounded.Edit
                        } else {
                            Icons.Rounded.Add
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (currentReading != null) {
                            "Изменить показание"
                        } else {
                            "Внести показание"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            item(key = "readings-title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Показания по месяцам",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = readings.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (readings.isEmpty()) {
                item(key = "readings-empty") {
                    EmptyReadingsCard()
                }
            } else {
                items(
                    items = readings,
                    key = { it.month.toString() },
                ) { point ->
                    ReadingRowCard(
                        meter = meter,
                        point = point,
                        onClick = {
                            readingMonth = point.month
                            showReadingDialog = true
                        },
                    )
                }
            }

            item(key = "params-title") {
                Text(
                    text = "Параметры счётчика",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                )
            }
            item(key = "params") {
                MeterParamsCard(meter)
            }
            item(key = "footnote") {
                Text(
                    text = "Расчёт носит справочный характер и не заменяет квитанцию.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp),
                )
            }
        }
    }

    if (showReadingDialog) {
        ReadingDialog(
            meter = meter,
            initialMonth = readingMonth,
            onDismiss = { showReadingDialog = false },
            onSave = { month, value -> onSaveReading(month, value) },
            onDelete = { month ->
                showReadingDialog = false
                pendingDeleteReading = month
            },
        )
    }

    pendingDeleteReading?.let { month ->
        ConfirmDialog(
            title = "Удалить показание?",
            text = "Показание за ${Formatters.formatMonthLower(month)} будет удалено. Расход за последующие месяцы пересчитается автоматически.",
            confirmText = "Удалить",
            onConfirm = {
                onDeleteReading(month)
                pendingDeleteReading = null
            },
            onDismiss = { pendingDeleteReading = null },
        )
    }

    if (showDeleteMeterDialog) {
        ConfirmDialog(
            title = "Удалить счётчик?",
            text = "Счётчик «${meter.name}» и все его показания будут удалены. Это действие нельзя отменить.",
            confirmText = "Удалить",
            onConfirm = {
                showDeleteMeterDialog = false
                onDeleteMeter()
            },
            onDismiss = { showDeleteMeterDialog = false },
        )
    }
}

@Composable
private fun MeterHeroCard(
    meter: Meter,
    latest: MeterCalculator.ReadingPoint?,
) {
    val visual = visualFor(meter.type)
    val subtitle = buildString {
        append(meter.type.label)
        if (meter.serialNumber.isNotBlank()) {
            append(" · № ")
            append(meter.serialNumber)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        visual.tint.copy(alpha = 0.24f),
                        visual.tint.copy(alpha = 0.06f),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MeterTypeIcon(
                    type = meter.type,
                    modifier = Modifier.size(58.dp),
                    iconSize = 30.dp,
                    corner = 18.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = meter.name,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = if (latest != null) "Последнее показание" else "Начальное показание",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = Formatters.formatReading(latest?.value ?: meter.initialReading, meter.unit),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (latest != null) {
                    "За ${Formatters.formatMonthLower(latest.month)}"
                } else {
                    "Отсчёт для первого расчёта"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MonthStatsRow(
    consumption: Double?,
    cost: Double?,
    unit: String,
    month: YearMonth,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            label = "Расход за ${Formatters.monthNameLower(month)}",
            value = if (consumption != null) {
                "${Formatters.formatNumber(consumption, 3)} $unit"
            } else {
                "—"
            },
            caption = if (consumption != null) "по счётчику" else "нет показаний",
        )
        StatCard(
            modifier = Modifier.weight(1f),
            label = "Стоимость за месяц",
            value = if (cost != null) Formatters.formatMoney(cost) else "—",
            caption = if (cost != null) "по тарифу" else "нет расчёта",
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyReadingsCard() {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Показаний пока нет",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Нажмите «Внести показание» — расход и стоимость рассчитаются автоматически.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ReadingRowCard(
    meter: Meter,
    point: MeterCalculator.ReadingPoint,
    onClick: () -> Unit,
) {
    val consumption = MeterCalculator.consumptionFor(meter, point.month) ?: 0.0
    val cost = MeterCalculator.costFor(meter, point.month) ?: 0.0

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DateRange,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = Formatters.formatMonth(point.month),
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.formatReading(point.value, meter.unit)} · расход " +
                        "${Formatters.formatNumber(consumption, 3)} ${meter.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatMoney(cost),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "изменить",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MeterParamsCard(meter: Meter) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            ParamRow(label = "Тип", value = meter.type.label)
            ParamDivider()
            ParamRow(
                label = "Тариф",
                value = "${Formatters.formatMoney(meter.tariff)} / ${meter.unit}",
            )
            ParamDivider()
            ParamRow(
                label = "Начальное показание",
                value = Formatters.formatReading(meter.initialReading, meter.unit),
            )
            ParamDivider()
            ParamRow(
                label = "Серийный номер",
                value = meter.serialNumber.ifBlank { "—" },
            )
        }
    }
}

@Composable
private fun ParamRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.15f),
        )
    }
}

@Composable
private fun ParamDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
}
