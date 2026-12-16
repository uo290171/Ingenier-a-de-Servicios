package es.uniovi.amigos

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

// en el json de la api las coordenadas vienen como cadenas ("lati", "longi")
data class Amigo(
    val id: Int,
    val name: String,
    val lati: String,
    val longi: String
)
data class DeviceTokenPayload(
    val device: String
)
data class LocationPayload(
    val lati: String,
    val longi: String
)

interface AmigosApiService {
    @GET("api/amigos")
    suspend fun getAmigos(): Response<List<Amigo>>

    @PUT("api/amigo/{id}")
    suspend fun updateAmigoPosition(
        @Path("id") amigoId: Int,
        @Body payload: LocationPayload
    ): Response<Amigo>

    @PUT("api/amigo/{id}")
    suspend fun updateAmigoDeviceToken(
        @Path("id") amigoId: Int,
        @Body payload: DeviceTokenPayload
    ): Response<Amigo>

    @GET("api/amigo/byName/{name}")
    suspend fun getAmigoByName(
        @Path("name") name: String
    ): Response<Amigo>
}

object RetrofitClient {
    // cambiar por la url que da ngrok (tiene que acabar en /)
    private const val BASE_URL = "https://footman-suspense-street.ngrok-free.dev/"

    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val api: AmigosApiService by lazy {
        retrofit.create(AmigosApiService::class.java)
    }
}
