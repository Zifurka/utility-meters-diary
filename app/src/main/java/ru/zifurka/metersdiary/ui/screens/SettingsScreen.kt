package ru.zifurka.metersdiary.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.data.settings.ThemeMode
import ru.zifurka.metersdiary.data.settings.UserSettings
import ru.zifurka.metersdiary.notifications.NotificationHelper
import ru.zifurka.metersdiary.ui.components.AppBottomBar
import ru.zifurka.metersdiary.ui.components.AppChoiceChip
import ru.zifurka.metersdiary.ui.components.AppTab

private enum class NotificationPendingAction {
    ENABLE,
    TEST,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    metersCount: Int,
    readingsCount: Int,
    tariffsCount: Int,
    billsCount: Int,
    onSelectTab: (AppTab) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onReminderDayChange: (Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenTariffs: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenDatabase: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Настройки",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Оформление, напоминания и данные",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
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
                selectedTab = AppTab.SETTINGS,
                onTabSelected = onSelectTab,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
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
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Оформление",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Тема применяется сразу и сохраняется в SharedPreferences",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppChoiceChip(
                            label = "Как в системе",
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeSelected(ThemeMode.SYSTEM) },
                        )
                        AppChoiceChip(
                            label = "Светлая",
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeSelected(ThemeMode.LIGHT) },
                        )
                        AppChoiceChip(
                            label = "Тёмная",
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeSelected(ThemeMode.DARK) },
                        )
                    }
                }
            }

            NotificationsCard(
                settings = settings,
                onNotificationsEnabledChange = onNotificationsEnabledChange,
                onReminderDayChange = onReminderDayChange,
                onSendTestNotification = onSendTestNotification,
            )

            Text(
                text = "Данные приложения",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )

            SettingsLinkCard(
                icon = Icons.Rounded.Tune,
                title = "Тарифы",
                subtitle = tariffSubtitle(tariffsCount),
                onClick = onOpenTariffs,
            )
            SettingsLinkCard(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "Квитанции",
                subtitle = billSubtitle(billsCount),
                onClick = onOpenBills,
            )
            SettingsLinkCard(
                icon = Icons.Rounded.Storage,
                title = "Все данные (RecyclerView)",
                subtitle = "Счётчики (${metersCount}), показания (${readingsCount}), тарифы (${tariffsCount}), квитанции (${billsCount}) — просмотр, изменение и удаление записей",
                onClick = onOpenDatabase,
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Как хранятся данные",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Счётчики, показания, тарифы и квитанции хранятся в локальной базе данных Room. " +
                            "Пользовательские настройки — в SharedPreferences. Напоминания планируются через WorkManager.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationsCard(
    settings: UserSettings,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onReminderDayChange: (Int) -> Unit,
    onSendTestNotification: () -> Unit,
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }
    var pendingAction by remember { mutableStateOf<NotificationPendingAction?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        val action = pendingAction
        pendingAction = null
        if (granted) {
            when (action) {
                NotificationPendingAction.ENABLE -> onNotificationsEnabledChange(true)
                NotificationPendingAction.TEST -> onSendTestNotification()
                null -> Unit
            }
        }
    }

    fun runWithPermission(action: NotificationPendingAction, block: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || hasPermission) {
            block()
        } else {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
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
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Напоминания",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Уведомление в выбранный день, если показания ещё не внесены",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Напоминать о показаниях",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "По умолчанию — 25-го числа каждого месяца",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { checked ->
                        if (!checked) {
                            onNotificationsEnabledChange(false)
                        } else {
                            runWithPermission(NotificationPendingAction.ENABLE) {
                                onNotificationsEnabledChange(true)
                            }
                        }
                    },
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "День напоминания",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Каждый месяц, ${settings.reminderDay}-е число",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { onReminderDayChange(settings.reminderDay - 1) },
                    enabled = settings.notificationsEnabled && settings.reminderDay > 1,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Предыдущий день",
                    )
                }
                Text(
                    text = settings.reminderDay.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 28.dp),
                )
                IconButton(
                    onClick = { onReminderDayChange(settings.reminderDay + 1) },
                    enabled = settings.notificationsEnabled && settings.reminderDay < 28,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Следующий день",
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    runWithPermission(NotificationPendingAction.TEST) {
                        hasPermission = NotificationHelper.hasPermission(context)
                        onSendTestNotification()
                    }
                },
                enabled = settings.notificationsEnabled,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Проверить уведомление")
            }
            Text(
                text = "Канал уведомлений создаётся при запуске приложения, а проверка расписания выполняется ежедневно через WorkManager.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun tariffSubtitle(count: Int): String = when (count) {
    0 -> "Тарифы ещё не добавлены — нажмите, чтобы добавить"
    1 -> "1 тариф · вода, электричество, газ и тепло"
    else -> "$count тарифов · вода, электричество, газ и тепло"
}

private fun billSubtitle(count: Int): String = when (count) {
    0 -> "Квитанции ещё не добавлены — нажмите, чтобы добавить"
    1 -> "1 квитанция · суммы и отметки об оплате"
    else -> "$count квитанций · суммы и отметки об оплате"
}

@Composable
private fun SettingsLinkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}
