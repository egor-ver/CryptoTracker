package io.github.egorver.cryptotracker.data.remote

import kotlinx.serialization.json.Json

// CoinGecko присылает намного больше полей, чем нам нужно, поэтому незнакомые ключи пропускаем, а не падаем
val apiJson = Json { ignoreUnknownKeys = true }
