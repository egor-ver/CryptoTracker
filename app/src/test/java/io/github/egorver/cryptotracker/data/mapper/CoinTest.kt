package io.github.egorver.cryptotracker.data.mapper

import io.github.egorver.cryptotracker.data.local.mapper.toCoin
import io.github.egorver.cryptotracker.data.remote.dto.CoinDto
import io.github.egorver.cryptotracker.data.remote.mapper.toCoin
import org.junit.Test
import kotlin.test.assertEquals

class CoinTest {
    @Test
    fun `test CoinMapper`(){
        val dto = CoinDto(
            id = "id_1",
            currentPrice = 50000.0,
            image = "image_url",
            name = "Bitcoin",
            priceChangePercentage24h = 2.2,
            symbol = "BTC"
        )
        val coin = dto.toCoin()
        assertEquals("id_1", coin.id)
        assertEquals(50000.0, coin.price)
        assertEquals("image_url", coin.imageUrl)
        assertEquals("Bitcoin", coin.name)
        assertEquals(2.2, coin.priceChange, 0.0)
        assertEquals("BTC", coin.symbol)
    }
}
