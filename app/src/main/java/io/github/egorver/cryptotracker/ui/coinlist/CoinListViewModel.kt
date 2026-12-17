package io.github.egorver.cryptotracker.ui.coinlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.egorver.cryptotracker.domain.error.DataException
import io.github.egorver.cryptotracker.domain.model.Coin
import io.github.egorver.cryptotracker.domain.repository.CoinRepository
import io.github.egorver.cryptotracker.domain.repository.FavoritesRepository
import io.github.egorver.cryptotracker.ui.common.LoadError
import io.github.egorver.cryptotracker.ui.common.toLoadError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CoinListViewModel @Inject constructor(
    private val repository: CoinRepository,
    private val favoritesRepository: FavoritesRepository
): ViewModel(){

    // Экран показывает то, что лежит в кэше. Загрузка из сети только обновляет кэш, а состояние обновления
    // (идёт ли оно и чем кончилось) живёт отдельно и добавляется к списку.
    private val isRefreshing = MutableStateFlow(false)
    private val refreshError = MutableStateFlow<LoadError?>(null)

    val uiState: StateFlow<CoinListUiState> = combine(
        repository.observeCoins(), isRefreshing, refreshError
    ){ coins, refreshing, error ->
        when {
            coins.isNotEmpty() -> CoinListUiState.Success(coins, refreshing, error)
            error != null && !refreshing -> CoinListUiState.Error(error)
            else -> CoinListUiState.Loading
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CoinListUiState.Loading
    )

    private val _searchState = MutableStateFlow("")
    val searchState = _searchState.asStateFlow()
    val filteredCoins: StateFlow<List<Coin>> = uiState.combine(_searchState){ ui, search ->
        if(ui is CoinListUiState.Success){
            ui.coins.filter {
                it.name.contains(search, ignoreCase = true) || it.symbol.contains(search, ignoreCase = true)
            }
        }
        else{
            emptyList()
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    fun onQueryChanged(query: String){
        _searchState.value = query
    }

    private var refreshJob: Job? = null

    // Одна кнопка на всё: первая загрузка, «Повторить» и pull-to-refresh.
    // Повторный вызов во время обновления не запускает второе.
    fun refresh(){
        if(refreshJob?.isActive == true) return
        refreshError.value = null
        isRefreshing.value = true
        refreshJob = viewModelScope.launch {
            try {
                repository.refreshCoins()
            } catch (e: DataException) {
                refreshError.value = e.toLoadError()
            } finally {
                isRefreshing.value = false
            }
        }
    }

    val favorites: StateFlow<Set<String>> = favoritesRepository.observeFavorites()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptySet()
        )
    fun editFavorite(id: String){
        viewModelScope.launch {
            favoritesRepository.editFavorites(id)
        }
    }
    val favoriteCoins: StateFlow<List<Coin>> = uiState.combine(favorites){ uiState, favorite ->
        if(uiState is CoinListUiState.Success){
            uiState.coins.filter { it.id in favorite }
        }
        else emptyList()
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )
    init{
        refresh()
    }
}
