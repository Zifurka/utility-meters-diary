package ru.zifurka.metersdiary.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.data.local.entity.Meter
import ru.zifurka.metersdiary.data.local.entity.Reading
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import ru.zifurka.metersdiary.domain.MeterCalculator
import ru.zifurka.metersdiary.ui.components.AppDateField
import ru.zifurka.metersdiary.ui.components.InfoNote
import ru.zifurka.metersdiary.ui.components.PhotoPickerField
import ru.zifurka.metersdiary.ui.components.visualFor
import ru.zifurka.metersdiary.util.Formatters
import java.time.LocalDate
import java.util.UUID

private fun defaultNameFor(
    context: Context,
    category: MeterCategory,
    subtype: WaterSubtype?,
): String = if (category == MeterCategory.WATER) {
    context.getString((subtype ?: WaterSubtype.COLD).defaultNameRes)
} else {
    context.getString(category.defaultNameRes)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeterFormScreen(
    existing: Meter?,
    existingReadings: List<Reading> = emptyList(),
    onBack: () -> Unit,
    onSave: (Meter) -> Unit,
) {
    val context = LocalContext.current
    val formKey = existing?.id ?: "new"
    val initialSubtype = existing?.subtype ?: if (existing?.category == MeterCategory.WATER) {
        WaterSubtype.COLD
    } else {
        null
    }

    var category by remember(formKey) {
        mutableStateOf(existing?.category ?: MeterCategory.WATER)
    }
    var subtype by remember(formKey) { mutableStateOf(initialSubtype) }
    var name by remember(formKey) {
        mutableStateOf(existing?.name ?: defaultNameFor(context, MeterCategory.WATER, WaterSubtype.COLD))
    }
    var unit by remember(formKey) {
        mutableStateOf(existing?.unit ?: context.getString(MeterCategory.WATER.defaultUnitRes))
    }
    var serialNumber by remember(formKey) { mutableStateOf(existing?.serialNumber ?: "") }
    var initialReading by remember(formKey) {
        mutableStateOf(existing?.let { Formatters.formatInput(it.initialReading) } ?: "0")
    }
    var installationDate by remember(formKey) { mutableStateOf(existing?.installationDate) }
    var verificationDate by remember(formKey) { mutableStateOf(existing?.verificationDate) }
    var location by remember(formKey) { mutableStateOf(existing?.location ?: "") }
    var photoUri by remember(formKey) { mutableStateOf(existing?.photoUri) }

    var nameError by remember(formKey) { mutableStateOf<String?>(null) }
    var unitError by remember(formKey) { mutableStateOf<String?>(null) }
    var initialError by remember(formKey) { mutableStateOf<String?>(null) }
    var dateError by remember(formKey) { mutableStateOf<String?>(null) }

    fun selectCategory(newCategory: MeterCategory) {
        if (newCategory == category) return
        val oldSubtype = subtype
        val newSubtype = if (newCategory == MeterCategory.WATER) {
            subtype ?: WaterSubtype.COLD
        } else {
            null
        }
        if (name.isBlank() || name == defaultNameFor(context, category, oldSubtype)) {
            name = defaultNameFor(context, newCategory, newSubtype)
        }
        if (unit.isBlank() || unit == context.getString(category.defaultUnitRes)) {
            unit = context.getString(newCategory.defaultUnitRes)
        }
        category = newCategory
        subtype = newSubtype
        nameError = null
        unitError = null
    }

    fun selectSubtype(newSubtype: WaterSubtype) {
        if (newSubtype == subtype) return
        if (name.isBlank() || name == defaultNameFor(context, MeterCategory.WATER, subtype)) {
            name = defaultNameFor(context, MeterCategory.WATER, newSubtype)
        }
        subtype = newSubtype
        nameError = null
    }

    val submit: () -> Unit = {
        val readingValue = Formatters.parseInput(initialReading)
        val trimmedName = name.trim()
        val trimmedUnit = unit.trim()
        val earliestReading = existingReadings.minByOrNull { it.date }

        nameError = when {
            trimmedName.isEmpty() -> context.getString(R.string.meter_form_error_name_empty)
            trimmedName.length > 40 -> context.getString(R.string.meter_form_error_name_long)
            else -> null
        }
        unitError = when {
            trimmedUnit.isEmpty() -> context.getString(R.string.meter_form_error_unit_empty)
            trimmedUnit.length > 12 -> context.getString(R.string.meter_form_error_unit_long)
            else -> null
        }
        initialError = when {
            readingValue == null -> context.getString(R.string.meter_form_error_reading_number)
            readingValue < 0.0 -> context.getString(R.string.meter_form_error_reading_negative)
            earliestReading != null && readingValue > earliestReading.value -> {
                context.getString(
                    R.string.meter_form_error_reading_above_first,
                    Formatters.formatReading(earliestReading.value, existing?.unit ?: trimmedUnit),
                )
            }
            else -> null
        }
        dateError = when {
            installationDate != null && verificationDate != null && verificationDate!!.isBefore(installationDate) ->
                context.getString(R.string.meter_form_error_verification_before_install)
            else -> null
        }

        if (nameError == null && unitError == null && initialError == null && dateError == null) {
            onSave(
                Meter(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    name = trimmedName,
                    category = category,
                    subtype = if (category == MeterCategory.WATER) subtype else null,
                    serialNumber = serialNumber.trim(),
                    unit = trimmedUnit,
                    initialReading = readingValue!!,
                    installationDate = installationDate,
                    verificationDate = verificationDate,
                    location = location.trim(),
                    photoUri = photoUri,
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
                            if (existing == null) R.string.meter_form_title_new else R.string.meter_form_title_edit,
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
                    text = stringResource(R.string.meter_form_type_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MeterCategory.entries.forEach { item ->
                        CategoryChip(
                            category = item,
                            selected = item == category,
                            onClick = { selectCategory(item) },
                        )
                    }
                }
                if (category == MeterCategory.WATER) {
                    Text(
                        text = stringResource(R.string.meter_form_subtype_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WaterSubtype.entries.forEach { item ->
                            SubtypeChip(
                                subtype = item,
                                selected = item == subtype,
                                onClick = { selectSubtype(item) },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text(stringResource(R.string.meter_form_name_label)) },
                placeholder = { Text(stringResource(R.string.meter_form_name_placeholder)) },
                supportingText = {
                    Text(nameError ?: stringResource(R.string.meter_form_name_support))
                },
                isError = nameError != null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = unit,
                    onValueChange = {
                        unit = it
                        unitError = null
                    },
                    label = { Text(stringResource(R.string.meter_form_unit_label)) },
                    supportingText = {
                        Text(unitError ?: stringResource(R.string.meter_form_unit_support))
                    },
                    isError = unitError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.42f),
                )
                OutlinedTextField(
                    value = serialNumber,
                    onValueChange = { if (it.length <= 32) serialNumber = it },
                    label = { Text(stringResource(R.string.meter_form_serial_label)) },
                    placeholder = { Text(stringResource(R.string.meter_form_serial_placeholder)) },
                    supportingText = { Text(stringResource(R.string.meter_form_serial_support)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.58f),
                )
            }

            OutlinedTextField(
                value = initialReading,
                onValueChange = {
                    initialReading = it
                    initialError = null
                },
                label = { Text(stringResource(R.string.meter_form_initial_label)) },
                suffix = {
                    Text(unit.trim().ifBlank { stringResource(R.string.meter_form_initial_suffix_default) })
                },
                supportingText = {
                    Text(
                        initialError ?: stringResource(
                            if (existing == null) {
                                R.string.meter_form_initial_support_new
                            } else {
                                R.string.meter_form_initial_support_edit
                            },
                        ),
                    )
                },
                isError = initialError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            AppDateField(
                label = stringResource(R.string.meter_form_install_date),
                date = installationDate,
                onDateSelected = {
                    installationDate = it
                    dateError = null
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppDateField(
                    label = stringResource(R.string.meter_form_verification_date),
                    date = verificationDate,
                    onDateSelected = {
                        verificationDate = it
                        dateError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (dateError != null) {
                    Text(
                        text = dateError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(stringResource(R.string.meter_form_location_label)) },
                placeholder = { Text(stringResource(R.string.meter_form_location_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            PhotoPickerField(
                photoPath = photoUri,
                onPhotoChanged = { photoUri = it },
                label = stringResource(R.string.meter_form_photo_label),
                hint = stringResource(R.string.meter_form_photo_hint),
                prefix = "meter",
            )

            InfoNote(
                text = stringResource(R.string.meter_form_info),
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
                    imageVector = if (existing == null) Icons.Rounded.Add else Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (existing == null) R.string.meters_add else R.string.common_save_changes,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun CategoryChip(
    category: MeterCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ChoiceChip(
        label = stringResource(category.labelRes),
        selected = selected,
        onClick = onClick,
        leading = {
            val visual = visualFor(category)
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else visual.tint,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

@Composable
private fun SubtypeChip(
    subtype: WaterSubtype,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ChoiceChip(
        label = stringResource(subtype.labelRes),
        selected = selected,
        onClick = onClick,
        leading = {
            val visual = visualFor(MeterCategory.WATER, subtype)
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else visual.tint,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(50)
    val container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = Modifier
            .clip(shape)
            .background(container)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
        )
    }
}
