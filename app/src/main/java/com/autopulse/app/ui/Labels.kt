package com.autopulse.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CarRepair
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocalCarWash
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.PropaneTank
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.TireRepair
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.autopulse.app.R
import com.autopulse.app.core.domain.Season
import com.autopulse.app.core.model.DrivingMode
import com.autopulse.app.core.model.ExpenseCategory
import com.autopulse.app.core.model.FuelType
import com.autopulse.app.core.model.PowertrainType
import com.autopulse.app.core.model.StatsPeriod

@Composable
fun FuelType.label(): String = stringResource(
    when (this) {
        FuelType.PETROL -> R.string.fuel_petrol
        FuelType.DIESEL -> R.string.fuel_diesel
        FuelType.LPG -> R.string.fuel_lpg
        FuelType.CNG -> R.string.fuel_cng
        FuelType.ELECTRIC -> R.string.fuel_electric
    }
)

fun FuelType.icon(): ImageVector = when (this) {
    FuelType.ELECTRIC -> Icons.Outlined.Bolt
    FuelType.LPG, FuelType.CNG -> Icons.Outlined.PropaneTank
    FuelType.PETROL, FuelType.DIESEL -> Icons.Outlined.LocalGasStation
}

@Composable
fun PowertrainType.label(): String = stringResource(
    when (this) {
        PowertrainType.PETROL -> R.string.powertrain_petrol
        PowertrainType.DIESEL -> R.string.powertrain_diesel
        PowertrainType.BIFUEL_LPG -> R.string.powertrain_bifuel_lpg
        PowertrainType.BIFUEL_CNG -> R.string.powertrain_bifuel_cng
        PowertrainType.HYBRID -> R.string.powertrain_hybrid
        PowertrainType.PHEV -> R.string.powertrain_phev
        PowertrainType.ELECTRIC -> R.string.powertrain_electric
    }
)

@Composable
fun ExpenseCategory.label(): String = stringResource(
    when (this) {
        ExpenseCategory.MAINTENANCE -> R.string.cat_maintenance
        ExpenseCategory.LPG_SERVICE -> R.string.cat_lpg_service
        ExpenseCategory.REPAIR -> R.string.cat_repair
        ExpenseCategory.TIRES -> R.string.cat_tires
        ExpenseCategory.INSURANCE -> R.string.cat_insurance
        ExpenseCategory.TAX_FINES -> R.string.cat_tax_fines
        ExpenseCategory.WASH_CARE -> R.string.cat_wash_care
        ExpenseCategory.PARKING_TOLLS -> R.string.cat_parking_tolls
        ExpenseCategory.ACCESSORIES -> R.string.cat_accessories
        ExpenseCategory.OTHER -> R.string.cat_other
    }
)

fun ExpenseCategory.icon(): ImageVector = when (this) {
    ExpenseCategory.MAINTENANCE -> Icons.Outlined.Build
    ExpenseCategory.LPG_SERVICE -> Icons.Outlined.PropaneTank
    ExpenseCategory.REPAIR -> Icons.Outlined.CarRepair
    ExpenseCategory.TIRES -> Icons.Outlined.TireRepair
    ExpenseCategory.INSURANCE -> Icons.Outlined.Security
    ExpenseCategory.TAX_FINES -> Icons.Outlined.ReceiptLong
    ExpenseCategory.WASH_CARE -> Icons.Outlined.LocalCarWash
    ExpenseCategory.PARKING_TOLLS -> Icons.Outlined.LocalParking
    ExpenseCategory.ACCESSORIES -> Icons.Outlined.Tune
    ExpenseCategory.OTHER -> Icons.Outlined.Category
}

@Composable
fun DrivingMode.label(): String = stringResource(
    when (this) {
        DrivingMode.MIXED -> R.string.mode_mixed
        DrivingMode.CITY -> R.string.mode_city
        DrivingMode.HIGHWAY -> R.string.mode_highway
        DrivingMode.OFFROAD -> R.string.mode_offroad
    }
)

@Composable
fun Season.label(): String = stringResource(
    when (this) {
        Season.WINTER -> R.string.season_winter
        Season.SPRING -> R.string.season_spring
        Season.SUMMER -> R.string.season_summer
        Season.AUTUMN -> R.string.season_autumn
    }
)

@Composable
fun StatsPeriod.label(): String = stringResource(
    when (this) {
        StatsPeriod.MONTH -> R.string.period_month
        StatsPeriod.QUARTER -> R.string.period_quarter
        StatsPeriod.YEAR -> R.string.period_year
        StatsPeriod.ALL -> R.string.period_all
    }
)
