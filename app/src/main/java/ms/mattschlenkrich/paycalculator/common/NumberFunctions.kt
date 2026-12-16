package ms.mattschlenkrich.paycalculator.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

class NumberFunctions {
    private val dollarFormat = NumberFormat.getCurrencyInstance(Locale.CANADA)
    private val numberDisplay: NumberFormat = NumberFormat.getNumberInstance(Locale.CANADA)

    fun getDoubleFromDollars(dollars: String): Double {
        val trimmed = dollars.trim().replace("$", "").replace(",", "")
        return trimmed.toDoubleOrNull() ?: 0.0
    }

    fun displayDollars(num: Double): String {
        return dollarFormat.format(num)
    }

    fun displayNumberFromDouble(num: Double): String {
        return numberDisplay.format(num)
    }

    fun generateRandomIdAsLong(): Long {
        // UUIDs are 128-bit; we take the 64 least significant bit
        val uuid = UUID.randomUUID().leastSignificantBits
        return if (uuid == 0L) UUID.randomUUID().leastSignificantBits else uuid
    }

    fun getDoubleFromPercentString(percent: String): Double {
        val trimmed = percent.trim().replace("%", "")
        return (trimmed.toDoubleOrNull() ?: 0.0) / 100.0
    }

    fun getPercentStringFromDouble(num: Double): String {
        val percent = (num * 10000).roundToInt() / 100.0
        return "$percent%"
    }

    fun getDoubleFromDollarOrPercentString(numString: String?): Double {
        if (numString.isNullOrBlank()) return 0.0
        val trimmed = numString.trim()
        return if (trimmed.contains("%")) {
            getDoubleFromPercentString(trimmed)
        } else if (trimmed.contains("$")) {
            getDoubleFromDollars(trimmed)
        } else {
            trimmed.toDoubleOrNull() ?: 0.0
        }
    }

    fun roundTo2Decimals(num: Double): Double {
        return BigDecimal.valueOf(num).setScale(2, RoundingMode.HALF_UP).toDouble()
    }
}