package io.github.egorver.cryptotracker.data.local.mapper

import io.github.egorver.cryptotracker.data.local.db.CoinEntity
import io.github.egorver.cryptotracker.domain.model.Coin

fun Coin.toEntity(position: Int): CoinEntity{
    return CoinEntity(
        id = this.id,
        imageUrl = this.imageUrl,
        name = this.name,
        price = this.price,
        priceChange = this.priceChange,
        symbol = this.symbol,
        position = position
    )
}

fun CoinEntity.toCoin(): Coin{
    return Coin(
        id = this.id,
        imageUrl = this.imageUrl,
        name = this.name,
        price = this.price,
        priceChange = this.priceChange,
        symbol = this.symbol
    )
}
