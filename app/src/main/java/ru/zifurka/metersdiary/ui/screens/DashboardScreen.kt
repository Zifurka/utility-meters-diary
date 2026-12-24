package ru.zifurka.metersdiary.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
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
import ru.zifurka.metersdiary.ui.components.AppBottomBar
import ru.zifurka.metersdiary.ui.components.AppTab
import ru.zifurka.metersdiary.ui.components.ConfirmDialog
import ru.zifurka.metersdiary.ui.components.MeterTypeIcon
import ru.zifurka.metersdiary.ui.components.PrimaryActionButton
import ru.zifurka.metersdiary.ui.components.StatusBadge
import ru.zifurka.metersdiary.ui.components.statusColors
import ru.zifurka.metersdiary.util.Formatters
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    meters: List<Meter>,
    readings: List<Reading>,
    tariffs: List<Tariff>,
    onAddMeter: () -> Unit,
    onOpenMeter: (String) -> Unit,
    onAddReading: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onLoadDemo: () -> Unit,
    onClearAll: () -> Unit,
) {
    val currentMonth = remember { YearMonth.now() }
    val summary = remember(meters, readings, tariffs, currentMonth) {
        MeterCalculator.summary(meters, readings, tariffs, currentMonth)
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showDemoDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = Formatters.formatMonth(currentMonth),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                actions = {
                    if (meters.isNotEmpty()) {
                        IconButton(onClick = onAddMeter) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.meters_add),
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.dashboard_menu),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(
                                            if (meters.isEmpty()) {
                                                R.string.dashboard_demo_fill
                                            } else {
                                                R.string.dashboard_demo_replace
                                            },
                                        ),
                                    )
                                },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    if (meters.isEmpty()) onLoadDemo() else showDemoDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.dashboard_clear_data)) },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = null)
                                },
                                enabled = meters.isNotEmpty(),
                                onClick = {
                                    menuExpanded = false
                                    showClearDialog = true
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            AppBottomBar(
                selectedTab = AppTab.METERS,
                onTabSelected = onSelectTab,
            )
        },
        floatingActionButton = {
            if (meters.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onAddReading,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.dashboard_add_reading),
                        )
                    },
                    text = {
                        Text(
                            stringResource(R.string.dashboard_add_reading),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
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
            if (meters.isEmpty()) {
                item(key = "welcome") {
                    WelcomeCard(
                        onAddMeter = onAddMeter,
                        onLoadDemo = onLoadDemo,
                    )
                }
                item(key = "features-title") {
                    Text(
                        text = stringResource(R.string.dashboard_features_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                    )
                }
                items(
                    items = featureList,
                    key = { it.titleRes },
                ) { feature ->
                    FeatureRow(feature)
                }
            } else {
                item(key = "summary") {
                    SummaryCard(summary = summary, month = currentMonth)
                }
                item(key = "meters-title") {
                    SectionHeader(title = stringResource(R.string.dashboard_section_meters), count = meters.size)
                }
                items(
                    items = meters,
                    key = { it.id },
                ) { meter ->
                    MeterCard(
                        meter = meter,
                        readings = readings,
                        tariffs = tariffs,
                        month = currentMonth,
                        onClick = { onOpenMeter(meter.id) },
                    )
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
    }

    if (showDemoDialog) {
        ConfirmDialog(
            title = stringResource(R.string.dashboard_demo_confirm_title),
            text = stringResource(R.string.dashboard_demo_confirm_text),
            confirmText = stringResource(R.string.common_replace),
            destructive = false,
            onConfirm = {
                showDemoDialog = false
                onLoadDemo()
            },
            onDismiss = { showDemoDialog = false },
        )
    }

    if (showClearDialog) {
        ConfirmDialog(
            title = stringResource(R.string.dashboard_clear_confirm_title),
            text = stringResource(R.string.dashboard_clear_confirm_text),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = {
                showClearDialog = false
                onClearAll()
            },
            onDismiss = { showClearDialog = false },
        )
    }
}

private data class Feature(
    val icon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val textRes: Int,
)

private val featureList = listOf(
    Feature(
        icon = Icons.Rounded.Bolt,
        titleRes = R.string.dashboard_feature_cost_title,
        textRes = R.string.dashboard_feature_cost_text,
    ),
    Feature(
        icon = Icons.Rounded.History,
        titleRes = R.string.dashboard_feature_history_title,
        textRes = R.string.dashboard_feature_history_text,
    ),
    Feature(
        icon = Icons.Rounded.Lock,
        titleRes = R.string.dashboard_feature_privacy_title,
        textRes = R.string.dashboard_feature_privacy_text,
    ),
)

@Composable
private fun WelcomeCard(
    onAddMeter: () -> Unit,
    onLoadDemo: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.welcome_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            PrimaryActionButton(
                text = stringResource(R.string.meters_add),
                onClick = onAddMeter,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onLoadDemo,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.welcome_demo),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(feature: Feature) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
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
                imageVector = feature.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(feature.titleRes),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(feature.textRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SummaryCard(
    summary: MeterCalculator.MonthSummary,
    month: YearMonth,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0A6661), Color(0xFF12948B)),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.96f, size.height * 0.05f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.minDimension * 0.45f,
                center = Offset(size.width * 0.05f, size.height * 1.02f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.summary_total_for_month,
                        Formatters.formatMonthLower(month),
                    ),
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = Formatters.formatMoney(summary.totalCost),
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (summary.allEntered) {
                    stringResource(R.string.summary_all_entered)
                } else {
                    pluralStringResource(
                        R.plurals.summary_entered,
                        summary.totalCount,
                        summary.enteredCount,
                        summary.totalCount,
                    )
                },
                color = Color.White.copy(alpha = 0.86f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                if (summary.progress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(summary.progress.coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFFFFD166)),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MeterCard(
    meter: Meter,
    readings: List<Reading>,
    tariffs: List<Tariff>,
    month: YearMonth,
    onClick: () -> Unit,
) {
    val info = remember(meter, readings, tariffs, month) {
        MeterCalculator.monthInfo(meter, readings, tariffs, month)
    }
    val latest = remember(meter.id, readings) {
        MeterCalculator.latestReading(meter.id, readings)
    }

    val categoryLabel = stringResource(meter.category.labelRes)
    val subtypeLabel = meter.subtype?.let { stringResource(it.labelRes) }
    val typeLabel = if (meter.category == MeterCategory.WATER && subtypeLabel != null) {
        "$categoryLabel · $subtypeLabel"
    } else {
        categoryLabel
    }
    val latestValueText = Formatters.formatReading(
        latest?.value ?: meter.initialReading,
        meter.unit,
    )
    val subtitle = stringResource(
        if (latest != null) R.string.dashboard_meter_subtitle_last else R.string.dashboard_meter_subtitle_initial,
        typeLabel,
        latestValueText,
    )

    val hasReading = info.reading != null
    val hasCost = info.cost != null
    val badgeText = stringResource(
        when {
            !hasReading -> R.string.meter_badge_waiting
            !hasCost -> R.string.meter_badge_no_tariff
            else -> R.string.meter_badge_entered
        },
    )
    val badgeColors = statusColors(ok = hasReading && hasCost)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MeterTypeIcon(
                    category = meter.category,
                    subtype = meter.subtype,
                    modifier = Modifier.size(52.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = meter.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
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
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.meter_card_consumption_for_month,
                            Formatters.monthNameLower(month),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(3.dp))
                    if (info.reading != null) {
                        Text(
                            text = "${Formatters.formatNumber(info.reading.consumption, 3)} ${meter.unit}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.meter_card_no_readings),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (info.cost != null) Formatters.formatMoney(info.cost) else "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (info.cost != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusBadge(
                        text = badgeText,
                        colors = badgeColors,
                    )
                }
            }
        }
    }
}
