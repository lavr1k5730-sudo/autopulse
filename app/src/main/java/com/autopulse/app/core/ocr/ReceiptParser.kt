package com.autopulse.app.core.ocr

import com.autopulse.app.core.model.FuelType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

data class ParsedReceipt(
    val quantity: Double? = null,
    val pricePerUnit: Double? = null,
    val totalCost: Double? = null,
    val fuelType: FuelType? = null,
    val stationName: String? = null,
    val timestampMs: Long? = null,
    val rawText: String = "",
) {
    val hasUsefulData: Boolean
        get() = quantity != null || totalCost != null || pricePerUnit != null || stationName != null

    val isCompleteCore: Boolean
        get() = quantity != null && totalCost != null
}

/**
 * Pure-Kotlin receipt parser supporting Ukrainian (OKKO, WOG, UPG, SOCAR, BRSM, Ukrnafta, etc.)
 * and international fuel & EV charging receipts.
 */
object ReceiptParser {

    private val stationMatchers: List<Pair<Regex, String>> = listOf(
        Regex("""\b(OKKO|ОККО)\b""", RegexOption.IGNORE_CASE) to "OKKO",
        Regex("""\b(WOG|ВОГ)\b""", RegexOption.IGNORE_CASE) to "WOG",
        Regex("""\bUPG\b""", RegexOption.IGNORE_CASE) to "UPG",
        Regex("""\b(SOCAR|СОКАР)\b""", RegexOption.IGNORE_CASE) to "SOCAR",
        Regex("""\b(BRSM|БРСМ)\b""", RegexOption.IGNORE_CASE) to "БРСМ-Нафта",
        Regex("""\b(UKRNAFTA|УКРНАФТА)\b""", RegexOption.IGNORE_CASE) to "Ukrnafta",
        Regex("""\b(SHELL|ШЕЛЛ)\b""", RegexOption.IGNORE_CASE) to "Shell",
        Regex("""\b(AMIC|АМІК)\b""", RegexOption.IGNORE_CASE) to "AMIC",
        Regex("""\b(KLO|КЛО)\b""", RegexOption.IGNORE_CASE) to "KLO",
        Regex("""\b(AVIAS|АВІАС|ANP|АНП)\b""", RegexOption.IGNORE_CASE) to "ANP / Avias",
        Regex("""\b(BVS|БВС)\b""", RegexOption.IGNORE_CASE) to "BVS",
        Regex("""\b(PARALEL|ПАРАЛЕЛЬ)\b""", RegexOption.IGNORE_CASE) to "Паралель",
        Regex("""\b(ORLEN|ОРЛЕН)\b""", RegexOption.IGNORE_CASE) to "ORLEN",
        Regex("""\bCIRCLE\s*K\b""", RegexOption.IGNORE_CASE) to "Circle K",
        Regex("""\bBP\b""", RegexOption.IGNORE_CASE) to "BP",
        Regex("""\bTOTAL\s*ENERGIES?\b""", RegexOption.IGNORE_CASE) to "TotalEnergies",
        Regex("""\b(EXXON|MOBIL)\b""", RegexOption.IGNORE_CASE) to "ExxonMobil",
        Regex("""\bCHEVRON\b""", RegexOption.IGNORE_CASE) to "Chevron",
        Regex("""\bOMV\b""", RegexOption.IGNORE_CASE) to "OMV",
        Regex("""\bIONITY\b""", RegexOption.IGNORE_CASE) to "IONITY",
        Regex("""\bSUPERCHARGER|TESLA\b""", RegexOption.IGNORE_CASE) to "Tesla Supercharger",
        Regex("""\b(TOKA|ТОКА)\b""", RegexOption.IGNORE_CASE) to "TOKA",
        Regex("""\b(ECOFACTOR|ЕКОФАКТОР)\b""", RegexOption.IGNORE_CASE) to "EcoFactor",
        Regex("""\bYASNO\b""", RegexOption.IGNORE_CASE) to "YASNO E-mobility",
    )

    // Matches "42.50 x 34.99 = 1487.08" or "42,500 * 34,99"
    private val multiplyTripleRegex = Regex(
        """(\d{1,4}[.,]\d{1,3})\s*(?:л|l|kwh|квт[·.]?год)?\s*[xXхХ*×]\s*(\d{1,4}[.,]\d{1,3})(?:\s*[=:]?\s*(\d{1,6}[.,]\d{2}))?""",
        RegexOption.IGNORE_CASE,
    )

    private val totalLineRegex = Regex(
        """(?:СУМА|ДО\s*СПЛАТИ|ВСЬОГО|РАЗОМ|ИТОГО|TOTAL|AMOUNT\s*DUE|TOTAL\s*PAID|PAID|SALE)[^\d]{0,16}(\d{1,3}(?:[\s\u00A0]\d{3})*[.,]\d{2}|\d{1,6}[.,]\d{2})""",
        RegexOption.IGNORE_CASE,
    )

    private val unitQtyRegex = Regex(
        """(\d{1,4}[.,]\d{1,3})\s*(?:л\b|l\b|liters?|gal\b|kwh\b|квт)""",
        RegexOption.IGNORE_CASE,
    )

    private val pricePerUnitRegex = Regex(
        """(\d{1,4}[.,]\d{2})\s*(?:₴|грн|uah|usd|eur|\$|€|pln|zł)?\s*/\s*(?:л|l|gal|kwh|квт)""",
        RegexOption.IGNORE_CASE,
    )

