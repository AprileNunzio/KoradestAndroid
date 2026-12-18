package com.nunziotech.koradest.core.notices

object NoticeLimits {
    const val MaxIdLength = 64
    const val MaxTitleLength = 80
    const val MaxBodyLength = 600
    const val MaxUrlLength = 300
    const val MaxStored = 50
    const val MaxAcknowledged = 500
    private val IdPattern = Regex("^[A-Za-z0-9._-]+$")

    fun isValidId(value: String): Boolean = value.length in 1..MaxIdLength && IdPattern.matches(value)

    fun isAllowedUrl(value: String): Boolean {
        if (value.length > MaxUrlLength) return false
        val lower = value.lowercase()
        return lower.startsWith("https://nunziotech.com/") || lower.startsWith("https://www.nunziotech.com/")
    }

    fun clean(value: String?, max: Int): String? =
        value
            ?.filterNot { it.isISOControl() && it != '\n' }
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.take(max)
}
