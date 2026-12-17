package io.github.egorver.cryptotracker.data.remote.dto

import kotlinx.serialization.Serializable

// prices: список пар [время в мс, цена]. Числа читаем в Double, время потом переводим в Long.
@Serializable
data class MarketChartDto(
    val prices: List<List<Double>>
)
