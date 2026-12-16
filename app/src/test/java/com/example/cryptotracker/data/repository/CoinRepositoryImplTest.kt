package com.example.cryptotracker.data.repository

import com.example.cryptotracker.data.local.db.CoinEntity
import com.example.cryptotracker.domain.error.DataException
import com.example.cryptotracker.domain.model.ChartPeriod
import com.example.cryptotracker.testutil.FakeCoinApi
import com.example.cryptotracker.testutil.FakeCoinDao
import com.example.cryptotracker.testutil.FakeFavoritesRepository
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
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
    @Test
    fun `getCoins корректно возвращает и сохраняет монеты в DAO`() = runTest{
        val result = repository.getCoins()
        assertEquals(1, result.size)
        assertEquals("1", result[0].id)
        assertEquals(1, dao.stored.size)
        assertEquals("1", dao.stored[0].id)
    }
    @Test
    fun `когда нет сети, но кэш есть, отдаётся кэш`() = runTest{
        dao.stored += (CoinEntity(
            id = "cached", symbol = "ETH", name = "Ethereum",
            imageUrl = "url", price = 3000.0, priceChange = 1.0
        ))
        api.error = IOException()
        val result = repository.getCoins()
        assertEquals(listOf("cached"), result.map { it.id })
    }
    @Test
    fun `когда нет сети и кэш пуст бросается DataException Network`() = runTest{
        api.error = IOException()
        try{
            repository.getCoins()
            fail("Исключение не вылетело")
        } catch (e: DataException.Network) {
        }
    }
    @Test
    fun `ошибка сервера при пустом кэше бросается как DataException Server`() = runTest{
        api.error = HttpException(Response.error<Any>(500, "".toResponseBody(null)))
        try{
            repository.getCoins()
            fail("Исключение не вылетело")
        } catch (e: DataException.Server) {
        }
    }
    @Test
    fun `refreshCoins обновляет кэш из сети`() = runTest{
        repository.refreshCoins()

        assertEquals(listOf("1"), dao.stored.map { it.id })
    }
    @Test
    fun `refreshCoins без сети бросает ошибку и не трогает кэш`() = runTest{
        dao.stored += (CoinEntity(
            id = "cached", symbol = "ETH", name = "Ethereum",
            imageUrl = "url", price = 3000.0, priceChange = 1.0
        ))
        api.error = IOException()
        try{
            repository.refreshCoins()
            fail("Исключение не вылетело")
        } catch (e: DataException.Network) {
        }
        assertEquals(listOf("cached"), dao.stored.map { it.id })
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
        api.chartError = HttpException(Response.error<Any>(429, "".toResponseBody(null)))
        try{
            repository.getPriceHistory("btc", ChartPeriod.DAY)
            fail("Исключение не вылетело")
        } catch (e: DataException.RateLimited) {
        }
    }
    @Test
    fun `ошибка сервера при непустом кэше отдаёт кэш`() = runTest{
        dao.stored += (CoinEntity(
            id = "cached", symbol = "ETH", name = "Ethereum",
            imageUrl = "url", price = 3000.0, priceChange = 1.0
        ))
        api.error = HttpException(Response.error<Any>(500, "".toResponseBody(null)))
        assertEquals(listOf("cached"), repository.getCoins().map { it.id })
    }
    @Test
    fun `429 при загрузке списка без кэша бросается как DataException RateLimited`() = runTest{
        api.error = HttpException(Response.error<Any>(429, "".toResponseBody(null)))
        try{
            repository.getCoins()
            fail("Исключение не вылетело")
        } catch (e: DataException.RateLimited) {
        }
    }
    @Test
    fun `избранная монета вне топа подтягивается по id и остаётся в кэше`() = runTest{
        favorites.editFavorites("outsider")

        repository.refreshCoins()

        assertEquals(listOf("outsider"), api.idsRequests)
        assertEquals(listOf("1", "outsider"), dao.stored.map { it.id })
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
        dao.stored += CoinEntity(
            id = "outsider", symbol = "OUT", name = "Outsider",
            imageUrl = "url", price = 1.0, priceChange = 0.0
        )
        favorites.editFavorites("outsider")
        api.idsError = HttpException(Response.error<Any>(429, "".toResponseBody(null)))

        repository.refreshCoins()

        assertEquals(listOf("1", "outsider"), dao.stored.map { it.id })
        assertEquals("Outsider", dao.stored.last().name)
    }
}
