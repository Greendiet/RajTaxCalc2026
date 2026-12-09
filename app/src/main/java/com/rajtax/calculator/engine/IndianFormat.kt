package com.rajtax.calculator.engine

import kotlin.math.abs

object IndianFormat {
    fun format(amount: Long): String {
        if (amount == 0L) return "0"
        val neg = amount < 0L
        val digits = abs(amount).toString()
        val formatted = if (digits.length <= 3) {
            digits
        } else {
            val last3 = digits.takeLast(3)
            val rest = digits.dropLast(3)
            val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
            "$grouped,$last3"
        }
        return if (neg) "-$formatted" else formatted
    }
}
