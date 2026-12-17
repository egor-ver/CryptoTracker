package io.github.egorver.cryptotracker.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CoinDao{
    @Query("SELECT * FROM coins ORDER BY position")
    fun observeCoins(): Flow<List<CoinEntity>>
    @Query("SELECT * FROM coins WHERE id = :id")
    fun observeCoin(id: String): Flow<CoinEntity?>
    @Query("SELECT * FROM coins WHERE id = :id")
    suspend fun getCoinById(id: String): CoinEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(coins: List<CoinEntity>)
    @Query("DELETE FROM coins")
    suspend fun clearAll()
    @Transaction
    suspend fun replaceAll(coins: List<CoinEntity>){
        clearAll()
        insertAll(coins)
    }
}
