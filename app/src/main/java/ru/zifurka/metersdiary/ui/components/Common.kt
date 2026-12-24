package ru.zifurka.metersdiary.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.zifurka.metersdiary.data.MeterType

/** Вкладки нижней навигации. */
enum class AppTab(val label: String) {
    METERS("Счётчики"),
    HISTORY("История"),
    SETTINGS("Настройки"),
}

/** Иконка и акцентный цвет для типа счётчика. */
data class MeterVisual(
    val icon: ImageVector,
    val tint: Color,
)

/** Цвета статуса «показания внесены» / «ожидают внесения». */
data class StatusColors(
    val container: Color,
    val content: Color,
)

@Composable
fun visualFor(type: MeterType): MeterVisual {
    val dark = isSystemInDarkTheme()
    return when (type) {
        MeterType.COLD_WATER -> MeterVisual(
            icon = Icons.Rounded.WaterDrop,
            tint = if (dark) Color(0xFF7CC4FF) else Color(0xFF1565C0),
        )
        MeterType.HOT_WATER -> MeterVisual(
            icon = Icons.Rounded.WaterDrop,
            tint = if (dark) Color(0xFFFF9E80) else Color(0xFFD84315),
        )
        MeterType.ELECTRICITY -> MeterVisual(
            icon = Icons.Rounded.Bolt,
            tint = if (dark) Color(0xFFFFCC66) else Color(0xFFB26A00),
        )
        MeterType.GAS -> MeterVisual(
            icon = Icons.Rounded.LocalFireDepartment,
            tint = if (dark) Color(0xFFFFB74D) else Color(0xFFC2410C),
        )
        MeterType.HEATING -> MeterVisual(
            icon = Icons.Rounded.Whatshot,
            tint = if (dark) Color(0xFFFF8A80) else Color(0xFFC62828),
        )
        MeterType.OTHER -> MeterVisual(
            icon = Icons.Rounded.Home,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun statusColors(ok: Boolean): StatusColors {
    if (!ok) {
        return StatusColors(
            container = MaterialTheme.colorScheme.secondaryContainer,
            content = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
    val dark = isSystemInDarkTheme()
    return if (dark) {
        StatusColors(container = Color(0xFF173A25), content = Color(0xFF8DE0A6))
    } else {
        StatusColors(container = Color(0xFFE1F3E6), content = Color(0xFF1B6B38))
    }
}

/**
 * Квадратная «плитка» с иконкой типа счётчика.
 * Размер задаётся через [modifier] (например, `Modifier.size(52.dp)`).
 */
@Composable
fun MeterTypeIcon(
    type: MeterType,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
    corner: Dp = 16.dp,
) {
    val visual = visualFor(type)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(visual.tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = visual.tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    colors: StatusColors,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.container)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.content),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colors.content,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun AppBottomBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                AppTab.METERS -> Icons.Rounded.Home
                AppTab.HISTORY -> Icons.Rounded.History
                AppTab.SETTINGS -> Icons.Rounded.Settings
            }
            NavigationBarItem(
                selected = selected,
                onClick = { if (!selected) onTabSelected(tab) },
                icon = { Icon(imageVector = icon, contentDescription = null) },
                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
fun InfoNote(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (destructive) Icons.Rounded.Warning else Icons.Rounded.Info,
                contentDescription = null,
                tint = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        },
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                ),
            ) {
                Text(confirmText, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        },
    )
}

/** Небольшая кнопка-действие в пустых состояниях. */
@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = Icons.Rounded.Add,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
