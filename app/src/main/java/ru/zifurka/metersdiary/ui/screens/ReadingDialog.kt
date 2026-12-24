package ru.zifurka.metersdiary.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import ru.zifurka.metersdiary.data.Meter
import ru.zifurka.metersdiary.domain.MeterCalculator
import ru.zifurka.metersdiary.util.Formatters
import java.time.YearMonth

/**
 * Диалог ввода или изменения показания за выбранный месяц.
 * Стрелками можно перейти к прошлым месяцам и заполнить историю задним числом.
 */
@Composable
fun ReadingDialog(
    meter: Meter,
    initialMonth: YearMonth,
    onDismiss: () -> Unit,
    onSave: (YearMonth, Double) -> Unit,
    onDelete: ((YearMonth) -> Unit)? = null,
) {
    val today = remember { YearMonth.now() }
    val firstMonth = remember(initialMonth, today) { initialMonth.coerceAtMost(today) }

    fun textFor(target: YearMonth): String =
        MeterCalculator.readingFor(meter, target)?.let { Formatters.formatInput(it) } ?: ""

    var month by remember(initialMonth, today) { mutableStateOf(firstMonth) }
    var text by remember(initialMonth, today) { mutableStateOf(textFor(firstMonth)) }
    var error by remember(initialMonth, today) { mutableStateOf<String?>(null) }

    val existing = MeterCalculator.readingFor(meter, month)
    val previous = MeterCalculator.previousReading(meter, month)
    val next = MeterCalculator.nextReading(meter, month)

    val monthHint = when (month) {
        today -> "Текущий месяц"
        today.minusMonths(1) -> "Прошлый месяц"
        else -> "Выберите месяц стрелками"
    }

    fun selectMonth(newMonth: YearMonth) {
        month = newMonth
        text = textFor(newMonth)
        error = null
    }

    val submit: () -> Unit = {
        val value = Formatters.parseInput(text)
        if (value == null) {
            error = "Введите число, например ${Formatters.formatInput(previous + 1.0)}"
        } else {
            val validationError = MeterCalculator.validateReading(meter, month, value)
            if (validationError != null) {
                error = validationError
            } else {
                onSave(month, value)
                onDismiss()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        // Явно управляем шириной диалога: это заодно обходит известную проблему
        // Robolectric с TextField внутри Dialog при ширине экрана больше 320dp.
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Text(
                text = if (existing != null) "Показание за месяц" else "Новое показание",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(
                        onClick = { selectMonth(month.minusMonths(1)) },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Предыдущий месяц",
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = Formatters.formatMonth(month),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = monthHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { selectMonth(month.plusMonths(1)) },
                        enabled = month < today,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Следующий месяц",
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    ) {
                        ReadingInfoRow(
                            label = "Предыдущее показание",
                            value = Formatters.formatReading(previous, meter.unit),
                        )
                        if (existing != null) {
                            Spacer(Modifier.height(6.dp))
                            ReadingInfoRow(
                                label = "Сейчас записано",
                                value = Formatters.formatReading(existing, meter.unit),
                            )
                        }
                        if (next != null) {
                            Spacer(Modifier.height(6.dp))
                            ReadingInfoRow(
                                label = "Следующее показание",
                                value = Formatters.formatReading(next, meter.unit),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        error = null
                    },
                    label = { Text("Показание") },
                    suffix = { Text(meter.unit) },
                    placeholder = { Text(Formatters.formatInput(previous + 1.0)) },
                    singleLine = true,
                    isError = error != null,
                    supportingText = {
                        Text(error ?: "Расход = новое показание − предыдущее")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (existing != null && onDelete != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = { onDelete(month) },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Удалить показание",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = submit,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(if (existing != null) "Обновить" else "Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}

@Composable
private fun ReadingInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
        )
    }
}
