package com.autopulse.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autopulse.app.R
import com.autopulse.app.core.domain.RefillDelta
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.StatsPeriod
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.model.pricePerUnit
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.icon
import com.autopulse.app.ui.label
import com.autopulse.app.ui.theme.PulseTheme
import com.autopulse.app.ui.theme.accentColor

@Composable
fun PulseCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = PulseTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val borderColor = accentBorder ?: if (highlight) c.accent.copy(alpha = 0.45f) else c.border
    val bgBrush = if (highlight) {
        Brush.linearGradient(listOf(c.accentContainer.copy(alpha = if (c.isDark) 0.55f else 0.7f), c.card))
    } else {
        null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = shape,
        color = if (highlight) Color.Transparent else c.card,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .let { if (bgBrush != null) it.background(bgBrush) else it }
                .padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = PulseTheme.colors.textPrimary,
        modifier = modifier,
    )
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = PulseTheme.colors.textPrimary,
        modifier = modifier,
    )
}

@Composable
fun PeriodSegmentedRow(
    selected: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = PulseTheme.colors
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        StatsPeriod.entries.forEachIndexed { idx, p ->
            SegmentedButton(
                selected = p == selected,
                onClick = { onSelect(p) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = StatsPeriod.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = c.accent.copy(alpha = 0.18f),
                    activeContentColor = c.accent,
                    inactiveContainerColor = c.card,
                    inactiveContentColor = c.textSecondary,
                    activeBorderColor = c.accent.copy(alpha = 0.5f),
                    inactiveBorderColor = c.border,
                ),
            ) {
                Text(
                    text = p.label(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
fun VehicleSwitcherPill(
    vehicle: Vehicle,
    showChevron: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = PulseTheme.colors
    val accent = Color(vehicle.accentHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = c.card,
        border = BorderStroke(1.dp, c.border),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(accent.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.DirectionsCar,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = vehicle.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = vehicle.powertrain.label(),
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1,
                )
            }
            if (showChevron) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = c.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun ActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val c = PulseTheme.colors
    val iconColor = tint ?: c.accent
    PulseCard(onClick = if (enabled) onClick else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) c.textPrimary else c.textSecondary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                )
            }
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = c.textSecondary,
            )
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val c = PulseTheme.colors
    Column(
        modifier = modifier
            .background(c.cardHigh, RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StatusPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
fun RefillRow(
    refill: Refill,
    vehicle: Vehicle,
    delta: RefillDelta?,
    onClick: () -> Unit,
) {
    val c = PulseTheme.colors
    val color = refill.fuelType.accentColor(c)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(refill.fuelType.icon(), contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = refill.fuelType.label(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary,
                )
                if (refill.stationName.isNotBlank()) {
                    Text(
                        text = "· ${refill.stationName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!refill.isFullTank) {
                    StatusPill(stringResource(R.string.badge_partial), c.warning)
                }
                if (refill.isMissedPrevious) {
                    StatusPill(stringResource(R.string.badge_missed), c.danger)
                }
            }
            val meta = buildString {
                append(Fmt.date(refill.timestamp))
                append(" · ")
                append(Fmt.quantity(refill.quantity, refill.fuelType, vehicle.volumeUnit))
                append(" · ")
                append(Fmt.distance(refill.odometer, vehicle.distanceUnit))
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (delta?.cyclePer100Km != null || delta?.kmSincePrevious != null) {
                val sub = buildList {
                    delta.kmSincePrevious?.takeIf { it > 0 }?.let { add("+${Fmt.distance(it, vehicle.distanceUnit)}") }
                    delta.cyclePer100Km?.let { add(Fmt.consumption(it, refill.fuelType, vehicle)) }
                }.joinToString(" · ")
                if (sub.isNotEmpty()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Fmt.money(refill.totalCost, vehicle.currencySymbol),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
            )
            Text(
                text = Fmt.pricePerUnit(refill.pricePerUnit, refill.fuelType, vehicle),
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary,
            )
        }
    }
}

@Composable
fun ExpenseRow(
    expense: Expense,
    vehicle: Vehicle,
    onClick: () -> Unit,
) {
    val c = PulseTheme.colors
    val color = expense.category.accentColor(c)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(expense.category.icon(), contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = expense.title.ifBlank { expense.category.label() },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = buildList {
                add(Fmt.date(expense.timestamp))
                add(expense.category.label())
                expense.odometer?.let { add(Fmt.distance(it, vehicle.distanceUnit)) }
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = Fmt.money(expense.amount, vehicle.currencySymbol),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = c.service,
        )
    }
}
