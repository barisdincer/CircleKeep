package com.barisdincer.circlekeep.data

private val turkishAlphabetOrder = mapOf(
    ' ' to "00",
    'a' to "01",
    'â' to "01",
    'b' to "02",
    'c' to "03",
    'ç' to "04",
    'd' to "05",
    'e' to "06",
    'f' to "07",
    'g' to "08",
    'ğ' to "09",
    'h' to "10",
    'ı' to "11",
    'i' to "12",
    'î' to "12",
    'j' to "13",
    'k' to "14",
    'l' to "15",
    'm' to "16",
    'n' to "17",
    'o' to "18",
    'ö' to "19",
    'p' to "20",
    'q' to "21",
    'r' to "22",
    's' to "23",
    'ş' to "24",
    't' to "25",
    'u' to "26",
    'û' to "26",
    'ü' to "27",
    'v' to "28",
    'w' to "29",
    'x' to "30",
    'y' to "31",
    'z' to "32",
)

fun turkishSortKey(value: String): String {
    return value.trim()
        .map { char ->
            val normalized = char.toTurkishLowercase()
            turkishAlphabetOrder[normalized] ?: "99$normalized"
        }
        .joinToString(separator = ".")
}

fun <T> Iterable<T>.sortedByTurkish(selector: (T) -> String): List<T> {
    return sortedWith(compareBy<T> { turkishSortKey(selector(it)) }.thenBy(selector))
}

fun String.toTurkishLowercase(): String {
    val builder = StringBuilder(length)
    for (char in this) {
        builder.append(char.toTurkishLowercase())
    }
    return builder.toString()
}

fun String.toTurkishUppercase(): String {
    val builder = StringBuilder(length)
    for (char in this) {
        builder.append(char.toTurkishUppercase())
    }
    return builder.toString()
}

fun String.containsTurkishIgnoreCase(query: String): Boolean {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return true
    return this.toTurkishLowercase().contains(trimmed.toTurkishLowercase())
}

fun String.turkishInitials(maxChars: Int = 2): String {
    val parts = trim()
        .split(' ', '-', '\t', '\n')
        .filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> ""
        parts.size == 1 -> parts.first().take(1).toTurkishUppercase()
        else -> (parts.first().take(1) + parts.last().take(1)).toTurkishUppercase()
    }.take(maxChars)
}

private fun Char.toTurkishLowercase(): Char = when (this) {
    'I' -> 'ı'
    'İ' -> 'i'
    'Ç' -> 'ç'
    'Ğ' -> 'ğ'
    'Ö' -> 'ö'
    'Ş' -> 'ş'
    'Ü' -> 'ü'
    'Â' -> 'â'
    'Î' -> 'î'
    'Û' -> 'û'
    else -> lowercaseChar()
}

private fun Char.toTurkishUppercase(): Char = when (this) {
    'i' -> 'İ'
    'ı' -> 'I'
    'ç' -> 'Ç'
    'ğ' -> 'Ğ'
    'ö' -> 'Ö'
    'ş' -> 'Ş'
    'ü' -> 'Ü'
    'â' -> 'Â'
    'î' -> 'Î'
    'û' -> 'Û'
    else -> uppercaseChar()
}
