package com.uiui.calculator.domain

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class UnitCategory(val label: String) {
    Currency("Currency"),
    Length("Length"),
    Mass("Weight"),
    Temperature("Temperature"),
    Area("Area"),
    Volume("Volume"),
    Speed("Speed"),
    Time("Time"),
    Data("Data")
}

@Immutable
data class ConversionUnit(
    val id: String,
    val symbol: String,
    val name: String,
    val category: UnitCategory,
    // Multiplicative factor to the category base unit; unused for affine temperature conversions.
    val toBaseFactor: Double = 1.0
)

object UnitConverter {
    private val mc = MathContext(12, RoundingMode.HALF_UP)

    // Currency uses USD as base with offline reference rates.
    val allUnits: List<ConversionUnit> = listOf(
        ConversionUnit("usd", "USD", "US Dollar", UnitCategory.Currency, 1.0),
        ConversionUnit("idr", "IDR", "Indonesian Rupiah", UnitCategory.Currency, 1.0 / 16200.0),
        ConversionUnit("eur", "EUR", "Euro", UnitCategory.Currency, 1.0 / 0.92),
        ConversionUnit("jpy", "JPY", "Japanese Yen", UnitCategory.Currency, 1.0 / 154.0),
        ConversionUnit("sgd", "SGD", "Singapore Dollar", UnitCategory.Currency, 1.0 / 1.34),
        ConversionUnit("myr", "MYR", "Malaysian Ringgit", UnitCategory.Currency, 1.0 / 4.45),
        ConversionUnit("gbp", "GBP", "British Pound", UnitCategory.Currency, 1.0 / 0.79),
        ConversionUnit("aud", "AUD", "Australian Dollar", UnitCategory.Currency, 1.0 / 1.54),
        ConversionUnit("krw", "KRW", "South Korean Won", UnitCategory.Currency, 1.0 / 1380.0),
        ConversionUnit("cny", "CNY", "Chinese Yuan", UnitCategory.Currency, 1.0 / 7.25),

        ConversionUnit("mm", "mm", "Millimeter", UnitCategory.Length, 0.001),
        ConversionUnit("cm", "cm", "Centimeter", UnitCategory.Length, 0.01),
        ConversionUnit("m", "m", "Meter", UnitCategory.Length, 1.0),
        ConversionUnit("km", "km", "Kilometer", UnitCategory.Length, 1000.0),
        ConversionUnit("in", "in", "Inch", UnitCategory.Length, 0.0254),
        ConversionUnit("ft", "ft", "Foot", UnitCategory.Length, 0.3048),
        ConversionUnit("yd", "yd", "Yard", UnitCategory.Length, 0.9144),
        ConversionUnit("mi", "mi", "Mile", UnitCategory.Length, 1609.344),

        ConversionUnit("mg", "mg", "Milligram", UnitCategory.Mass, 1e-6),
        ConversionUnit("g", "g", "Gram", UnitCategory.Mass, 0.001),
        ConversionUnit("kg", "kg", "Kilogram", UnitCategory.Mass, 1.0),
        ConversionUnit("t", "t", "Metric Ton", UnitCategory.Mass, 1000.0),
        ConversionUnit("oz", "oz", "Ounce", UnitCategory.Mass, 0.028349523125),
        ConversionUnit("lb", "lb", "Pound", UnitCategory.Mass, 0.45359237),

        ConversionUnit("c", "°C", "Celsius", UnitCategory.Temperature, 1.0),
        ConversionUnit("f", "°F", "Fahrenheit", UnitCategory.Temperature, 1.0),
        ConversionUnit("k", "K", "Kelvin", UnitCategory.Temperature, 1.0),

        ConversionUnit("cm2", "cm²", "Square Centimeter", UnitCategory.Area, 0.0001),
        ConversionUnit("m2", "m²", "Square Meter", UnitCategory.Area, 1.0),
        ConversionUnit("ha", "ha", "Hectare", UnitCategory.Area, 10000.0),
        ConversionUnit("km2", "km²", "Square Kilometer", UnitCategory.Area, 1_000_000.0),
        ConversionUnit("ft2", "ft²", "Square Foot", UnitCategory.Area, 0.09290304),
        ConversionUnit("acre", "ac", "Acre", UnitCategory.Area, 4046.8564224),

        ConversionUnit("ml", "mL", "Milliliter", UnitCategory.Volume, 0.001),
        ConversionUnit("l", "L", "Liter", UnitCategory.Volume, 1.0),
        ConversionUnit("m3", "m³", "Cubic Meter", UnitCategory.Volume, 1000.0),
        ConversionUnit("floz", "fl oz", "US Fluid Ounce", UnitCategory.Volume, 0.0295735296),
        ConversionUnit("cup", "cup", "US Cup", UnitCategory.Volume, 0.2365882365),
        ConversionUnit("gal", "gal", "US Gallon", UnitCategory.Volume, 3.785411784),

        ConversionUnit("ms", "m/s", "Meters/Second", UnitCategory.Speed, 1.0),
        ConversionUnit("kmh", "km/h", "Kilometers/Hour", UnitCategory.Speed, 1.0 / 3.6),
        ConversionUnit("mph", "mph", "Miles/Hour", UnitCategory.Speed, 0.44704),
        ConversionUnit("knot", "kn", "Knot", UnitCategory.Speed, 0.5144444444),

        ConversionUnit("t_ms", "ms", "Millisecond", UnitCategory.Time, 0.001),
        ConversionUnit("t_s", "s", "Second", UnitCategory.Time, 1.0),
        ConversionUnit("t_min", "min", "Minute", UnitCategory.Time, 60.0),
        ConversionUnit("t_hr", "hr", "Hour", UnitCategory.Time, 3600.0),
        ConversionUnit("t_day", "day", "Day", UnitCategory.Time, 86400.0),

        ConversionUnit("b", "B", "Byte", UnitCategory.Data, 1.0 / (1024.0 * 1024.0)),
        ConversionUnit("kb", "KB", "Kilobyte", UnitCategory.Data, 1.0 / 1024.0),
        ConversionUnit("mb", "MB", "Megabyte", UnitCategory.Data, 1.0),
        ConversionUnit("gb", "GB", "Gigabyte", UnitCategory.Data, 1024.0),
        ConversionUnit("tb", "TB", "Terabyte", UnitCategory.Data, 1024.0 * 1024.0)
    )

