package ru.zifurka.metersdiary.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.domain.MeterCalculator
import ru.zifurka.metersdiary.ui.components.ConfirmDialog
import ru.zifurka.metersdiary.ui.components.MeterTypeIcon
import ru.zifurka.metersdiary.ui.components.visualFor
import ru.zifurka.metersdiary.util.Formatters
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeterDetailsScreen(
    meter: Meter?,
    allReadings: List<Reading>,
    tariffs: List<Tariff>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleteMeter: () -> Unit,
    onAddReading: (String) -> Unit,
    onEditReading: (Long) -> Unit,
    onDeleteReading: (Reading) -> Unit,
) {
    if (meter == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.meter_details_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.common_back),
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
                if (isLoading) {
                    CircularProgressIndicator()
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.meter_not_found),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onBack) {
                            Text(stringResource(R.string.common_back_to_list))
                        }
                    }
                }
            }
        }
        return
    }

    val currentMonth = remember { YearMonth.now() }
    var showDeleteMeterDialog by remember(meter.id) { mutableStateOf(false) }
    var pendingDeleteReading by remember(meter.id) { mutableStateOf<Reading?>(null) }

    val meterReadings = remember(meter.id, allReadings) {
        MeterCalculator.readingsForMeter(meter.id, allReadings).asReversed()
    }
    val latest = remember(meter.id, allReadings) {
        MeterCalculator.latestReading(meter.id, allReadings)
    }
    val monthInfo = remember(meter, allReadings, tariffs, currentMonth) {
        MeterCalculator.monthInfo(meter, allReadings, tariffs, currentMonth)
    }
    val currentTariff = remember(meter, tariffs) {
        MeterCalculator.tariffFor(tariffs, meter, LocalDate.now())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.meter_details_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.meter_edit_content_description),
                        )
                    }
                    IconButton(onClick = { showDeleteMeterDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.meter_delete_content_description),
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
                    consumption = monthInfo.reading?.consumption,
                    cost = monthInfo.cost,
                    hasReading = monthInfo.reading != null,
                    unit = meter.unit,
                    month = currentMonth,
                )
            }
            item(key = "action") {
                Button(
                    onClick = { onAddReading(meter.id) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dashboard_add_reading),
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
                        text = stringResource(R.string.meter_readings_title),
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
                            text = meterReadings.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (meterReadings.isEmpty()) {
                item(key = "readings-empty") {
                    EmptyReadingsCard()
                }
            } else {
                items(
                    items = meterReadings,
                    key = { it.id },
                ) { reading ->
                    ReadingRowCard(
                        meter = meter,
                        reading = reading,
                        cost = MeterCalculator.costFor(reading, meter, tariffs),
                        onClick = { onEditReading(reading.id) },
                        onDelete = { pendingDeleteReading = reading },
                    )
                }
            }

            item(key = "params-title") {
                Text(
                    text = stringResource(R.string.meter_params_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                )
            }
            item(key = "params") {
                MeterParamsCard(meter = meter, tariff = currentTariff)
            }
            item(key = "footnote") {
                Text(
                    text = stringResource(R.string.common_calc_disclaimer),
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

    pendingDeleteReading?.let { reading ->
        ConfirmDialog(
            title = stringResource(R.string.meter_delete_reading_title),
            text = stringResource(
                R.string.meter_delete_reading_text,
                Formatters.formatDate(reading.date),
            ),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = {
                onDeleteReading(reading)
                pendingDeleteReading = null
            },
            onDismiss = { pendingDeleteReading = null },
        )
    }

    if (showDeleteMeterDialog) {
        ConfirmDialog(
            title = stringResource(R.string.meter_delete_meter_title),
            text = stringResource(R.string.meter_delete_meter_text, meter.name),
            confirmText = stringResource(R.string.common_delete),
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
    latest: Reading?,
) {
    val visual = visualFor(meter.category, meter.subtype)
    val categoryLabel = stringResource(meter.category.labelRes)
    val subtypeLabel = meter.subtype?.let { stringResource(it.labelRes) }
    val typeLabel = if (meter.category == MeterCategory.WATER && subtypeLabel != null) {
        "$categoryLabel · $subtypeLabel"
    } else {
        categoryLabel
    }
    val subtitle = if (meter.serialNumber.isNotBlank()) {
        stringResource(R.string.meter_serial_subtitle, typeLabel, meter.serialNumber)
    } else {
        typeLabel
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
                    category = meter.category,
                    subtype = meter.subtype,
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
                text = stringResource(
                    if (latest != null) R.string.meter_last_reading else R.string.meter_initial_reading,
                ),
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
                    stringResource(
                        R.string.meter_last_reading_caption,
                        Formatters.formatMonthLower(YearMonth.from(latest.date)),
                        Formatters.formatDate(latest.date),
                    )
                } else {
                    stringResource(R.string.meter_initial_reading_caption)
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
    hasReading: Boolean,
    unit: String,
    month: YearMonth,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            label = stringResource(
                R.string.meter_card_consumption_for_month,
                Formatters.monthNameLower(month),
            ),
            value = if (consumption != null) {
                "${Formatters.formatNumber(consumption, 3)} $unit"
            } else {
                "—"
            },
            caption = stringResource(
                if (hasReading) R.string.meter_stats_consumption_has else R.string.meter_stats_consumption_none,
            ),
        )
        StatCard(
            modifier = Modifier.weight(1f),
            label = stringResource(R.string.meter_stats_cost_label),
            value = if (cost != null) Formatters.formatMoney(cost) else "—",
            caption = stringResource(
                when {
                    cost != null -> R.string.meter_stats_cost_tariff
                    hasReading -> R.string.meter_stats_cost_no_tariff
                    else -> R.string.meter_stats_cost_none
                },
            ),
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
                text = stringResource(R.string.meter_empty_readings_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.meter_empty_readings_text),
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
    reading: Reading,
    cost: Double?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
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
                    text = Formatters.formatDate(reading.date),
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.meter_reading_line,
                        Formatters.formatReading(reading.value, meter.unit),
                        Formatters.formatReading(reading.consumption, meter.unit),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!reading.confirmed) {
                    Text(
                        text = stringResource(R.string.history_unconfirmed),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (cost != null) Formatters.formatMoney(cost) else "—",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (cost != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.meter_edit_short),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.meter_delete_reading_content_description),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MeterParamsCard(
    meter: Meter,
    tariff: Tariff?,
) {
    val categoryLabel = stringResource(meter.category.labelRes)
    val subtypeLabel = meter.subtype?.let { stringResource(it.labelRes) }
    val typeLabel = if (meter.category == MeterCategory.WATER && subtypeLabel != null) {
        "$categoryLabel · $subtypeLabel"
    } else {
        categoryLabel
    }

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
            ParamRow(label = stringResource(R.string.meter_param_type), value = typeLabel)
            ParamDivider()
            ParamRow(
                label = stringResource(R.string.meter_param_tariff),
                value = tariff?.let {
                    stringResource(
                        R.string.meter_param_tariff_value,
                        Formatters.formatMoney(it.rate),
                        meter.unit,
                    )
                } ?: stringResource(R.string.meter_param_no_tariff),
            )
            ParamDivider()
            ParamRow(
                label = stringResource(R.string.meter_param_initial),
                value = Formatters.formatReading(meter.initialReading, meter.unit),
            )
            ParamDivider()
            ParamRow(
                label = stringResource(R.string.meter_param_serial),
                value = meter.serialNumber.ifBlank { "—" },
            )
            ParamDivider()
            ParamRow(
                label = stringResource(R.string.meter_param_installed),
                value = meter.installationDate?.let(Formatters::formatDate) ?: "—",
            )
            ParamDivider()
            ParamRow(
                label = stringResource(R.string.meter_param_verification),
                value = meter.verificationDate?.let(Formatters::formatDate) ?: "—",
            )
            ParamDivider()
            ParamRow(
                label = stringResource(R.string.meter_param_location),
                value = meter.location.ifBlank { "—" },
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
