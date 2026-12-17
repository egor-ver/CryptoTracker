package io.github.egorver.cryptotracker.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.egorver.cryptotracker.domain.error.DataException
import io.github.egorver.cryptotracker.domain.model.ChartPeriod
import io.github.egorver.cryptotracker.domain.model.PricePoint
import io.github.egorver.cryptotracker.domain.repository.CoinRepository
import io.github.egorver.cryptotracker.ui.common.LoadError
import io.github.egorver.cryptotracker.ui.common.toLoadError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CoinDetailViewModel @Inject constructor(
    private val repository: CoinRepository,
    savedStateHandle: SavedStateHandle
): ViewModel() {
    val coinId = savedStateHandle.get<String>("coinId")
    // Монета берётся из кэша подпиской: если список обновился (в том числе воркером), цена на экране обновится сама
    val uiState: StateFlow<CoinDetailUiState> = if (coinId == null) {
        MutableStateFlow(CoinDetailUiState.Error(LoadError.NOT_FOUND))
    } else {
        repository.observeCoin(coinId)
            .map { coin ->
                if (coin != null) CoinDetailUiState.Success(coin) else CoinDetailUiState.Error(LoadError.NOT_FOUND)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CoinDetailUiState.Loading)
    }

    private val _period = MutableStateFlow(ChartPeriod.WEEK)
    val period = _period.asStateFlow()
    private val _chartState = MutableStateFlow<PriceChartUiState>(PriceChartUiState.Loading)
    val chartState = _chartState.asStateFlow()

    // Уже загруженные периоды: переключение туда-обратно не бьёт по API (у бесплатного CoinGecko жёсткий лимит запросов)
    private val loadedPeriods = mutableMapOf<ChartPeriod, List<PricePoint>>()
    private var chartJob: Job? = null

    private fun loadChart(){
        val id = coinId ?: return
        val period = _period.value
        // Быстрый клик по периодам: прошлый запрос больше не нужен, иначе он может перезаписать свежий
        chartJob?.cancel()
        loadedPeriods[period]?.let {
            _chartState.value = PriceChartUiState.Success(it)
            return
        }
        _chartState.value = PriceChartUiState.Loading
        chartJob = viewModelScope.launch {
            try {
                val points = repository.getPriceHistory(id, period)
                if (points.size < 2) {
                    _chartState.value = PriceChartUiState.Error(LoadError.NO_DATA)
                } else {
                    loadedPeriods[period] = points
                    _chartState.value = PriceChartUiState.Success(points)
                }
            } catch (e: DataException) {
                _chartState.value = PriceChartUiState.Error(e.toLoadError())
            }
        }
    }

    fun onPeriodSelected(period: ChartPeriod){
        _period.value = period
        loadChart()
    }

    fun retryChart(){
        loadChart()
    }

    init{
        loadChart()
    }
}
