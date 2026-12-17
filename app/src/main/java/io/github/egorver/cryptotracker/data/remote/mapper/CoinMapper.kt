package io.github.egorver.cryptotracker.data.remote.mapper

import io.github.egorver.cryptotracker.data.remote.dto.CoinDto
import io.github.egorver.cryptotracker.domain.model.Coin

fun CoinDto.toCoin(): Coin{
    return Coin(
        id = id,
        name = name,
        imageUrl = image,
        price = currentPrice,
        priceChange = priceChangePercentage24h ?: 0.0,
        symbol = symbol
    )
}