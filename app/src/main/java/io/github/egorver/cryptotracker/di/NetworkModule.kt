package io.github.egorver.cryptotracker.di

import io.github.egorver.cryptotracker.data.remote.CoinApi
import io.github.egorver.cryptotracker.data.remote.apiJson
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule{
    // Один клиент на API и на картинки (Coil берёт его в CryptoApp): общие пул соединений и таймауты
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideCoinApi(client: OkHttpClient): CoinApi{
        val baseUrl = "https://api.coingecko.com/api/v3/"
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CoinApi::class.java)
    }
}
