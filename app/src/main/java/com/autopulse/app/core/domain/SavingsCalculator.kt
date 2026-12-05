package com.autopulse.app.core.domain

import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.Refill
import com.autopulse.app.core.model.RefillOrder
import com.autopulse.app.core.model.Vehicle
import com.autopulse.app.core.model.pricePerUnit

data class SavingsReport(
    val actualFuelCost: Double,
    val estimatedPetrolOnlyCost: Double,
    val netSaved: Double,
    val savingsPercent: Double,
    val distanceKm: Int,
    val referencePetrolPrice: Double,
    val baselinePetrolPer100: Double,
    val conversionCost: Double?,
    /** 0.0..1.0+ fraction of conversionCost already recovered by all-time savings. */
    val paybackProgress: Double?,
    val remainingToPayback: Double?,
)

object SavingsCalculator {

    /** Typical LPG volumetric consumption ratio relative to petrol (~18% higher in liters). */
    private const val DEFAULT_LPG_TO_PETROL_RATIO = 1.18
    private const val DEFAULT_CNG_TO_PETROL_RATIO = 0.90
    private const val DEFAULT_EV_EQUIVALENT_PETROL_PER_100 = 8.5

    /**
     * Calculates how much an LPG / CNG / EV / PHEV driver actually saved compared to
     * driving the same distance on petrol alone.
     */
    fun calculate(
        vehicle: Vehicle,
        allRefills: List<Refill>,
        range: TimeRange,
    ): SavingsReport? {
        if (!vehicle.powertrain.supportsSavingsComparison) return null
        if (allRefills.size < 2) return null

        val sorted = allRefills.sortedWith(RefillOrder)
        val periodSummary = TcoCalculator.summarize(vehicle, sorted, emptyList(), range)
        val allTimeSummary = TcoCalculator.summarize(vehicle, sorted, emptyList(), TimeRange.ALL)

        if (periodSummary.distanceKm <= 0 || periodSummary.fuelCost <= 0.0) return null

        // Determine reference petrol price: explicit setting -> period avg petrol -> latest petrol refill
        val refPetrolPrice = vehicle.referencePetrolPrice?.takeIf { it > 0.0 }
            ?: periodSummary.avgSecondaryPrice?.takeIf { vehicle.powertrain.secondaryFuel == FuelType.PETROL }
            ?: sorted.lastOrNull { it.fuelType == FuelType.PETROL }?.pricePerUnit
            ?: return null

        val primaryPer100 = periodSummary.primaryPer100Km ?: allTimeSummary.primaryPer100Km
        val baselinePetrolPer100 = vehicle.baselinePetrolPer100?.takeIf { it > 0.0 } ?: when (vehicle.powertrain) {
            PowertrainType.BIFUEL_LPG -> primaryPer100?.let { it / DEFAULT_LPG_TO_PETROL_RATIO } ?: return null
            PowertrainType.BIFUEL_CNG -> primaryPer100?.let { it / DEFAULT_CNG_TO_PETROL_RATIO } ?: return null
            PowertrainType.ELECTRIC, PowertrainType.PHEV -> DEFAULT_EV_EQUIVALENT_PETROL_PER_100
            else -> return null
        }

        val estimatedPetrolCost = (periodSummary.distanceKm / 100.0) * baselinePetrolPer100 * refPetrolPrice
        val actualCost = (periodSummary.fuelCostPerKm ?: (periodSummary.fuelCost / periodSummary.distanceKm)) *
            periodSummary.distanceKm
        val netSaved = estimatedPetrolCost - actualCost
        val savingsPct = if (estimatedPetrolCost > 0.0) (netSaved / estimatedPetrolCost) * 100.0 else 0.0

        // All-time payback calculation when conversionCost is provided
        val convCost = vehicle.conversionCost?.takeIf { it > 0.0 }
        val allTimeNetSaved = if (convCost != null && allTimeSummary.distanceKm > 0) {
            val allEst = (allTimeSummary.distanceKm / 100.0) * baselinePetrolPer100 * refPetrolPrice
            val allActual = (allTimeSummary.fuelCostPerKm ?: (allTimeSummary.fuelCost / allTimeSummary.distanceKm)) *
                allTimeSummary.distanceKm
            (allEst - allActual).coerceAtLeast(0.0)
        } else {
            null
        }

        val paybackProgress = if (convCost != null && allTimeNetSaved != null) {
            allTimeNetSaved / convCost
        } else {
            null
        }
        val remaining = if (convCost != null && allTimeNetSaved != null) {
            (convCost - allTimeNetSaved).coerceAtLeast(0.0)
        } else {
            null
        }

        return SavingsReport(
            actualFuelCost = actualCost,
            estimatedPetrolOnlyCost = estimatedPetrolCost,
            netSaved = netSaved,
            savingsPercent = savingsPct,
            distanceKm = periodSummary.distanceKm,
            referencePetrolPrice = refPetrolPrice,
            baselinePetrolPer100 = baselinePetrolPer100,
            conversionCost = convCost,
            paybackProgress = paybackProgress,
            remainingToPayback = remaining,
        )
    }
}
