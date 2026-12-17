package io.github.egorver.cryptotracker.testutil

import io.github.egorver.cryptotracker.data.local.db.CoinDao
import io.github.egorver.cryptotracker.data.local.db.CoinEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// Как настоящий Room: подписчики получают новый список после каждой записи
class FakeCoinDao: CoinDao {
    private val state = MutableStateFlow<List<CoinEntity>>(emptyList())
    var stored: List<CoinEntity>
        get() = state.value
        set(value) { state.value = value }

    override fun observeCoins(): Flow<List<CoinEntity>> {
        return state.map { list -> list.sortedBy { it.position } }
    }

    override fun observeCoin(id: String): Flow<CoinEntity?> {
        return state.map { list -> list.find { it.id == id } }
    }

    override suspend fun getCoinById(id: String): CoinEntity? {
        return stored.find { it.id == id }
    }

    override suspend fun insertAll(coins: List<CoinEntity>) {
        stored = stored + coins
    }

    override suspend fun clearAll() {
        stored = emptyList()
    }

    override suspend fun replaceAll(coins: List<CoinEntity>) {
        stored = coins
    }
}
