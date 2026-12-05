package com.autopulse.app.core.domain

import com.autopulse.app.core.model.StatsPeriod
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Half-open timestamp range [from, to), where null means unbounded. */
data class TimeRange(val from: Long?, val to: Long?) {
    operator fun contains(timestampMs: Long): Boolean =
        (from == null || timestampMs >= from) && (to == null || timestampMs < to)

    companion object {
        val ALL = TimeRange(null, null)

        fun forPeriod(period: StatsPeriod, today: LocalDate, zone: ZoneId): TimeRange = when (period) {
            StatsPeriod.MONTH -> forMonth(YearMonth.from(today), zone)
            StatsPeriod.QUARTER -> {
                val quarterStartMonth = ((today.monthValue - 1) / 3) * 3 + 1
                val start = LocalDate.of(today.year, quarterStartMonth, 1)
                TimeRange(
                    start.atStartOfDay(zone).toInstant().toEpochMilli(),
                    start.plusMonths(3).atStartOfDay(zone).toInstant().toEpochMilli(),
                )
            }
            StatsPeriod.YEAR -> TimeRange(
                LocalDate.of(today.year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli(),
                LocalDate.of(today.year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli(),
            )
            StatsPeriod.ALL -> ALL
        }

        fun previousForPeriod(period: StatsPeriod, today: LocalDate, zone: ZoneId): TimeRange? = when (period) {
            StatsPeriod.MONTH -> forMonth(YearMonth.from(today).minusMonths(1), zone)
            StatsPeriod.QUARTER -> forPeriod(StatsPeriod.QUARTER, today.minusMonths(3), zone)
            StatsPeriod.YEAR -> forPeriod(StatsPeriod.YEAR, today.minusYears(1), zone)
            StatsPeriod.ALL -> null
        }

        fun forMonth(month: YearMonth, zone: ZoneId): TimeRange = TimeRange(
            month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli(),
        )

        fun localDateOf(timestampMs: Long, zone: ZoneId): LocalDate =
            Instant.ofEpochMilli(timestampMs).atZone(zone).toLocalDate()
    }
}
