package com.example.cryptotracker.domain.repository

import com.example.cryptotracker.domain.model.ChartPeriod
import com.example.cryptotracker.domain.model.Coin
import com.example.cryptotracker.domain.model.PricePoint
import kotlinx.coroutines.flow.Flow

interface CoinRepository{
    // Единственный источник данных для экранов: то, что лежит в кэше. Обновляется само после refreshCoins
    fun observeCoins(): Flow<List<Coin>>
    fun observeCoin(id: String): Flow<Coin?>
    // Сеть → кэш. Не подменяет ошибку кэшем: решает вызывающий (экран покажет сохранённые данные, воркер повторит позже)
    suspend fun refreshCoins()
    suspend fun getPriceHistory(id: String, period: ChartPeriod): List<PricePoint>
}
