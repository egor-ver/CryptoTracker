package com.example.cryptotracker.data.local.mapper

import com.example.cryptotracker.data.local.db.CoinEntity
import com.example.cryptotracker.domain.model.Coin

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
