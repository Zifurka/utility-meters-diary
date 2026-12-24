package ru.zifurka.metersdiary.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Проверка сетевого клиента ЭнергоЦены на MockWebServer (Retrofit + Gson). */
class TariffApiTest {

    private fun createService(server: MockWebServer): EnergoCenaService {
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        return retrofit.create(EnergoCenaService::class.java)
    }

    @Test
    fun loadsRegionsAndParsesElectricityPrices() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "api_version": "v1",
                      "date_checked": "2026-12-24",
                      "items": [
                        {"id": 50, "name": "Московская область", "slug": "moskovskaya-oblast"},
                        {"id": 32, "name": "Брянская область", "slug": "bryanskaya-oblast"}
                      ]
                    }
                    """.trimIndent(),
                ),
            )
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "api_version": "v1",
                      "year": 2026,
                      "region": {"id": 50, "name": "Московская область", "slug": "moskovskaya-oblast"},
                      "vat_included": false,
                      "currency": "RUB",
                      "items": [
                        {
                          "id": "ep:50:2026-11:1:price",
                          "month": "2026-11",
                          "supplier": "АО \"Мосэнергосбыт\"",
                          "price_zone": "price",
                          "energy_rub_mwh": 2583.83,
                          "capacity_rub_mw_month": 1320904.86
                        },
                        {
                          "id": "ep:50:2026-11:2:price",
                          "month": "2026-11",
                          "supplier": "ООО \"РУСЭНЕРГОСБЫТ\"",
                          "price_zone": "price",
                          "energy_rub_mwh": 2640.02,
                          "capacity_rub_mw_month": 1321065.52
                        }
                      ]
                    }
                    """.trimIndent(),
                ),
            )
            server.start()
            val repository = EnergoCenaRepository(createService(server))

            val regions = repository.getRegions()
            assertEquals(2, regions.size)
            assertEquals("Московская область", regions.first().name)
            assertEquals(50, regions.first().id)

            val prices = repository.getElectricityPrices(regionId = 50, year = 2026)
            assertTrue(prices.vatIncluded == false)
            assertEquals(2, prices.items.size)
            assertEquals("2026-11", prices.items.first().month)
            assertEquals("АО \"Мосэнергосбыт\"", prices.items.first().supplier)
            assertEquals(2.58383, prices.items.first().rubPerKwh!!, 1e-9)
            assertEquals(2583.83, prices.items.first().energyRubPerMwh!!, 1e-9)

            assertEquals("/api/v1/regions.json", server.takeRequest().path)
            assertEquals("/api/v1/electricity-prices/50/2026.json", server.takeRequest().path)
        }
    }

    @Test
    fun repositoryThrowsOnHttpError() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(500).setBody("Internal error"))
            server.start()
            val repository = EnergoCenaRepository(createService(server))

            val result = runCatching { repository.getElectricityPrices(50, 2026) }
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is HttpException)
        }
    }

    @Test
    fun repositoryFiltersInvalidRegionsAndMissingValues() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"items":[{"id":0,"name":""},{"id":77,"name":"г. Москва"}]}""",
                ),
            )
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"year":2026,"items":[{"month":"2026-11","supplier":"A","energy_rub_mwh":null},{"month":"2026-11","supplier":"B","energy_rub_mwh":1000.0}]}""",
                ),
            )
            server.start()
            val repository = EnergoCenaRepository(createService(server))

            val regions = repository.getRegions()
            assertEquals(listOf(77), regions.map { it.id })

            val response = repository.getElectricityPrices(77, 2026)
            val pricesWithValue = response.items.filter { it.energyRubPerMwh != null }
            assertEquals(1, pricesWithValue.size)
            assertEquals(1.0, pricesWithValue.single().rubPerKwh!!, 1e-9)
        }
    }
}
