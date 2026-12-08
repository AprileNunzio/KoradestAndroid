package com.nunziotech.koradest.module.family

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

object Statistics {
    fun mean(values: List<Long>): Double = if (values.isEmpty()) 0.0 else values.sum().toDouble() / values.size

    fun standardDeviation(values: List<Long>): Double {
        if (values.size < 2) return 0.0
        val m = mean(values)
        return sqrt(values.sumOf { (it - m) * (it - m) } / (values.size - 1))
    }

    fun normalCdf(z: Double): Double {
        val t = 1.0 / (1.0 + 0.2316419 * abs(z))
        val d = 0.3989422804014327 * exp(-z * z / 2.0)
        val tail = d * t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))))
        return if (z >= 0) 1.0 - tail else tail
    }

    fun probabilityAtMost(limit: Double, mean: Double, deviation: Double): Double =
        if (deviation <= 0.0) (if (mean <= limit) 1.0 else 0.0) else normalCdf((limit - mean) / deviation)

    fun movingAverage(values: List<Long>, window: Int): List<Double> =
        values.indices.map { i ->
            val from = (i - window + 1).coerceAtLeast(0)
            values.subList(from, i + 1).average()
        }
}
