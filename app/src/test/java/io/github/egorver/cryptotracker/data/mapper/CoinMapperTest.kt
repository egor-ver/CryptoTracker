package io.github.egorver.cryptotracker.data.mapper

import io.github.egorver.cryptotracker.data.local.db.CoinEntity
import io.github.egorver.cryptotracker.data.local.mapper.toCoin
import io.github.egorver.cryptotracker.data.local.mapper.toEntity
import io.github.egorver.cryptotracker.data.remote.dto.CoinDto
import io.github.egorver.cryptotracker.data.remote.mapper.toCoin
import io.github.egorver.cryptotracker.domain.model.Coin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoinMapperTest {
    private val dto = CoinDto(
        currentPrice = 80.000,
        id = "btc",
        image = "imageLink",
        name = "Bitcoin",
        priceChangePercentage24h = 1.1,
        symbol = "BTC"
    )
    private val expectedCoin = Coin(
        price = 80.000,
        id = "btc",
        imageUrl = "imageLink",
        name = "Bitcoin",
        priceChange = 1.1,
        symbol = "BTC"
    )
    @Test
    fun `все поля переносятся из dto в domain `(){
        val coin  = dto.toCoin()
        assertEquals(expectedCoin, coin)
    }
    @Test
    fun `когда текущая цена null цена остаётся null`(){
        val changedDto = dto.copy(currentPrice = null)
        assertNull(changedDto.toCoin().price)
    }
    @Test
    fun `когда изменение цены за 24ч null маппер возвращает 0`(){
        val changedDto = dto.copy(priceChangePercentage24h = null)
        assertEquals(0.0, changedDto.toCoin().priceChange, 0.0001)
    }
    @Test
    fun `маппер переносит все поля при превращении в entity`(){
        val expectedEntity = CoinEntity(
            id = "btc", symbol = "BTC", name = "Bitcoin",
            imageUrl = "imageLink", price = 80.0, priceChange = 1.1, position = 3
        )
        assertEquals(expectedEntity, expectedCoin.toEntity(position = 3))
    }
    @Test
    fun `круговой проход 2 мапперами возвращает те же поля`(){
        assertEquals(expectedCoin, expectedCoin.toEntity(position = 0).toCoin())
    }

}