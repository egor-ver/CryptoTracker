package io.github.egorver.cryptotracker.data.remote

import io.github.egorver.cryptotracker.data.remote.dto.CoinDto
import io.github.egorver.cryptotracker.data.remote.dto.MarketChartDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface CoinApi{
    @GET("coins/markets")
    suspend fun getCoins(
        @Query("vs_currency") currency: String = "usd",
        @Query("order") order: String = "market_cap_desc",
        @Query("per_page") perPage: Int = 50,
        @Query("page") page: Int = 1,
        // Конкретные монеты по id через запятую: так подтягиваем избранное, которое выпало из топа
        @Query("ids") ids: String? = null
    ): List<CoinDto>

    @GET("coins/{id}/market_chart")
    suspend fun getMarketChart(
        @Path("id") id: String,
        @Query("vs_currency") currency: String = "usd",
        @Query("days") days: Int
    ): MarketChartDto

}