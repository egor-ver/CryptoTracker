package io.github.egorver.cryptotracker.ui.detail

import io.github.egorver.cryptotracker.domain.model.Coin
import io.github.egorver.cryptotracker.ui.common.LoadError

sealed interface CoinDetailUiState {
    data class Success(val coin: Coin): CoinDetailUiState
    data class Error(val error: LoadError) : CoinDetailUiState
    object Loading: CoinDetailUiState
}