package io.github.egorver.cryptotracker.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "coins")
data class CoinEntity (
    @PrimaryKey val id: String,
    val symbol: String,
    val name: String,
    val imageUrl: String,
    val price: Double?,
    val priceChange: Double,
    // Место в ответе API (порядок по капитализации): без него Room отдал бы монеты в произвольном порядке
    val position: Int = 0
)
