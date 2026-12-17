package io.github.egorver.cryptotracker.testutil

import io.github.egorver.cryptotracker.domain.model.ChartPeriod
import io.github.egorver.cryptotracker.domain.model.Coin
import io.github.egorver.cryptotracker.domain.model.PricePoint
import io.github.egorver.cryptotracker.domain.repository.CoinRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// cached: что уже лежит в кэше до первой загрузки. Удачный refreshCoins кладёт в кэш sampleCoins, как настоящий.
class FakeRepository(
    private val error: Exception? = null,
    cached: List<Coin> = emptyList()
): CoinRepository{
    companion object {
        val sampleCoins = listOf(
            Coin(id = "id_1",
                price = 50000.0,
                imageUrl = "image_url",
                name = "Bitcoin",
                priceChange = 2.2,
                symbol = "BTC"),
            Coin(id = "id_2",
                price = 3000.0,
                imageUrl = "image_url",
                name = "Ethereum",
                priceChange = 1.2,
                symbol = "ETH")
        )
    }
    // Ошибка и данные истории цен меняются прямо в тесте: можно сломать запрос, а потом «починить» и нажать «Повторить»
    var historyError: Exception? = null
    var historyPoints: List<PricePoint> = listOf(
        PricePoint(1_000, 10.0),
        PricePoint(2_000, 15.0),
        PricePoint(3_000, 12.0)
    )
    val historyRequests = mutableListOf<ChartPeriod>()
    // Ошибку можно снять посреди теста, чтобы проверить «Повторить»
    var refreshError: Exception? = error
    val cache = MutableStateFlow(cached)

    var refreshCount = 0
        private set

    override fun observeCoins(): Flow<List<Coin>> = cache

    override fun observeCoin(id: String): Flow<Coin?> = cache.map { list -> list.find { it.id == id } }

    override suspend fun refreshCoins() {
        refreshCount++
        refreshError?.let { throw it }
        cache.value = sampleCoins
    }

    override suspend fun getPriceHistory(id: String, period: ChartPeriod): List<PricePoint> {
        historyRequests.add(period)
        historyError?.let { throw it }
        return historyPoints
    }
}
