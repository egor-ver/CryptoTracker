package io.github.egorver.cryptotracker

import android.app.Application
import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import io.github.egorver.cryptotracker.data.sync.CoinSyncScheduler
import dagger.hilt.android.HiltAndroidApp
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class CryptoApp: Application(), Configuration.Provider, SingletonImageLoader.Factory {

    // Фабрика, которая умеет создавать воркеры с зависимостями из Hilt (WorkManager сам так не умеет)
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var okHttpClient: OkHttpClient

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    // Иконки монет грузятся тем же клиентом, что и API
    override fun newImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient })) }
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        CoinSyncScheduler.schedule(this)
    }
}
