package com.autopulse.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autopulse.app.R
import com.autopulse.app.core.domain.ConsumptionCalculator
import com.autopulse.app.core.model.Expense
import com.autopulse.app.core.model.Refill
import com.autopulse.app.ui.AutoPulseViewModel
import com.autopulse.app.ui.Fmt
import com.autopulse.app.ui.components.ExpenseRow
import com.autopulse.app.ui.components.PulseCard
import com.autopulse.app.ui.components.RefillRow
import com.autopulse.app.ui.components.ScreenTitle
import com.autopulse.app.ui.theme.PulseTheme
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

private enum class LogFilter { ALL, REFILLS, EXPENSES }

private sealed class LogEntry(val timestamp: Long, val amount: Double) {
    data class RefillItem(val refill: Refill) : LogEntry(refill.timestamp, refill.totalCost)
    data class ExpenseItem(val expense: Expense) : LogEntry(expense.timestamp, expense.amount)
}

@Composable
fun LogbookScreen(
    vm: AutoPulseViewModel,
    onOpenRefill: (Long) -> Unit,
    onOpenExpense: (Long) -> Unit,
    onAddRefill: () -> Unit,
) {
    val vehicle by vm.activeVehicle.collectAsStateWithLifecycle()
    val refills by vm.refills.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val c = PulseTheme.colors

    var filter by rememberSaveable { mutableStateOf(LogFilter.ALL) }
    var query by rememberSaveable { mutableStateOf("") }
    val zone = remember { ZoneId.systemDefault() }
    val deltas = remember(refills) { ConsumptionCalculator.deltas(refills, zone) }

    val entries = remember(refills, expenses, filter, query) {
        val q = query.trim().lowercase()
        val list = mutableListOf<LogEntry>()
        if (filter == LogFilter.ALL || filter == LogFilter.REFILLS) {
            refills.filter { r ->
                q.isEmpty() ||
                    r.stationName.lowercase().contains(q) ||
                    r.comment.lowercase().contains(q) ||
                    r.fuelType.name.lowercase().contains(q) ||
                    r.odometer.toString().contains(q)
            }.forEach { list += LogEntry.RefillItem(it) }
        }
        if (filter == LogFilter.ALL || filter == LogFilter.EXPENSES) {
            expenses.filter { e ->
                q.isEmpty() ||
                    e.title.lowercase().contains(q) ||
                    e.serviceProvider.lowercase().contains(q) ||
                    e.comment.lowercase().contains(q) ||
                    e.category.name.lowercase().contains(q)
            }.forEach { list += LogEntry.ExpenseItem(it) }
        }
        list.sortedByDescending { it.timestamp }
    }

    val grouped = remember(entries) {
        entries.groupBy { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) }.toList()
    }
    val totalSum = remember(entries) { entries.sumOf { it.amount } }
    val v = vehicle

    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        ScreenTitle(stringResource(R.string.logbook_title), modifier = Modifier.weight(1f))
                        if (v != null && entries.isNotEmpty()) {
                            Text(
                                text = Fmt.money(totalSum, v.currencySymbol),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = c.accent,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = null)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filter == LogFilter.ALL,
                            onClick = { filter = LogFilter.ALL },
                            label = { Text(stringResource(R.string.filter_all)) },
                        )
                        FilterChip(
                            selected = filter == LogFilter.REFILLS,
                            onClick = { filter = LogFilter.REFILLS },
                            label = { Text(stringResource(R.string.filter_refills)) },
                        )
                        FilterChip(
                            selected = filter == LogFilter.EXPENSES,
                            onClick = { filter = LogFilter.EXPENSES },
                            label = { Text(stringResource(R.string.filter_expenses)) },
                        )
                    }
                }
            }

            if (v == null || grouped.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.no_data),
                        color = c.textSecondary,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                grouped.forEach { (month, items) ->
                    item(key = month.toString()) {
                        PulseCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = Fmt.monthYear(month),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = Fmt.money(items.sumOf { it.amount }, v.currencySymbol),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textSecondary,
                                )
                            }
                            items.forEachIndexed { idx, entry ->
                                if (idx > 0) HorizontalDivider(color = c.border)
                                when (entry) {
                                    is LogEntry.RefillItem -> RefillRow(
                                        refill = entry.refill,
                                        vehicle = v,
                                        delta = deltas[entry.refill.id],
                                        onClick = { onOpenRefill(entry.refill.id) },
                                    )
                                    is LogEntry.ExpenseItem -> ExpenseRow(
                                        expense = entry.expense,
                                        vehicle = v,
                                        onClick = { onOpenExpense(entry.expense.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (v != null) {
            FloatingActionButton(
                onClick = onAddRefill,
                containerColor = c.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.new_refill))
            }
        }
    }
}
