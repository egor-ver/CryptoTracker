package io.github.egorver.cryptotracker.di

import io.github.egorver.cryptotracker.data.local.datastore.FavoritesDataStore
import io.github.egorver.cryptotracker.data.repository.CoinRepositoryImpl
import io.github.egorver.cryptotracker.domain.repository.CoinRepository
import io.github.egorver.cryptotracker.domain.repository.FavoritesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule{
    @Binds
    abstract fun bindRepository(impl: CoinRepositoryImpl): CoinRepository

    @Binds
    @Singleton
    abstract fun bindFavoritesDatastore(impl: FavoritesDataStore): FavoritesRepository
}
