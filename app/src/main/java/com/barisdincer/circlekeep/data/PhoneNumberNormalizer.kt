package com.barisdincer.circlekeep.data

object PhoneNumberNormalizer {
    fun normalize(rawNumber: String): String {
        val trimmed = rawNumber.trim()
        val hasExplicitPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isBlank()) return ""

        return when {
            digits.startsWith("00") -> digits.drop(2)
            hasExplicitPlus -> digits
            digits.length == 11 && digits.startsWith("0") -> "90${digits.drop(1)}"
            digits.length == 10 && digits.first() in '2'..'8' -> "90$digits"
            else -> digits
        }
    }

    fun matches(left: String, right: String): Boolean {
        val normalizedLeft = normalize(left)
        val normalizedRight = normalize(right)
        if (normalizedLeft.isBlank() || normalizedRight.isBlank()) return false
        if (normalizedLeft == normalizedRight) return true

        // Only match by 10-digit tail when both numbers do not carry conflicting country prefixes.
        if (normalizedLeft.length < 10 || normalizedRight.length < 10) return false
        val leftPrefix = normalizedLeft.dropLast(10)
        val rightPrefix = normalizedRight.dropLast(10)
        if (leftPrefix.isNotEmpty() && rightPrefix.isNotEmpty() && leftPrefix != rightPrefix) {
            return false
        }
        return normalizedLeft.takeLast(10) == normalizedRight.takeLast(10)
    }
}
