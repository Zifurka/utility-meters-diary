package ru.zifurka.metersdiary.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.R
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.model.WaterSubtype
import ru.zifurka.metersdiary.ui.components.AppChoiceChip
import ru.zifurka.metersdiary.ui.components.AppDateField
import ru.zifurka.metersdiary.ui.components.InfoNote
import ru.zifurka.metersdiary.ui.components.visualFor
import ru.zifurka.metersdiary.util.Formatters
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TariffFormScreen(
    existing: Tariff?,
    onBack: () -> Unit,
    onSave: (Tariff) -> Unit,
) {
    val context = LocalContext.current
    val formKey = existing?.id ?: "new"
    var category by remember(formKey) { mutableStateOf(existing?.category ?: MeterCategory.WATER) }
    var subtype by remember(formKey) {
        mutableStateOf(existing?.subtype ?: if (existing?.category == MeterCategory.WATER) WaterSubtype.COLD else null)
    }
    var rateText by remember(formKey) {
        mutableStateOf(existing?.let { Formatters.formatInput(it.rate) } ?: "")
    }
    var startDate by remember(formKey) {
        mutableStateOf(existing?.startDate ?: LocalDate.now().withDayOfMonth(1))
    }
    var endDate by remember(formKey) { mutableStateOf(existing?.endDate) }

    var rateError by remember(formKey) { mutableStateOf<String?>(null) }
    var dateError by remember(formKey) { mutableStateOf<String?>(null) }

    val submit: () -> Unit = {
        val rate = Formatters.parseInput(rateText)
        rateError = when {
            rate == null -> context.getString(R.string.tariff_form_error_rate_number)
            rate <= 0.0 -> context.getString(R.string.tariff_form_error_rate_positive)
            else -> null
        }
        dateError = if (endDate != null && endDate!!.isBefore(startDate)) {
            context.getString(R.string.tariff_form_error_end_before_start)
        } else {
            null
        }
        if (rateError == null && dateError == null) {
            onSave(
                Tariff(
                    id = existing?.id ?: 0,
                    category = category,
                    subtype = if (category == MeterCategory.WATER) subtype else null,
                    rate = rate!!,
                    startDate = startDate,
                    endDate = endDate,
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
                            if (existing == null) R.string.tariff_form_title_new else R.string.tariff_form_title_edit,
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
                    text = stringResource(R.string.tariff_form_type_label),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MeterCategory.entries.forEach { item ->
                        val visual = visualFor(item)
                        AppChoiceChip(
                            label = stringResource(item.labelRes),
                            selected = item == category,
                            onClick = {
                                category = item
                                subtype = if (item == MeterCategory.WATER) {
                                    subtype ?: WaterSubtype.COLD
                                } else {
                                    null
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = visual.icon,
                                    contentDescription = null,
                                    tint = if (item == category) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        visual.tint
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
                if (category == MeterCategory.WATER) {
                    Text(
                        text = stringResource(R.string.tariff_form_subtype_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WaterSubtype.entries.forEach { item ->
                            val visual = visualFor(MeterCategory.WATER, item)
                            AppChoiceChip(
                                label = stringResource(item.labelRes),
                                selected = item == subtype,
                                onClick = { subtype = item },
                                leadingIcon = {
                                    Icon(
                                        imageVector = visual.icon,
                                        contentDescription = null,
                                        tint = if (item == subtype) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            visual.tint
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = rateText,
                onValueChange = {
                    rateText = it
                    rateError = null
                },
                label = { Text(stringResource(R.string.tariff_form_rate_label)) },
                placeholder = { Text(stringResource(R.string.tariff_form_rate_placeholder)) },
                supportingText = {
                    Text(rateError ?: stringResource(R.string.tariff_form_rate_support))
                },
                isError = rateError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            AppDateField(
                label = stringResource(R.string.tariff_form_start_date),
                date = startDate,
                onDateSelected = {
                    if (it != null) {
                        startDate = it
                        dateError = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppDateField(
                    label = stringResource(R.string.tariff_form_end_date),
                    date = endDate,
                    onDateSelected = {
                        endDate = it
                        dateError = null
                    },
                    allowClear = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = dateError ?: stringResource(R.string.tariff_form_end_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (dateError != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            InfoNote(
                text = stringResource(R.string.tariff_form_info),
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
                        if (existing == null) R.string.tariffs_add else R.string.common_save_changes,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
