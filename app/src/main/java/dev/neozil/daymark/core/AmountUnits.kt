package dev.neozil.daymark.core

import java.math.BigDecimal
import kotlin.math.roundToInt

/** Canonical unit conversion for volume goals. Stored volume values are whole millilitres. */
object AmountUnits {
    fun convert(value: Double, fromUnit: String, toUnit: String): Double = when {
        fromUnit == toUnit -> value
        fromUnit == "L" && toUnit == "ml" -> value * 1000.0
        fromUnit == "ml" && toUnit == "L" -> value / 1000.0
        else -> value
    }

    fun toMillilitres(value: Double, displayUnit: String): Int =
        convert(value, displayUnit, "ml").roundToInt().coerceAtLeast(1)

    fun formatInput(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
