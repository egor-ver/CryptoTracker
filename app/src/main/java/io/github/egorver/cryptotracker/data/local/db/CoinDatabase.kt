package io.github.egorver.cryptotracker.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CoinEntity::class], version = 3)
abstract class CoinDatabase: RoomDatabase() {
    abstract fun coinDao(): CoinDao
}