package ru.zifurka.metersdiary.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.ui.AppUiState
import ru.zifurka.metersdiary.ui.components.AppDateField
import ru.zifurka.metersdiary.ui.components.PhotoPickerField
import ru.zifurka.metersdiary.ui.components.visualFor
import ru.zifurka.metersdiary.domain.MeterCalculator
import ru.zifurka.metersdiary.util.Formatters
import java.time.LocalDate

private fun validationMessage(
    context: Context,
    error: MeterCalculator.ReadingValidationError?,
    unit: String,
): String? = when (error) {
    null -> null
    MeterCalculator.ReadingValidationError.NonFinite ->
        context.getString(R.string.reading_validation_non_finite)
    is MeterCalculator.ReadingValidationError.BelowPrevious ->
        context.getString(
            R.string.reading_validation_below_previous,
            Formatters.formatReading(error.previous, unit),
        )
    is MeterCalculator.ReadingValidationError.AboveNext ->
        context.getString(
            R.string.reading_validation_above_next,
            Formatters.formatReading(error.next, unit),
        )
    MeterCalculator.ReadingValidationError.DuplicateDate ->
        context.getString(R.string.reading_validation_duplicate_date)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingFormScreen(
    presetMeterId: String?,
    readingId: Long?,
    state: AppUiState,
    onBack: () -> Unit,
    onSave: (Reading) -> Unit,
) {
    val context = LocalContext.current
    val existingReading = readingId?.let { id ->
        state.readings.firstOrNull { it.reading.id == id }?.reading
    }
    val isEdit = readingId != null
    val formKey = existingReading?.id ?: "new-${presetMeterId.orEmpty()}"

    if (isEdit && existingReading == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.reading_title)) },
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
                if (state.isLoading) {
                    CircularProgressIndicator()
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.reading_not_found),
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

    val allReadings = state.plainReadings
    var meterId by remember(formKey) {
        mutableStateOf(
            existingReading?.meterId
                ?: presetMeterId
                ?: state.meters.firstOrNull()?.id,
        )
    }
    var date by remember(formKey) { mutableStateOf(existingReading?.date ?: LocalDate.now()) }
    var valueText by remember(formKey) {
        mutableStateOf(existingReading?.let { Formatters.formatInput(it.value) } ?: "")
    }
    var confirmed by remember(formKey) { mutableStateOf(existingReading?.confirmed ?: false) }
    var photoUri by remember(formKey) { mutableStateOf(existingReading?.photoUri) }

    var meterError by remember(formKey) { mutableStateOf<String?>(null) }
    var valueError by remember(formKey) { mutableStateOf<String?>(null) }

    val selectedMeter: Meter? = state.meters.firstOrNull { it.id == meterId }
    val parsedValue = Formatters.parseInput(valueText)
    val previousValue = selectedMeter?.let {
        MeterCalculator.previousValueBefore(it, allReadings, date, existingReading?.id)
    }
    val previewConsumption = if (selectedMeter != null && parsedValue != null) {
        (parsedValue - (previousValue ?: selectedMeter.initialReading)).coerceAtLeast(0.0)
    } else {
        null
    }
    val previewTariff = selectedMeter?.let {
        MeterCalculator.tariffFor(state.tariffs, it, date)
    }
    val previewCost = if (previewConsumption != null && previewTariff != null) {
        previewConsumption * previewTariff.rate
    } else {
        null
    }

    val submit: () -> Unit = {
        val meter = selectedMeter
        val value = Formatters.parseInput(valueText)
        meterError = if (meter == null) context.getString(R.string.reading_meter_error) else null
        valueError = when {
            value == null -> context.getString(R.string.reading_value_error_number)
            meter != null -> validationMessage(
                context = context,
                error = MeterCalculator.validateReading(
                    meter = meter,
                    readings = allReadings,
                    date = date,
                    value = value,
                    excludeReadingId = existingReading?.id,
                ),
                unit = meter.unit,
            )
            else -> null
        }

        if (meter != null && value != null && meterError == null && valueError == null) {
            onSave(
                Reading(
                    id = existingReading?.id ?: 0,
                    meterId = meter.id,
                    date = date,
                    value = value,
                    consumption = existingReading?.consumption ?: 0.0,
                    photoUri = photoUri,
                    confirmed = confirmed,
                ),
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (isEdit) R.string.reading_form_title_edit else R.string.reading_form_title_new,
                        ),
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.reading_form_meter_label),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (state.meters.isEmpty()) {
                    Text(
                        text = stringResource(R.string.reading_form_no_meters),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.meters.forEach { meter ->
                            MeterSelectChip(
                                meter = meter,
                                selected = meter.id == meterId,
                                enabled = !isEdit,
                                onClick = {
                                    meterId = meter.id
                                    meterError = null
                                    valueError = null
                                },
                            )
                        }
                    }
                }
                if (meterError != null) {
                    Text(
                        text = meterError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }

            AppDateField(
                label = stringResource(R.string.reading_form_date_label),
                date = date,
                onDateSelected = {
                    if (it != null) {
                        date = it
                        valueError = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = valueText,
                onValueChange = {
                    valueText = it
                    valueError = null
                },
                label = { Text(stringResource(R.string.reading_form_value_label)) },
                suffix = { Text(selectedMeter?.unit ?: "") },
                placeholder = {
                    Text(
                        selectedMeter?.let { meter ->
                            Formatters.formatInput(
                                (previousValue ?: meter.initialReading) + 1.0,
                            )
                        } ?: "0",
                    )
                },
                supportingText = {
                    Text(
                        valueError ?: selectedMeter?.let { meter ->
                            stringResource(
                                R.string.reading_form_previous_value,
                                Formatters.formatReading(
                                    previousValue ?: meter.initialReading,
                                    meter.unit,
                                ),
                            )
                        } ?: stringResource(R.string.reading_form_value_support_empty),
                    )
                },
                isError = valueError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.reading_form_calc_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    PreviewRow(
                        label = stringResource(R.string.reading_form_preview_consumption),
                        value = if (previewConsumption != null && selectedMeter != null) {
                            "${Formatters.formatNumber(previewConsumption, 3)} ${selectedMeter.unit}"
                        } else {
                            "—"
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PreviewRow(
                        label = stringResource(R.string.reading_form_preview_tariff),
                        value = previewTariff?.let { tariff ->
                            selectedMeter?.let {
                                stringResource(
                                    R.string.meter_param_tariff_value,
                                    Formatters.formatMoney(tariff.rate),
                                    it.unit,
                                )
                            }
                        } ?: stringResource(R.string.reading_form_tariff_not_set),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    PreviewRow(
                        label = stringResource(R.string.reading_form_preview_cost),
                        value = previewCost?.let(Formatters::formatMoney) ?: "—",
                        emphasize = previewCost != null,
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.reading_form_confirmed_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.reading_form_confirmed_caption),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = confirmed,
                        onCheckedChange = { confirmed = it },
                    )
                }
            }

            PhotoPickerField(
                photoPath = photoUri,
                onPhotoChanged = { photoUri = it },
                label = stringResource(R.string.reading_form_photo_label),
                hint = stringResource(R.string.reading_form_photo_hint),
                prefix = "reading",
            )

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = submit,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (isEdit) R.string.common_save_changes else R.string.reading_form_save_new,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun PreviewRow(
    label: String,
    value: String,
    emphasize: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
            color = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f),
        )
    }
}

@Composable
private fun MeterSelectChip(
    meter: Meter,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val visual = visualFor(meter.category, meter.subtype)
    val shape = RoundedCornerShape(50)
    val container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant
    val alpha = if (enabled) 1f else 0.65f

    Row(
        modifier = Modifier
            .clip(shape)
            .background(container.copy(alpha = alpha))
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.onPrimary else visual.tint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = meter.name,
            style = MaterialTheme.typography.labelLarge,
            color = content.copy(alpha = alpha),
        )
    }
}
