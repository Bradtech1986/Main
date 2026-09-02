package com.mealprep.crockpot.data.grocery

import kotlin.math.floor
import kotlin.math.roundToInt

/** Formats a decimal ingredient quantity as a friendly shopping-list amount, e.g. 1.5 -> "1 1/2". */
object QuantityFormat {

    private val fractions = listOf(
        0.125 to "1/8",
        0.25 to "1/4",
        0.33 to "1/3",
        0.34 to "1/3",
        0.5 to "1/2",
        0.66 to "2/3",
        0.67 to "2/3",
        0.75 to "3/4",
    )

    fun format(quantity: Double): String {
        val rounded = (quantity * 100).roundToInt() / 100.0
        val whole = floor(rounded).toInt()
        val remainder = rounded - whole

        val fractionLabel = fractions.firstOrNull { (value, _) -> kotlin.math.abs(value - remainder) < 0.02 }?.second

        return when {
            remainder < 0.02 -> whole.toString()
            fractionLabel != null && whole == 0 -> fractionLabel
            fractionLabel != null -> "$whole $fractionLabel"
            whole == 0 -> trimTrailingZeros(rounded)
            else -> trimTrailingZeros(rounded)
        }
    }

    private fun trimTrailingZeros(value: Double): String {
        val text = "%.2f".format(value)
        return text.trimEnd('0').trimEnd('.')
    }
}
