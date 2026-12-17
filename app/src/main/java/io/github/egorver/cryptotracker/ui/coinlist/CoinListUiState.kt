package io.github.egorver.cryptotracker.ui.coinlist

import io.github.egorver.cryptotracker.domain.model.Coin
import io.github.egorver.cryptotracker.ui.common.LoadError

sealed interface CoinListUiState{
    object Loading: CoinListUiState
    // refreshError: обновить не вышло, но в кэше есть монеты, поэтому список остаётся и сверху пишем про устаревшие данные
    data class Success(
        val coins: List<Coin>,
        val isRefreshing: Boolean = false,
        val refreshError: LoadError? = null
    ): CoinListUiState
    // Ошибка на весь экран только когда показать нечего: кэш пуст и сеть не ответила
    data class Error(val error: LoadError): CoinListUiState
}
