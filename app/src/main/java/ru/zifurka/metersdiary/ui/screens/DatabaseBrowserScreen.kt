package ru.zifurka.metersdiary.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.zifurka.metersdiary.data.local.entity.Bill
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.domain.MeterCalculator
import ru.zifurka.metersdiary.ui.AppUiState
import ru.zifurka.metersdiary.ui.components.AppChoiceChip
import ru.zifurka.metersdiary.ui.components.ConfirmDialog
import ru.zifurka.metersdiary.ui.components.DatabaseRecordAdapter
import ru.zifurka.metersdiary.ui.components.DatabaseRow
import ru.zifurka.metersdiary.ui.components.DbEntityType
import ru.zifurka.metersdiary.ui.components.HorizontalLineDecoration
import ru.zifurka.metersdiary.ui.components.RecordPalette
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.util.Formatters
import java.time.LocalDate

private fun dbTypeLabel(context: android.content.Context, type: DbEntityType): String = context.getString(
    when (type) {
        DbEntityType.METERS -> R.string.tab_meters
        DbEntityType.READINGS -> R.string.db_tab_readings
        DbEntityType.TARIFFS -> R.string.tariffs_title
        DbEntityType.BILLS -> R.string.bills_title
    },
)

private fun typeLabel(context: android.content.Context, category: MeterCategory, subtype: ru.zifurka.metersdiary.data.model.WaterSubtype?): String {
    val base = context.getString(category.labelRes)
    return if (category == MeterCategory.WATER && subtype != null) {
        "$base · ${context.getString(subtype.labelRes)}"
    } else {
        base
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatabaseBrowserScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onAddMeter: () -> Unit,
    onAddReading: () -> Unit,
    onAddTariff: () -> Unit,
    onAddBill: () -> Unit,
    onEditMeter: (String) -> Unit,
    onEditReading: (Long) -> Unit,
    onEditTariff: (Long) -> Unit,
    onEditBill: (Long) -> Unit,
    onDeleteMeter: (Meter) -> Unit,
    onDeleteReading: (Reading) -> Unit,
    onDeleteTariff: (Tariff) -> Unit,
    onDeleteBill: (Bill) -> Unit,
) {
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(DbEntityType.METERS) }
    var pendingDelete by remember { mutableStateOf<DatabaseRow?>(null) }
    var lastListType by remember { mutableStateOf<DbEntityType?>(null) }

    val rows = remember(state, selectedType, context) {
        when (selectedType) {
            DbEntityType.METERS -> state.meters.map { meter ->
                val readingsCount = state.plainReadings.count { it.meterId == meter.id }
                val parts = mutableListOf(typeLabel(context, meter.category, meter.subtype))
                parts += context.getString(
                    R.string.db_meter_initial,
                    Formatters.formatReading(meter.initialReading, meter.unit),
                )
                if (meter.serialNumber.isNotBlank()) {
                    parts += context.getString(R.string.db_meter_serial, meter.serialNumber)
                }
                if (meter.location.isNotBlank()) {
                    parts += meter.location
                }
                DatabaseRow(
                    key = "meter:${meter.id}",
                    entityType = DbEntityType.METERS,
                    entityId = meter.id,
                    title = meter.name,
                    subtitle = parts.joinToString(" · "),
                    badge = if (readingsCount > 0) {
                        context.getString(R.string.db_badge_readings, readingsCount)
                    } else {
                        null
                    },
                )
            }

            DbEntityType.READINGS -> state.readings.map { item ->
                val meter = item.meter
                val reading = item.reading
                val cost = MeterCalculator.costFor(reading, meter, state.tariffs)
                val details = buildString {
                    append(
                        context.getString(
                            R.string.db_reading_subtitle,
                            Formatters.formatReading(reading.value, meter.unit),
                            Formatters.formatReading(reading.consumption, meter.unit),
                        ),
                    )
                    if (cost != null) {
                        append(" · ")
                        append(Formatters.formatMoney(cost))
                    }
                }
                DatabaseRow(
                    key = "reading:${reading.id}",
                    entityType = DbEntityType.READINGS,
                    entityId = reading.id,
                    title = context.getString(
                        R.string.db_reading_title,
                        meter.name,
                        Formatters.formatDate(reading.date),
                    ),
                    subtitle = details,
                    badge = context.getString(
                        if (reading.confirmed) R.string.db_confirmed else R.string.db_unconfirmed,
                    ),
                )
            }

            DbEntityType.TARIFFS -> {
                val today = LocalDate.now()
                state.tariffs.map { tariff ->
                    val active = !today.isBefore(tariff.startDate) &&
                        (tariff.endDate == null || !today.isAfter(tariff.endDate))
                    val from = context.getString(
                        R.string.db_tariff_from,
                        Formatters.formatDate(tariff.startDate),
                    )
                    val period = if (tariff.endDate != null) {
                        "$from ${context.getString(R.string.db_tariff_to, Formatters.formatDate(tariff.endDate))}"
                    } else {
                        "$from · ${context.getString(R.string.db_tariff_indefinite)}"
                    }
                    DatabaseRow(
                        key = "tariff:${tariff.id}",
                        entityType = DbEntityType.TARIFFS,
                        entityId = tariff.id,
                        title = typeLabel(context, tariff.category, tariff.subtype),
                        subtitle = context.getString(
                            R.string.db_tariff_subtitle,
                            Formatters.formatMoney(tariff.rate),
                            context.getString(tariff.category.defaultUnitRes),
                            period,
                        ),
                        badge = if (active) context.getString(R.string.db_tariff_active) else null,
                    )
                }
            }

            DbEntityType.BILLS -> state.bills.map { bill ->
                DatabaseRow(
                    key = "bill:${bill.id}",
                    entityType = DbEntityType.BILLS,
                    entityId = bill.id,
                    title = context.getString(
                        R.string.db_bill_title,
                        Formatters.formatMonthLower(bill.period),
                    ),
                    subtitle = context.getString(
                        R.string.db_bill_subtitle,
                        Formatters.formatMonth(bill.period),
                        Formatters.formatMoney(bill.totalAmount),
                    ),
                    badge = context.getString(
                        if (bill.paid) R.string.bills_paid else R.string.bills_unpaid,
                    ),
                )
            }
        }
    }

    val palette = RecordPalette(
        title = MaterialTheme.colorScheme.onSurface.toArgb(),
        subtitle = MaterialTheme.colorScheme.onSurfaceVariant.toArgb(),
        accent = MaterialTheme.colorScheme.primary.toArgb(),
        badgeContainer = MaterialTheme.colorScheme.secondaryContainer.toArgb(),
        badgeContent = MaterialTheme.colorScheme.onSecondaryContainer.toArgb(),
        divider = MaterialTheme.colorScheme.outlineVariant.toArgb(),
    )

    val canAdd = selectedType != DbEntityType.READINGS || state.meters.isNotEmpty()

    val addAction: () -> Unit = {
        when (selectedType) {
            DbEntityType.METERS -> onAddMeter()
            DbEntityType.READINGS -> onAddReading()
            DbEntityType.TARIFFS -> onAddTariff()
            DbEntityType.BILLS -> onAddBill()
        }
    }

    val editAction: (DatabaseRow) -> Unit = { row ->
        when (row.entityType) {
            DbEntityType.METERS -> onEditMeter(row.entityId as String)
            DbEntityType.READINGS -> onEditReading(row.entityId as Long)
            DbEntityType.TARIFFS -> onEditTariff(row.entityId as Long)
            DbEntityType.BILLS -> onEditBill(row.entityId as Long)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.db_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.db_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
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
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DbEntityType.entries.forEach { type ->
                    AppChoiceChip(
                        label = dbTypeLabel(context, type),
                        selected = type == selectedType,
                        onClick = {
                            selectedType = type
                            pendingDelete = null
                        },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${dbTypeLabel(context, selectedType)}: ${rows.size}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(
                            if (canAdd) R.string.db_hint_edit else R.string.db_hint_add_meter_first,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = addAction,
                    enabled = canAdd,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.height(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.db_add_button), style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(6.dp))

            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.db_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { ctx ->
                        RecyclerView(ctx).apply {
                            layoutManager = LinearLayoutManager(ctx)
                            adapter = DatabaseRecordAdapter(
                                onClick = editAction,
                                onDelete = { row -> pendingDelete = row },
                                palette = palette,
                            )
                            setHasFixedSize(false)
                            addItemDecoration(
                                HorizontalLineDecoration(
                                    color = palette.divider,
                                    thicknessPx = (1 * resources.displayMetrics.density).toInt(),
                                    startPaddingPx = (16 * resources.displayMetrics.density).toInt(),
                                ),
                            )
                            setPadding(0, 0, 0, (24 * resources.displayMetrics.density).toInt())
                            clipToPadding = false
                        }
                    },
                    update = { recyclerView ->
                        val adapter = recyclerView.adapter as DatabaseRecordAdapter
                        adapter.updatePalette(palette)
                        adapter.submitList(rows)
                        if (lastListType != selectedType) {
                            recyclerView.scrollToPosition(0)
                            lastListType = selectedType
                        }
                    },
                )
            }
        }
    }

    pendingDelete?.let { row ->
        ConfirmDialog(
            title = stringResource(R.string.db_delete_title),
            text = stringResource(R.string.db_delete_text_base, row.title) +
                stringResource(
                    if (row.entityType == DbEntityType.METERS) {
                        R.string.db_delete_text_meter
                    } else {
                        R.string.db_delete_text_other
                    },
                ),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = {
                when (row.entityType) {
                    DbEntityType.METERS ->
                        state.meters.firstOrNull { it.id == row.entityId }?.let(onDeleteMeter)
                    DbEntityType.READINGS ->
                        state.readings.firstOrNull { it.reading.id == row.entityId }?.reading?.let(onDeleteReading)
                    DbEntityType.TARIFFS ->
                        state.tariffs.firstOrNull { it.id == row.entityId }?.let(onDeleteTariff)
                    DbEntityType.BILLS ->
                        state.bills.firstOrNull { it.id == row.entityId }?.let(onDeleteBill)
                }
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
