package com.example.cryptotracker.data.repository

import com.example.cryptotracker.data.local.db.CoinDao
import com.example.cryptotracker.data.local.mapper.toCoin
import com.example.cryptotracker.data.local.mapper.toEntity
import com.example.cryptotracker.data.remote.CoinApi
import com.example.cryptotracker.data.remote.mapper.toCoin
import com.example.cryptotracker.data.remote.mapper.toPricePoints
import com.example.cryptotracker.domain.error.DataException
import com.example.cryptotracker.domain.model.ChartPeriod
import com.example.cryptotracker.domain.model.Coin
import com.example.cryptotracker.domain.model.PricePoint
import com.example.cryptotracker.domain.repository.CoinRepository
import com.example.cryptotracker.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.first
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class CoinRepositoryImpl @Inject constructor(
    private val api: CoinApi,
    private val dao: CoinDao,
    private val favorites: FavoritesRepository
): CoinRepository {
    // Retrofit и OkHttp дальше репозитория не уходят: наружу только доменные ошибки
    private suspend fun <T> mapErrors(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: IOException) {
            throw DataException.Network(e)
        } catch (e: HttpException) {
            throw if (e.code() == 429) DataException.RateLimited(e) else DataException.Server(e)
        }
    }

    private suspend fun loadFromRoom(e: DataException): List<Coin>{
        val coins = dao.getCoins().map { it.toCoin() }
        if(coins.isEmpty()) throw e
        return coins
    }

    private suspend fun fetchAndCache(): List<Coin> {
        val top = api.getCoins().map { it.toCoin() }
        val coins = top + loadFavoritesOutsideTop(top)
        dao.replaceAll(coins.map{it.toEntity()})
        return coins
    }

    // Избранная монета может выпасть из топ-50. Кэш пересоздаётся целиком, и без неё она пропала бы
    // из избранного, а детали отвечали бы «Монета не найдена». Поэтому недостающие id просим отдельно.
    private suspend fun loadFavoritesOutsideTop(top: List<Coin>): List<Coin> {
        val missing = favorites.observeFavorites().first() - top.map { it.id }.toSet()
        if (missing.isEmpty()) return emptyList()
        return try {
            api.getCoins(ids = missing.joinToString(",")).map { it.toCoin() }
        } catch (e: IOException) {
            cachedCoins(missing)
        } catch (e: HttpException) {
            // Основной список уже загружен: из-за дополнительного запроса (например, 429) его не выбрасываем
            cachedCoins(missing)
        }
    }

    private suspend fun cachedCoins(ids: Set<String>): List<Coin> {
        return ids.mapNotNull { dao.getCoinById(it)?.toCoin() }
    }

    override suspend fun getCoins(): List<Coin> {
        return try{
            mapErrors { fetchAndCache() }
        } catch (e: DataException){
            loadFromRoom(e)
        }
    }

    // В отличие от getCoins не подменяет сетевую ошибку кэшем: фоновой синхронизации важно знать, что не вышло
    override suspend fun refreshCoins() {
        mapErrors { fetchAndCache() }
    }

    override suspend fun getCoin(id: String): Coin? {
        return dao.getCoinById(id)?.toCoin()
    }

    // История цен нужна только пока открыт экран, поэтому в Room её не кладём: без сети графика просто не будет
    override suspend fun getPriceHistory(id: String, period: ChartPeriod): List<PricePoint> {
        return mapErrors { api.getMarketChart(id = id, days = period.days).toPricePoints() }
    }
}
