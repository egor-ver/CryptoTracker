package io.github.egorver.cryptotracker.ui.coinlist

import io.github.egorver.cryptotracker.domain.error.DataException
import io.github.egorver.cryptotracker.testutil.FakeFavoritesRepository
import io.github.egorver.cryptotracker.testutil.FakeRepository
import io.github.egorver.cryptotracker.testutil.MainDispatcherRule
import io.github.egorver.cryptotracker.ui.common.LoadError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CoinListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // uiState и производные считаются, только пока на них кто-то подписан (WhileSubscribed), как это делает экран
    private fun TestScope.createViewModel(
        repository: FakeRepository = FakeRepository(),
        favorites: FakeFavoritesRepository = FakeFavoritesRepository()
    ): CoinListViewModel {
        val viewModel = CoinListViewModel(repository, favorites)
        backgroundScope.launch { viewModel.uiState.collect {} }
        backgroundScope.launch { viewModel.filteredCoins.collect {} }
        backgroundScope.launch { viewModel.favoriteCoins.collect {} }
        return viewModel
    }

    @Test
    fun `uiState становится Success `() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertTrue(state is CoinListUiState.Success)
        assertEquals(2, (state as CoinListUiState.Success).coins.size)
        assertEquals(false, state.isRefreshing)
        assertEquals(null, state.refreshError)
    }
    @Test
    fun `пока кэш пуст и идёт загрузка, показывается Loading`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel()

        assertEquals(CoinListUiState.Loading, viewModel.uiState.value)
    }
    @Test
    fun `uiState ошибка сети при DataException Network`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel(FakeRepository(DataException.Network()))
        advanceUntilIdle()
        assertEquals(CoinListUiState.Error(LoadError.NETWORK), viewModel.uiState.value)
    }
    @Test
    fun `uiState ошибка сервера при DataException Server`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel(FakeRepository(DataException.Server()))
        advanceUntilIdle()
        assertEquals(CoinListUiState.Error(LoadError.SERVER), viewModel.uiState.value)
    }
    @Test
    fun `лимит запросов показывается отдельной ошибкой`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel(FakeRepository(DataException.RateLimited()))
        advanceUntilIdle()
        assertEquals(CoinListUiState.Error(LoadError.RATE_LIMITED), viewModel.uiState.value)
    }
    @Test
    fun `без сети при непустом кэше остаётся список и пометка об ошибке обновления`() = runTest(mainDispatcherRule.testDispatcher){
        val repository = FakeRepository(DataException.Network(), cached = FakeRepository.sampleCoins)
        val viewModel = createViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value

        assertEquals(CoinListUiState.Success(FakeRepository.sampleCoins, isRefreshing = false, refreshError = LoadError.NETWORK), state)
    }
    @Test
    fun `повторить после ошибки загружает список`() = runTest(mainDispatcherRule.testDispatcher){
        val repository = FakeRepository(DataException.Network())
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        assertEquals(CoinListUiState.Error(LoadError.NETWORK), viewModel.uiState.value)

        repository.refreshError = null
        viewModel.refresh()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is CoinListUiState.Success)
    }
    @Test
    fun `успешное обновление снимает пометку об ошибке`() = runTest(mainDispatcherRule.testDispatcher){
        val repository = FakeRepository(DataException.Network(), cached = FakeRepository.sampleCoins)
        val viewModel = createViewModel(repository)
        advanceUntilIdle()

        repository.refreshError = null
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(null, (viewModel.uiState.value as CoinListUiState.Success).refreshError)
    }
    @Test
    fun `новые данные в кэше сразу попадают в список без обновления`() = runTest(mainDispatcherRule.testDispatcher){
        val repository = FakeRepository()
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        val updated = FakeRepository.sampleCoins.map { it.copy(price = 1.0) }

        // Так появляются цены, которые обновил фоновый воркер
        repository.cache.value = updated
        advanceUntilIdle()

        assertEquals(updated, (viewModel.uiState.value as CoinListUiState.Success).coins)
        assertEquals(1, repository.refreshCount)
    }
    @Test
    fun `в избранном только отмеченные монеты`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.editFavorite("id_2")
        advanceUntilIdle()

        assertEquals(listOf("id_2"), viewModel.favoriteCoins.value.map { it.id })
    }
    @Test
    fun `после refresh репозиторий вызван дважды`() = runTest(mainDispatcherRule.testDispatcher){
        val repository = FakeRepository()
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(2, repository.refreshCount)
    }
    @Test
    fun `поиск ищет по названию без учёта регистра`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onQueryChanged("bit")
        advanceUntilIdle()

        assertEquals(listOf("id_1"), viewModel.filteredCoins.value.map { it.id })
    }
    @Test
    fun `поиск ищет по тикеру`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onQueryChanged("eth")
        advanceUntilIdle()

        assertEquals(listOf("id_2"), viewModel.filteredCoins.value.map { it.id })
    }
    @Test
    fun `пустой запрос показывает все монеты, а несуществующий ни одной`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(2, viewModel.filteredCoins.value.size)

        viewModel.onQueryChanged("zzz")
        advanceUntilIdle()

        assertTrue(viewModel.filteredCoins.value.isEmpty())
    }
    @Test
    fun `второй вызов editFavorite убирает монету из избранного`() = runTest(mainDispatcherRule.testDispatcher){
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.editFavorite("id_1")
        advanceUntilIdle()
        viewModel.editFavorite("id_1")
        advanceUntilIdle()

        assertTrue(viewModel.favoriteCoins.value.isEmpty())
    }
    @Test
    fun `refresh во время обновления не запускает второе`() = runTest(mainDispatcherRule.testDispatcher){
        val repository = FakeRepository()
        val viewModel = createViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(1, repository.refreshCount)
    }
}
