package com.autopulse.app.core.ocr

import com.autopulse.app.core.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ReceiptParserTest {

    private val zone = ZoneOffset.UTC

    @Test
    fun `parses Ukrainian OKKO LPG receipt accurately`() {
        val sample = """
            АЗК OKKO №42
            м. Київ, пр. Перемоги
            ГАЗ АВТОМОБІЛЬНИЙ LPG
            48.50 x 33.99 = 1648.52
            ДО СПЛАТИ: 1648.52 грн
            Дата: 14.03.2026 18:42
        """.trimIndent()

        val parsed = ReceiptParser.parse(sample, zone)
        assertTrue(parsed.isCompleteCore)
        assertEquals("OKKO", parsed.stationName)
        assertEquals(FuelType.LPG, parsed.fuelType)
        assertEquals(48.50, parsed.quantity!!, 0.01)
        assertEquals(33.99, parsed.pricePerUnit!!, 0.01)
        assertEquals(1648.52, parsed.totalCost!!, 0.01)
        assertNotNull(parsed.timestampMs)
    }

    @Test
    fun `parses WOG petrol receipt with loyalty discount`() {
        val sample = """
            WOG AZK
            MUSTANG A-95
            30,000 * 58,99
            Знижка PRIDE: -90,00
            СУМА: 1679,70
            02.04.2026 09:15
        """.trimIndent()

        val parsed = ReceiptParser.parse(sample, zone)
        assertEquals("WOG", parsed.stationName)
        assertEquals(FuelType.PETROL, parsed.fuelType)
        assertEquals(30.0, parsed.quantity!!, 0.01)
        assertEquals(1679.70, parsed.totalCost!!, 0.01)
        assertEquals(55.99, parsed.pricePerUnit!!, 0.02)
    }

    @Test
    fun `parses international EV charging receipt`() {
        val sample = """
            IONITY High Power Charging
            2026-05-19 14:22
            Energy: 42.6 kWh
            Price: 0.69 €/kWh
            TOTAL PAID: 29.39
        """.trimIndent()

        val parsed = ReceiptParser.parse(sample, zone)
        assertEquals("IONITY", parsed.stationName)
        assertEquals(FuelType.ELECTRIC, parsed.fuelType)
        assertEquals(42.6, parsed.quantity!!, 0.01)
        assertEquals(29.39, parsed.totalCost!!, 0.01)
        assertNotNull(parsed.timestampMs)
    }
}
