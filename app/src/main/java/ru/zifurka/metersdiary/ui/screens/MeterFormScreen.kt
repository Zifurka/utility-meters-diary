package ru.zifurka.metersdiary.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.data.Meter
import ru.zifurka.metersdiary.data.MeterType
import ru.zifurka.metersdiary.domain.MeterCalculator
import ru.zifurka.metersdiary.ui.components.InfoNote
import ru.zifurka.metersdiary.ui.components.visualFor
import ru.zifurka.metersdiary.util.Formatters
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeterFormScreen(
    existing: Meter?,
    onBack: () -> Unit,
    onSave: (Meter) -> Unit,
) {
    val formKey = existing?.id ?: "new"

    var type by remember(formKey) { mutableStateOf(existing?.type ?: MeterType.COLD_WATER) }
    var name by remember(formKey) {
        mutableStateOf(existing?.name ?: MeterType.COLD_WATER.defaultName)
    }
    var unit by remember(formKey) {
        mutableStateOf(existing?.unit ?: MeterType.COLD_WATER.defaultUnit)
    }
    var tariff by remember(formKey) {
        mutableStateOf(existing?.let { Formatters.formatInput(it.tariff) } ?: "")
    }
    var initialReading by remember(formKey) {
        mutableStateOf(existing?.let { Formatters.formatInput(it.initialReading) } ?: "0")
    }
    var serialNumber by remember(formKey) {
        mutableStateOf(existing?.serialNumber ?: "")
    }

    var nameError by remember(formKey) { mutableStateOf<String?>(null) }
    var unitError by remember(formKey) { mutableStateOf<String?>(null) }
    var tariffError by remember(formKey) { mutableStateOf<String?>(null) }
    var initialError by remember(formKey) { mutableStateOf<String?>(null) }

    fun selectType(newType: MeterType) {
        if (newType == type) return
        if (name.isBlank() || name == type.defaultName) name = newType.defaultName
        if (unit.isBlank() || unit == type.defaultUnit) unit = newType.defaultUnit
        type = newType
        nameError = null
        unitError = null
    }

    val submit: () -> Unit = {
        val tariffValue = Formatters.parseInput(tariff)
        val initialValue = Formatters.parseInput(initialReading)
        val trimmedName = name.trim()
        val trimmedUnit = unit.trim()
        val earliestReading = existing?.let { MeterCalculator.sortedReadings(it).firstOrNull() }

        nameError = when {
            trimmedName.isEmpty() -> "Введите название"
            trimmedName.length > 40 -> "Не длиннее 40 символов"
            else -> null
        }
        unitError = when {
            trimmedUnit.isEmpty() -> "Укажите единицу"
            trimmedUnit.length > 12 -> "Не длиннее 12 символов"
            else -> null
        }
        tariffError = when {
            tariffValue == null -> "Введите тариф числом"
            tariffValue <= 0.0 -> "Тариф должен быть > 0"
            else -> null
        }
        initialError = when {
            initialValue == null -> "Введите показание числом"
            initialValue < 0.0 -> "Показание не может быть отрицательным"
            earliestReading != null && initialValue > earliestReading.value -> {
                "Не больше первого показания: " +
                    Formatters.formatReading(earliestReading.value, existing.unit)
            }
            else -> null
        }

        if (
            nameError == null &&
            unitError == null &&
            tariffError == null &&
            initialError == null
        ) {
            onSave(
                Meter(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    name = trimmedName,
                    type = type,
                    unit = trimmedUnit,
                    tariff = tariffValue!!,
                    initialReading = initialValue!!,
                    serialNumber = serialNumber.trim(),
                    readings = existing?.readings ?: emptyMap(),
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
                        text = if (existing == null) "Новый счётчик" else "Редактировать",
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
                    text = "Тип счётчика",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MeterType.entries.forEach { item ->
                        TypeChip(
                            type = item,
                            selected = item == type,
                            onClick = { selectType(item) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text("Название") },
                placeholder = { Text("Например, Вода в ванной") },
                supportingText = { Text(nameError ?: "Отображается в списке счётчиков") },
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
                    label = { Text("Ед. изм.") },
                    placeholder = { Text("м³") },
                    supportingText = { Text(unitError ?: "м³, кВт·ч…") },
                    isError = unitError != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.42f),
                )
                OutlinedTextField(
                    value = tariff,
                    onValueChange = {
                        tariff = it
                        tariffError = null
                    },
                    label = { Text("Тариф, ₽") },
                    placeholder = { Text("0,00") },
                    supportingText = { Text(tariffError ?: "за 1 единицу") },
                    isError = tariffError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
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
                label = { Text("Начальное показание") },
                suffix = { Text(unit.trim().ifBlank { "ед." }) },
                supportingText = {
                    Text(
                        initialError ?: if (existing == null) {
                            "Значение счётчика на момент начала учёта"
                        } else {
                            "От него считается расход в первом месяце"
                        },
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

            OutlinedTextField(
                value = serialNumber,
                onValueChange = { if (it.length <= 32) serialNumber = it },
                label = { Text("Серийный номер") },
                placeholder = { Text("Необязательно") },
                supportingText = { Text("Указан на корпусе счётчика или в квитанции") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            InfoNote(
                text = "Расход за месяц = новое показание − предыдущее. Стоимость = расход × тариф. " +
                    "Если изменить тариф, суммы по всем месяцам пересчитаются автоматически.",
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
                    text = if (existing == null) "Добавить счётчик" else "Сохранить изменения",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun TypeChip(
    type: MeterType,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val visual = visualFor(type)
    val shape = RoundedCornerShape(50)
    val container = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val iconTint = if (selected) MaterialTheme.colorScheme.onPrimary else visual.tint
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
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = type.label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
        )
    }
}
