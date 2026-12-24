package ru.zifurka.metersdiary.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

/** Ответ API ЭнергоЦены со списком регионов. */
data class RegionsResponse(
    @SerializedName("api_version") val apiVersion: String? = null,
    @SerializedName("date_checked") val dateChecked: String? = null,
    @SerializedName("items") val items: List<RegionDto> = emptyList(),
)

data class RegionDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("slug") val slug: String? = null,
)

/** Ответ API с ценами покупки электроэнергии по месяцам для региона и года. */
data class ElectricityPricesResponse(
    @SerializedName("api_version") val apiVersion: String? = null,
    @SerializedName("year") val year: Int? = null,
    @SerializedName("region") val region: RegionDto? = null,
    @SerializedName("vat_included") val vatIncluded: Boolean? = null,
    @SerializedName("currency") val currency: String? = null,
    @SerializedName("items") val items: List<ElectricityPriceDto> = emptyList(),
)

data class ElectricityPriceDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("month") val month: String? = null,
    @SerializedName("supplier") val supplier: String? = null,
    @SerializedName("price_zone") val priceZone: String? = null,
    @SerializedName("energy_rub_mwh") val energyRubPerMwh: Double? = null,
    @SerializedName("capacity_rub_mw_month") val capacityRubPerMwMonth: Double? = null,
) {
    /** Цена за 1 кВт·ч: API отдаёт рубли за МВт·ч. */
    val rubPerKwh: Double? get() = energyRubPerMwh?.let { it / 1000.0 }
}

/** Публичный API v1 сайта energocena.ru (данные АТС и региональных регуляторов). */
interface EnergoCenaService {

    @GET("api/v1/regions.json")
    suspend fun getRegions(): RegionsResponse

    @GET("api/v1/electricity-prices/{regionId}/{year}.json")
    suspend fun getElectricityPrices(
        @Path("regionId") regionId: Int,
        @Path("year") year: Int,
    ): ElectricityPricesResponse
}

/** Интерфейс источника сетевых тарифов — позволяет подменять его в тестах. */
interface TariffRemoteDataSource {
    suspend fun getRegions(): List<RegionDto>
    suspend fun getElectricityPrices(regionId: Int, year: Int): ElectricityPricesResponse
}

/** Реализация источника поверх публичного API ЭнергоЦены. */
class EnergoCenaRepository(
    private val service: EnergoCenaService,
) : TariffRemoteDataSource {

    override suspend fun getRegions(): List<RegionDto> =
        service.getRegions().items.filter { it.id > 0 && it.name.isNotBlank() }

    override suspend fun getElectricityPrices(regionId: Int, year: Int): ElectricityPricesResponse =
        service.getElectricityPrices(regionId, year)
}

/** Сборка Retrofit-клиента для публичного API. */
object TariffApiClient {

    private const val BASE_URL = "https://energocena.ru/"

    val service: EnergoCenaService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EnergoCenaService::class.java)
    }
}
