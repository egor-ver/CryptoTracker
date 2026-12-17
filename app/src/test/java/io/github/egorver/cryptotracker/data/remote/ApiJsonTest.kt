package io.github.egorver.cryptotracker.data.remote

import io.github.egorver.cryptotracker.data.remote.dto.CoinDto
import io.github.egorver.cryptotracker.data.remote.dto.MarketChartDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Настоящий JSON в формате CoinGecko: проверяем именно разбор, а не мапперы на готовых объектах
class ApiJsonTest {
    @Test
    fun `список монет разбирается, лишние поля игнорируются`() {
        val json = """
            [{"id":"bitcoin","symbol":"btc","name":"Bitcoin","image":"https://img/btc.png",
              "current_price":65000.5,"market_cap":1,"price_change_percentage_24h":-1.25,
              "roi":null,"last_updated":"2026-12-16T10:00:00.000Z"}]
        """.trimIndent()

        val coin = apiJson.decodeFromString<List<CoinDto>>(json).single()

        assertEquals("bitcoin", coin.id)
        assertEquals(65000.5, coin.currentPrice!!, 0.0)
        assertEquals(-1.25, coin.priceChangePercentage24h!!, 0.0)
    }

    @Test
    fun `цена и изменение null не ломают разбор`() {
        val json = """[{"id":"x","symbol":"x","name":"X","image":"","current_price":null,"price_change_percentage_24h":null}]"""

        val coin = apiJson.decodeFromString<List<CoinDto>>(json).single()

        assertNull(coin.currentPrice)
        assertNull(coin.priceChangePercentage24h)
    }

    @Test
    fun `история цен разбирается как пары время и цена`() {
        val json = """{"prices":[[1700000000000,65000.5],[1700003600000,65100.0]],"market_caps":[[1,2]]}"""

        val chart = apiJson.decodeFromString<MarketChartDto>(json)

        assertEquals(2, chart.prices.size)
        assertEquals(1_700_000_000_000L, chart.prices[0][0].toLong())
        assertEquals(65100.0, chart.prices[1][1], 0.0)
    }
}