    private val dateDmyRegex = Regex("""\b(\d{2})[./-](\d{2})[./-](20\d{2})\b""")
    private val dateYmdRegex = Regex("""\b(20\d{2})[./-](\d{2})[./-](\d{2})\b""")
    private val timeRegex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")

    fun parse(rawText: String, zone: ZoneId = ZoneId.systemDefault()): ParsedReceipt {
        if (rawText.isBlank()) return ParsedReceipt(rawText = rawText)

        val station = detectStation(rawText)
        val fuel = detectFuelType(rawText)
        val timestamp = extractTimestamp(rawText, zone)

        var qty: Double? = null
        var price: Double? = null
        var total: Double? = null

        // 1. Try strongest mathematical triple: qty * price [= total]
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        for (line in lines) {
            val match = multiplyTripleRegex.find(line) ?: continue
            val a = parseNum(match.groupValues[1]) ?: continue
            val b = parseNum(match.groupValues[2]) ?: continue
            val c = match.groupValues.getOrNull(3)?.takeIf { it.isNotBlank() }?.let(::parseNum)
            if (a <= 0.0 || b <= 0.0) continue

            // Heuristic: on receipts usually qty x price; occasionally price x qty
            qty = a
            price = b
            val product = a * b
            total = if (c != null && abs(c - product) / product.coerceAtLeast(1.0) < 0.05) {
                c
            } else {
                product
            }
            break
        }

        // 2. Check explicit Total line (overrides or fills total)
        val explicitTotal = extractExplicitTotal(lines)
        if (explicitTotal != null) {
            if (total == null) {
                total = explicitTotal
            } else if (qty != null && price != null) {
                // Keep triple total if consistent; otherwise trust explicit total (e.g., loyalty discount applied)
                val diffRatio = abs(explicitTotal - total) / explicitTotal.coerceAtLeast(1.0)
                if (diffRatio in 0.005..0.25) {
                    total = explicitTotal
                    price = total / qty
                }
            }
        }

        // 3. Fallback unit-anchored quantity & price
        if (qty == null) {
            qty = lines.firstNotNullOfOrNull { line ->
                unitQtyRegex.find(line)?.groupValues?.get(1)?.let(::parseNum)?.takeIf { it in 0.5..500.0 }
            }
        }
        if (price == null) {
            price = lines.firstNotNullOfOrNull { line ->
                pricePerUnitRegex.find(line)?.groupValues?.get(1)?.let(::parseNum)?.takeIf { it in 0.2..500.0 }
            }
        }

        // 4. Cross-derive missing 3rd value if 2 are known
        if (qty != null && total != null && price == null && qty > 0.0) {
            price = total / qty
        } else if (qty != null && price != null && total == null) {
            total = qty * price
        } else if (total != null && price != null && qty == null && price > 0.0) {
            qty = total / price
        }

        return ParsedReceipt(
            quantity = qty?.round2(),
            pricePerUnit = price?.round2(),
            totalCost = total?.round2(),
            fuelType = fuel,
            stationName = station,
            timestampMs = timestamp,
            rawText = rawText,
        )
    }

    private fun detectStation(text: String): String? =
        stationMatchers.firstOrNull { (regex, _) -> regex.containsMatchIn(text) }?.second

    private fun detectFuelType(text: String): FuelType? {
        val upper = text.uppercase()
        return when {
            Regex("""\b(LPG|ГАЗ|АВТОГАЗ|ПРОПАН|AUTOGAS|СПБТ)\b""").containsMatchIn(upper) -> FuelType.LPG
            Regex("""\b(CNG|МЕТАН)\b""").containsMatchIn(upper) -> FuelType.CNG
            Regex("""\b(KWH|КВТ|CHARGING|ЗАРЯД)\b""").containsMatchIn(upper) -> FuelType.ELECTRIC
            Regex("""\b(DIESEL|ДИЗЕЛЬ|ДП|ДТ|PULLS\s*D|MUSTANG\s*ДП)\b""").containsMatchIn(upper) -> FuelType.DIESEL
            Regex("""\b(А-?95|А-?92|А-?98|А-?100|A-?95|A-?92|БЕНЗИН|PETROL|UNLEADED|GASOLINE|E95|E10)\b""").containsMatchIn(upper) -> FuelType.PETROL
            else -> null
        }
    }

    private fun extractExplicitTotal(lines: List<String>): Double? {
        // Scan from bottom up — final total is typically near the bottom of the receipt
        for (line in lines.asReversed()) {
            val m = totalLineRegex.find(line) ?: continue
            val v = parseNum(m.groupValues[1]) ?: continue
            if (v > 0.0) return v
        }
        return null
    }

    private fun extractTimestamp(text: String, zone: ZoneId): Long? {
        val date: LocalDate = dateDmyRegex.find(text)?.let { m ->
            runCatching {
                LocalDate.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
            }.getOrNull()
        } ?: dateYmdRegex.find(text)?.let { m ->
            runCatching {
                LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
            }.getOrNull()
        } ?: return null

        val time = timeRegex.find(text)?.let { m ->
            runCatching {
                LocalTime.of(m.groupValues[1].toInt(), m.groupValues[2].toInt())
            }.getOrNull()
        } ?: LocalTime.of(12, 0)

        return LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
    }

    private fun parseNum(raw: String): Double? =
        raw.replace('\u00A0', ' ')
            .replace(" ", "")
            .replace(',', '.')
            .toDoubleOrNull()

    private fun Double.round2(): Double = kotlin.math.round(this * 100.0) / 100.0
}
