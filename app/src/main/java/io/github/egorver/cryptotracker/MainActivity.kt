package io.github.egorver.cryptotracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.egorver.cryptotracker.ui.coinlist.CoinListScreen
import io.github.egorver.cryptotracker.ui.coinlist.CoinListViewModel
import io.github.egorver.cryptotracker.ui.detail.CoinDetailScreen
import io.github.egorver.cryptotracker.ui.detail.CoinDetailViewModel
import io.github.egorver.cryptotracker.ui.favorites.FavoritesScreen
import io.github.egorver.cryptotracker.ui.theme.CryptoTrackerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: CoinListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CryptoTrackerTheme {
                val navController = rememberNavController()
                NavHost(navController, "list") {
                    composable("list"){
                        val state by viewModel.uiState.collectAsStateWithLifecycle()
                        val coins by viewModel.filteredCoins.collectAsStateWithLifecycle()
                        val favorites by viewModel.favorites.collectAsStateWithLifecycle()
                        val query by viewModel.searchState.collectAsStateWithLifecycle()
                        CoinListScreen(
                            state = state,
                            coins = coins,
                            favorites = favorites,
                            query = query,
                            onQueryChange = viewModel::onQueryChanged,
                            onCoinClick = {coin ->
                                navController.navigate("detail/${coin.id}")
                            },
                            onToggleFavorite = {coin -> viewModel.editFavorite(coin.id)},
                            onRetry = viewModel::refresh,
                            onRefresh = viewModel::refresh,
                            onFavoritesClick = {navController.navigate("favorites")}
                        )
                    }
                    composable(
                        "detail/{coinId}",
                        listOf(navArgument("coinId"){
                            type = NavType.StringType
                        })

                    ){
                        val detailViewModel: CoinDetailViewModel = hiltViewModel()
                        val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
                        val chartState by detailViewModel.chartState.collectAsStateWithLifecycle()
                        val period by detailViewModel.period.collectAsStateWithLifecycle()
                        CoinDetailScreen(
                            state = detailState,
                            chartState = chartState,
                            period = period,
                            onPeriodSelected = detailViewModel::onPeriodSelected,
                            onChartRetry = detailViewModel::retryChart,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    composable("favorites"){
                        val state by viewModel.uiState.collectAsStateWithLifecycle()
                        val favorites by viewModel.favoriteCoins.collectAsStateWithLifecycle()
                        FavoritesScreen(
                            state = state,
                            favorites = favorites,
                            onBackClick = {navController.popBackStack()},
                            onCoinClick = {coin -> navController.navigate("detail/${coin.id}")},
                            onToggleFavorite = {coin -> viewModel.editFavorite(coin.id)},
                            onRetry = viewModel::refresh
                        )
                    }
                }

            }
        }
    }
}

