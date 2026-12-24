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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.data.local.entity.Tariff
import ru.zifurka.metersdiary.data.model.MeterCategory
import ru.zifurka.metersdiary.data.remote.ElectricityPriceDto
import ru.zifurka.metersdiary.data.remote.RegionDto
import ru.zifurka.metersdiary.ui.NetworkTariffsState
import ru.zifurka.metersdiary.ui.components.AppChoiceChip
import ru.zifurka.metersdiary.ui.components.ConfirmDialog
import ru.zifurka.metersdiary.ui.components.InfoNote
import ru.zifurka.metersdiary.ui.components.MeterTypeIcon
import ru.zifurka.metersdiary.ui.components.PrimaryActionButton
import ru.zifurka.metersdiary.util.Formatters
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TariffsScreen(
    tariffs: List<Tariff>,
    networkState: NetworkTariffsState,
    onBack: () -> Unit,
    onAddTariff: () -> Unit,
    onEditTariff: (Long) -> Unit,
    onDeleteTariff: (Tariff) -> Unit,
    onEnsureNetworkLoaded: () -> Unit,
    onRetryNetwork: () -> Unit,
    onSelectRegion: (Int) -> Unit,
    onAddNetworkPrice: (ElectricityPriceDto) -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Tariff?>(null) }
    var regionMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onEnsureNetworkLoaded()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Тарифы",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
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
                    IconButton(onClick = onAddTariff) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Добавить тариф",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            if (tariffs.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddTariff,
                    icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Добавить тариф", style = MaterialTheme.typography.labelLarge) },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "network") {
                NetworkTariffsCard(
                    state = networkState,
                    regionMenuExpanded = regionMenuExpanded,
                    onRegionMenuExpandedChange = { regionMenuExpanded = it },
                    onRetry = onRetryNetwork,
                    onSelectRegion = { regionId ->
                        regionMenuExpanded = false
                        onSelectRegion(regionId)
                    },
                    onAddNetworkPrice = onAddNetworkPrice,
                )
            }

            item(key = "local-title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Мои тарифы",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Используются для расчёта стоимости показаний",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = tariffs.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (tariffs.isEmpty()) {
                item(key = "local-empty") {
                    Card(
                        shape = RoundedCornerShape(24.dp),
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
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Тарифы не добавлены",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Добавьте тариф за единицу измерения, чтобы приложение считало стоимость показаний. " +
                                    "Можно выбрать цену из сети или ввести тариф вручную.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(16.dp))
                            PrimaryActionButton(
                                text = "Добавить тариф",
                                onClick = onAddTariff,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = tariffs,
                    key = { it.id },
                ) { tariff ->
                    TariffCard(
                        tariff = tariff,
                        onClick = { onEditTariff(tariff.id) },
                        onDelete = { pendingDelete = tariff },
                    )
                }
            }

            item(key = "footnote") {
                InfoNote(
                    text = "Для каждого показания берётся тариф, действующий на его дату. " +
                        "Для воды можно задать отдельные тарифы на холодную и горячую воду.",
                )
            }
        }
    }

    pendingDelete?.let { tariff ->
        val categoryLabel = stringResource(tariff.category.labelRes)
        val subtypeLabel = tariff.subtype?.let { stringResource(it.labelRes) }
        val typeLabel = if (tariff.category == MeterCategory.WATER && subtypeLabel != null) {
            "$categoryLabel · $subtypeLabel"
        } else {
            categoryLabel
        }
        ConfirmDialog(
            title = "Удалить тариф?",
            text = "Тариф «$typeLabel» (${Formatters.formatMoney(tariff.rate)}) будет удалён. " +
                "Показания без действующего тарифа останутся без расчёта стоимости.",
            confirmText = "Удалить",
            onConfirm = {
                onDeleteTariff(tariff)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun NetworkTariffsCard(
    state: NetworkTariffsState,
    regionMenuExpanded: Boolean,
    onRegionMenuExpandedChange: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onSelectRegion: (Int) -> Unit,
    onAddNetworkPrice: (ElectricityPriceDto) -> Unit,
) {
    val selectedRegionName = state.regions.firstOrNull { it.id == state.selectedRegionId }?.name
        ?: "Московская область"

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Актуальные тарифы из сети",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Цены на электроэнергию · API energocena.ru",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Регион",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    OutlinedButton(
                        onClick = { onRegionMenuExpandedChange(true) },
                        enabled = !state.isLoading && state.regions.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Text(
                            text = selectedRegionName,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(170.dp),
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                        )
                    }
                    DropdownMenu(
                        expanded = regionMenuExpanded,
                        onDismissRequest = { onRegionMenuExpandedChange(false) },
                        modifier = Modifier.heightIn(max = 320.dp),
                    ) {
                        state.regions.forEach { region ->
                            DropdownMenuItem(
                                text = { Text(region.name) },
                                onClick = { onSelectRegion(region.id) },
                            )
                        }
                    }
                }
            }

            when {
                state.isLoading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Загружаем актуальные тарифы…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                state.error != null -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Не удалось загрузить тарифы",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            Text(
                                text = "Проверьте подключение к интернету и попробуйте ещё раз. ${state.error}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            TextButton(onClick = onRetry) {
                                Text("Повторить")
                            }
                        }
                    }
                }

                state.loaded && state.prices.isEmpty() -> {
                    Text(
                        text = "Для выбранного региона пока нет данных за текущий год.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Обновить")
                    }
                }

                state.loaded -> {
                    val month = state.priceMonth?.let { raw ->
                        runCatching { YearMonth.parse(raw) }.getOrNull()
                    }
                    val monthText = month?.let(Formatters::formatMonthLower) ?: "последний месяц"
                    Text(
                        text = "Цены покупки за $monthText · ${if (state.vatIncluded == true) "с НДС" else "без НДС"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.prices.forEach { price ->
                        NetworkPriceRow(
                            price = price,
                            onAdd = { onAddNetworkPrice(price) },
                        )
                    }
                    Text(
                        text = "Источник: ЭнергоЦена (energocena.ru), API v1. Цены покупки электроэнергии на оптовом рынке; " +
                            "итоговый тариф для потребителя зависит от регионального решения.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkPriceRow(
    price: ElectricityPriceDto,
    onAdd: () -> Unit,
) {
    val rubPerKwh = price.rubPerKwh ?: return
    val month = price.month?.let { raw -> runCatching { YearMonth.parse(raw) }.getOrNull() }
    val zoneLabel = when (price.priceZone) {
        "price" -> "цена покупки"
        "capacity" -> "мощность"
        else -> price.priceZone ?: "цена"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = price.supplier ?: "Поставщик не указан",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${Formatters.formatMoney(rubPerKwh)}/кВт·ч",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "за 1 кВт·ч",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildString {
                        if (month != null) {
                            append(Formatters.formatMonthLower(month))
                            append(" · ")
                        }
                        append(zoneLabel)
                        append(" · без НДС")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onAdd,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("В тарифы", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun TariffCard(
    tariff: Tariff,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val categoryLabel = stringResource(tariff.category.labelRes)
    val subtypeLabel = tariff.subtype?.let { stringResource(it.labelRes) }
    val typeLabel = if (tariff.category == MeterCategory.WATER && subtypeLabel != null) {
        "$categoryLabel · $subtypeLabel"
    } else {
        categoryLabel
    }
    val unitLabel = stringResource(tariff.category.defaultUnitRes)
    val today = remember { LocalDate.now() }
    val isActive = !today.isBefore(tariff.startDate) && (tariff.endDate == null || !today.isAfter(tariff.endDate))
    val period = buildString {
        append("с ${Formatters.formatDate(tariff.startDate)}")
        if (tariff.endDate != null) {
            append(" по ${Formatters.formatDate(tariff.endDate)}")
        } else {
            append(" · бессрочно")
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MeterTypeIcon(
                category = tariff.category,
                subtype = tariff.subtype,
                modifier = Modifier.size(48.dp),
                iconSize = 24.dp,
                corner = 15.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.formatMoney(tariff.rate)} за 1 $unitLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = period,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isActive) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Действует сейчас",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(onClick = onClick) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Редактировать тариф",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Удалить тариф",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
