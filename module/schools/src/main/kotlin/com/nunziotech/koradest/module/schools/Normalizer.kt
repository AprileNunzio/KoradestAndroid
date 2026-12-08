package com.nunziotech.koradest.module.schools

import java.text.Normalizer

internal object TextNormalizer {
    private val Marks = Regex("\\p{M}+")
    private val Separators = Regex("[^a-z0-9]+")

    fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
            .replace(Marks, "")
            .replace(Separators, " ")
            .trim()

    fun tokens(value: String): List<String> = normalize(value).split(' ').filter { it.isNotEmpty() }
}
