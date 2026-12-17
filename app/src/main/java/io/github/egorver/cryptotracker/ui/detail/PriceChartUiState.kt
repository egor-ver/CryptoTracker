package io.github.egorver.cryptotracker.ui.detail

import io.github.egorver.cryptotracker.domain.model.PricePoint
import io.github.egorver.cryptotracker.ui.common.LoadError

// Отдельно от CoinDetailUiState: если график не загрузился, карточка монеты всё равно остаётся на экране.
sealed interface PriceChartUiState {
    data class Success(val points: List<PricePoint>) : PriceChartUiState
    data class Error(val error: LoadError) : PriceChartUiState
    object Loading : PriceChartUiState
}
