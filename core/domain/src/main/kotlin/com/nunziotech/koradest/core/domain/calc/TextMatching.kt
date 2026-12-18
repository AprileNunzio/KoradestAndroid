package com.nunziotech.koradest.core.domain.calc

internal fun String.containsWord(word: String): Boolean =
    Regex("(?<![\\p{L}\\p{N}])${Regex.escape(word)}(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE).containsMatchIn(this)
