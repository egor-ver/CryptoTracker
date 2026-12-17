package io.github.egorver.cryptotracker.data.repository

import io.github.egorver.cryptotracker.data.local.db.CoinDao
import io.github.egorver.cryptotracker.data.local.mapper.toCoin
import io.github.egorver.cryptotracker.data.local.mapper.toEntity
import io.github.egorver.cryptotracker.data.remote.CoinApi
import io.github.egorver.cryptotracker.data.remote.mapper.toCoin
import io.github.egorver.cryptotracker.data.remote.mapper.toPricePoints
import io.github.egorver.cryptotracker.domain.error.DataException
import io.github.egorver.cryptotracker.domain.model.ChartPeriod
import io.github.egorver.cryptotracker.domain.model.Coin
import io.github.egorver.cryptotracker.domain.model.PricePoint
import io.github.egorver.cryptotracker.domain.repository.CoinRepository
import io.github.egorver.cryptotracker.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

    private suspend fun fetchAndCache() {
        val top = api.getCoins().map { it.toCoin() }
        val coins = top + loadFavoritesOutsideTop(top)
        dao.replaceAll(coins.mapIndexed { index, coin -> coin.toEntity(index) })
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

    override fun observeCoins(): Flow<List<Coin>> = dao.observeCoins().map { list -> list.map { it.toCoin() } }

    override fun observeCoin(id: String): Flow<Coin?> = dao.observeCoin(id).map { it?.toCoin() }

    override suspend fun refreshCoins() {
        mapErrors { fetchAndCache() }
    }

    // История цен нужна только пока открыт экран, поэтому в Room её не кладём: без сети графика просто не будет
    override suspend fun getPriceHistory(id: String, period: ChartPeriod): List<PricePoint> {
        return mapErrors { api.getMarketChart(id = id, days = period.days).toPricePoints() }
    }
}
