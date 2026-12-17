package io.github.egorver.cryptotracker.data.repository

import io.github.egorver.cryptotracker.data.local.db.CoinEntity
import io.github.egorver.cryptotracker.domain.error.DataException
import io.github.egorver.cryptotracker.domain.model.ChartPeriod
import io.github.egorver.cryptotracker.testutil.FakeCoinApi
import io.github.egorver.cryptotracker.testutil.FakeCoinDao
import io.github.egorver.cryptotracker.testutil.FakeFavoritesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class CoinRepositoryImplTest {
    private val api = FakeCoinApi()
    private val dao = FakeCoinDao()
    private val favorites = FakeFavoritesRepository()
    private val repository = CoinRepositoryImpl(api, dao, favorites)

    private fun cachedEntity(id: String = "cached", position: Int = 0) = CoinEntity(
        id = id, symbol = "ETH", name = "Ethereum",
        imageUrl = "url", price = 3000.0, priceChange = 1.0, position = position
    )

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody(null)))

    @Test
    fun `refreshCoins сохраняет монеты в кэш, а observeCoins их отдаёт`() = runTest{
        repository.refreshCoins()

        assertEquals(listOf("1"), dao.stored.map { it.id })
        assertEquals(listOf("1"), repository.observeCoins().first().map { it.id })
    }
    @Test
    fun `observeCoins отдаёт монеты в порядке из API, а не в порядке записи`() = runTest{
        dao.stored = listOf(cachedEntity("b", position = 1), cachedEntity("a", position = 0))

        assertEquals(listOf("a", "b"), repository.observeCoins().first().map { it.id })
    }
    @Test
    fun `refreshCoins без сети бросает DataException Network и не трогает кэш`() = runTest{
        dao.stored = listOf(cachedEntity())
        api.error = IOException()
        try{
            repository.refreshCoins()
            fail("Исключение не вылетело")
        } catch (e: DataException.Network) {
        }
        assertEquals(listOf("cached"), dao.stored.map { it.id })
        assertEquals(listOf("cached"), repository.observeCoins().first().map { it.id })
    }
    @Test
    fun `ошибка сервера бросается как DataException Server`() = runTest{
        api.error = httpError(500)
        try{
            repository.refreshCoins()
            fail("Исключение не вылетело")
        } catch (e: DataException.Server) {
        }
    }
    @Test
    fun `429 при обновлении списка бросается как DataException RateLimited`() = runTest{
        api.error = httpError(429)
        try{
            repository.refreshCoins()
            fail("Исключение не вылетело")
        } catch (e: DataException.RateLimited) {
        }
    }
    @Test
    fun `observeCoin отдаёт монету из кэша, а для неизвестного id null`() = runTest{
        dao.stored = listOf(cachedEntity())

        assertEquals("Ethereum", repository.observeCoin("cached").first()?.name)
        assertNull(repository.observeCoin("unknown").first())
    }
    @Test
    fun `история цен просит у API нужное число дней и сортирует точки`() = runTest{
        val points = repository.getPriceHistory("btc", ChartPeriod.MONTH)

        assertEquals(listOf("btc" to 30), api.chartRequests)
        assertEquals(listOf(1_000L, 2_000L), points.map { it.timestamp })
    }
    @Test
    fun `история цен без сети бросает DataException Network`() = runTest{
        api.chartError = IOException()
        try{
            repository.getPriceHistory("btc", ChartPeriod.DAY)
            fail("Исключение не вылетело")
        } catch (e: DataException.Network) {
        }
    }
    @Test
    fun `история цен при лимите запросов 429 бросает DataException RateLimited`() = runTest{
        api.chartError = httpError(429)
        try{
            repository.getPriceHistory("btc", ChartPeriod.DAY)
            fail("Исключение не вылетело")
        } catch (e: DataException.RateLimited) {
        }
    }
    @Test
    fun `избранная монета вне топа подтягивается по id и остаётся в кэше`() = runTest{
        favorites.editFavorites("outsider")

        repository.refreshCoins()

        assertEquals(listOf("outsider"), api.idsRequests)
        assertEquals(listOf("1", "outsider"), repository.observeCoins().first().map { it.id })
    }
    @Test
    fun `избранная монета из топа отдельным запросом не берётся`() = runTest{
        favorites.editFavorites("1")

        repository.refreshCoins()

        assertEquals(emptyList<String>(), api.idsRequests)
        assertEquals(listOf("1"), dao.stored.map { it.id })
    }
    @Test
    fun `ошибка запроса избранного не ломает список и оставляет прежнюю версию монеты`() = runTest{
        dao.stored = listOf(cachedEntity("outsider"))
        favorites.editFavorites("outsider")
        api.idsError = httpError(429)

        repository.refreshCoins()

        assertEquals(listOf("1", "outsider"), dao.stored.map { it.id })
        assertEquals("Ethereum", dao.stored.last().name)
    }
}