    fun unitsFor(category: UnitCategory): List<ConversionUnit> =
        allUnits.filter { it.category == category }

    fun defaultPairFor(category: UnitCategory): Pair<ConversionUnit, ConversionUnit> {
        val list = unitsFor(category)
        return when (category) {
            UnitCategory.Currency -> unitById("usd") to unitById("idr")
            UnitCategory.Length -> unitById("km") to unitById("mi")
            UnitCategory.Mass -> unitById("kg") to unitById("lb")
            UnitCategory.Temperature -> unitById("c") to unitById("f")
            UnitCategory.Area -> unitById("m2") to unitById("ft2")
            UnitCategory.Volume -> unitById("l") to unitById("gal")
            UnitCategory.Speed -> unitById("kmh") to unitById("mph")
            UnitCategory.Time -> unitById("t_hr") to unitById("t_min")
            UnitCategory.Data -> unitById("gb") to unitById("mb")
        }.let { (a, b) -> (a ?: list.first()) to (b ?: list.last()) }
    }

    fun unitById(id: String): ConversionUnit? = allUnits.firstOrNull { it.id == id }

    fun convert(value: BigDecimal, from: ConversionUnit, to: ConversionUnit): BigDecimal? {
        if (from.category != to.category) return null
        if (from.id == to.id) return value

        val rawDouble = value.toDouble()
        if (!rawDouble.isFinite()) return null

        val converted = if (from.category == UnitCategory.Temperature) {
            val celsius = when (from.id) {
                "c" -> rawDouble
                "f" -> (rawDouble - 32.0) * 5.0 / 9.0
                "k" -> rawDouble - 273.15
                else -> return null
            }
            when (to.id) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> return null
            }
        } else {
            rawDouble * from.toBaseFactor / to.toBaseFactor
        }

        if (!converted.isFinite()) return null
        return runCatching { BigDecimal(converted, mc) }.getOrNull()
    }
}
