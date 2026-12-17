package io.github.egorver.cryptotracker.testutil

import io.github.egorver.cryptotracker.data.remote.CoinApi
import io.github.egorver.cryptotracker.data.remote.dto.CoinDto
import io.github.egorver.cryptotracker.data.remote.dto.MarketChartDto

class FakeCoinApi: CoinApi {
    var error: Exception? = null
    // Ошибка именно запроса по ids (избранное вне топа), основной список при этом грузится
    var idsError: Exception? = null
    var idsRequests = mutableListOf<String>()
    var chartError: Exception? = null
    var chartRequests = mutableListOf<Pair<String, Int>>()
    var chartPrices: List<List<Double>> = listOf(
        listOf(2_000.0, 20.0),
        listOf(1_000.0, 10.0),
        listOf(3_000.0)
    )

    private fun dto(id: String, name: String = "BTC") = CoinDto(
        id = id,
        currentPrice = 70000.0,
        image = "FakeUrl",
        name = name,
        symbol = "FakeSymbol",
        priceChangePercentage24h = 1.0
    )

    override suspend fun getCoins(
        currency: String,
        order: String,
        perPage: Int,
        page: Int,
        ids: String?
    ): List<CoinDto> {
        if (ids != null) {
            idsRequests.add(ids)
            idsError?.let { throw it }
            return ids.split(",").map { dto(it, name = "Outsider $it") }
        }
        error?.let { throw it }
        return listOf(dto("1"))
    }

    override suspend fun getMarketChart(id: String, currency: String, days: Int): MarketChartDto {
        chartRequests.add(id to days)
        chartError?.let { throw it }
        return MarketChartDto(chartPrices)
    }
}
