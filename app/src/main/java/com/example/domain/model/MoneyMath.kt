package com.example.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Decimal-safe monetary math and formatting utility.
 * All monetary amounts are stored as integer minor units (halalas for SAR, paisa for BDT).
 * Floating-point arithmetic (Float/Double) is strictly avoided.
 */
object MoneyMath {
  private val HUNDRED = BigDecimal(100)
  private val TEN_THOUSAND = BigDecimal(10_000)

  private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

  /** Converts Bengali numerals (০-৯) in user input to ASCII digits (0-9). */
  fun normalizeDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      val bnIndex = BENGALI_DIGITS.indexOf(ch)
      if (bnIndex >= 0) {
        sb.append(('0'.code + bnIndex).toChar())
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  /** Converts ASCII digits (0-9) to Bengali numerals (০-৯) when Bengali UI is active. */
  fun localizeDigits(text: String, language: AppLanguage): String {
    if (language != AppLanguage.BN) return text
    val sb = StringBuilder(text.length)
    for (ch in text) {
      if (ch in '0'..'9') {
        sb.append(BENGALI_DIGITS[ch - '0'])
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  /**
   * Parses a user-entered decimal string (English or Bengali digits) into exact non-negative minor units.
   * Rejects negative values, malformed strings, or more than 2 fractional digits.
   */
  fun parseToMinorUnits(rawInput: String): Long? {
    val cleaned = normalizeDigits(rawInput).replace(",", "").trim()
    if (cleaned.isEmpty()) return null
    val regex = Regex("^\\d+(\\.\\d{1,2})?$")
    if (!regex.matches(cleaned)) return null
    return try {
      val decimal = BigDecimal(cleaned)
      decimal.multiply(HUNDRED).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Parses a percentage string (e.g. "10", "12.5", "7.25") into integer basis points (0..10000).
   * 1% = 100 bps, 10% = 1000 bps, 100% = 10000 bps.
   */
  fun parsePercentToBps(rawInput: String): Int? {
    val cleaned = normalizeDigits(rawInput).replace(",", "").trim()
    if (cleaned.isEmpty()) return null
    val regex = Regex("^\\d{1,3}(\\.\\d{1,2})?$")
    if (!regex.matches(cleaned)) return null
    return try {
      val bps = BigDecimal(cleaned).multiply(HUNDRED).setScale(0, RoundingMode.UNNECESSARY).intValueExact()
      if (bps in 0..10_000) bps else null
    } catch (_: Exception) {
      null
    }
  }

  /** Formats basis points (e.g. 1000 -> "10%", 1250 -> "12.5%"). */
  fun formatBpsAsPercent(bps: Int, language: AppLanguage = AppLanguage.EN): String {
    val whole = bps / 100
    val frac = abs(bps % 100)
    val raw =
      when {
        frac == 0 -> "$whole%"
        frac % 10 == 0 -> "$whole.${frac / 10}%"
        else -> "$whole.${"%02d".format(frac)}%"
      }
    return localizeDigits(raw, language)
  }

  /** Formats basis points as plain input string (e.g. 1000 -> "10", 1250 -> "12.5"). */
  fun formatBpsForInput(bps: Int): String {
    val whole = bps / 100
    val frac = abs(bps % 100)
    return when {
      frac == 0 -> "$whole"
      frac % 10 == 0 -> "$whole.${frac / 10}"
      else -> "$whole.${"%02d".format(frac)}"
    }
  }

  /**
   * Decimal-safe benefits calculation using exact BigDecimal HALF_UP rounding.
   * Example: 10,000 minor units (100.00) at 1000 bps (10%) = 1,000 minor units (10.00).
   */
  fun calculateBenefitsMinor(eligibleMinor: Long, rateBps: Int): Long {
    if (eligibleMinor <= 0L || rateBps <= 0) return 0L
    return BigDecimal.valueOf(eligibleMinor)
      .multiply(BigDecimal.valueOf(rateBps.toLong()))
      .divide(TEN_THOUSAND, 0, RoundingMode.HALF_UP)
      .longValueExact()
  }

  /** Formats minor units as plain decimal string for text fields ("1250.50" or "1250"). */
  fun formatMinorForInput(minorUnits: Long): String {
    val negative = minorUnits < 0L
    val absVal = abs(minorUnits)
    val whole = absVal / 100L
    val frac = absVal % 100L
    val prefix = if (negative) "-" else ""
    return if (frac == 0L) "$prefix$whole" else "$prefix$whole.${"%02d".format(frac)}"
  }

  /** Formats minor units with currency grouping (e.g. SAR 1,250.50 or ৳ 15,400.00). */
  fun formatCurrency(
    minorUnits: Long,
    currency: CurrencyCode,
    language: AppLanguage,
    showPositiveSign: Boolean = false,
  ): String {
    val negative = minorUnits < 0L
    val absVal = abs(minorUnits)
    val whole = absVal / 100L
    val frac = absVal % 100L
    val groupedWhole =
      if (currency == CurrencyCode.BDT) {
        formatSouthAsianGrouping(whole)
      } else {
        formatStandardGrouping(whole)
      }
    val sign =
      when {
        negative -> "-"
        showPositiveSign && minorUnits > 0L -> "+"
        else -> ""
      }
    val numberPart = "$groupedWhole.${"%02d".format(frac)}"
    val formatted =
      when (currency) {
        CurrencyCode.SAR ->
          if (language == AppLanguage.BN) {
            "$sign$numberPart ${currency.symbolBn}"
          } else {
            "${sign}${currency.symbolEn} $numberPart"
          }
        CurrencyCode.BDT -> "${sign}${currency.symbolEn} $numberPart"
      }
    return localizeDigits(formatted, language)
  }

  /** Compact CSV-safe decimal string (always ASCII, never localized). */
  fun formatDecimalAscii(minorUnits: Long): String {
    val negative = minorUnits < 0L
    val absVal = abs(minorUnits)
    val whole = absVal / 100L
    val frac = absVal % 100L
    val sign = if (negative) "-" else ""
    return "$sign$whole.${"%02d".format(frac)}"
  }

  private fun formatStandardGrouping(value: Long): String {
    val raw = value.toString()
    if (raw.length <= 3) return raw
    val sb = StringBuilder()
    var count = 0
    for (i in raw.length - 1 downTo 0) {
      if (count > 0 && count % 3 == 0) sb.append(',')
      sb.append(raw[i])
      count++
    }
    return sb.reverse().toString()
  }

  /** South Asian grouping for BDT (e.g. 12,34,567). */
  private fun formatSouthAsianGrouping(value: Long): String {
    val raw = value.toString()
    if (raw.length <= 3) return raw
    val lastThree = raw.substring(raw.length - 3)
    val leading = raw.substring(0, raw.length - 3)
    val sb = StringBuilder()
    var count = 0
    for (i in leading.length - 1 downTo 0) {
      if (count > 0 && count % 2 == 0) sb.append(',')
      sb.append(leading[i])
      count++
    }
    return sb.reverse().toString() + "," + lastThree
  }
}
