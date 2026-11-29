package com.example.museo_de_los_museos_app.remote

import com.example.museo_de_los_museos_app.BuildConfig
import com.example.museo_de_los_museos_app.repository.SessionManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los servicios Retrofit de la app. Hay cuatro orígenes de datos remotos:
 *  - ms-museos    (microservicio propio, Spring Boot, puerto 8081)
 *  - ms-pedidos   (microservicio propio, Spring Boot, puerto 8082)
 *  - ms-productos (microservicio propio, Spring Boot, puerto 8083)
 *  - API externa del Art Institute of Chicago (pública, de terceros)
 * Las URL vienen de BuildConfig (app/build.gradle.kts).
 */
object ClienteHttp {

    /** Tiempo corto: si el microservicio no está encendido, la app usa sus datos guardados sin quedarse esperando. */
    private const val TIEMPO_ESPERA_SEGUNDOS = 6L

    private val cliente: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS)
            .readTimeout(TIEMPO_ESPERA_SEGUNDOS, TimeUnit.SECONDS)
            // Muestra cada petición y respuesta en Logcat (filtro "okhttp"): útil para ver el consumo en tiempo real
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
            })
            .build()
    }

    /**
     * Mismo cliente + el token JWT en la cabecera Authorization de cada petición.
     * Solo se usa con nuestros microservicios: el token nunca se envía a la API externa.
     */
    private val clienteConToken: OkHttpClient by lazy {
        cliente.newBuilder()
            .addInterceptor { cadena ->
                val token = SessionManager.token
                val peticion = if (token == null) cadena.request()
                else cadena.request().newBuilder().header("Authorization", "Bearer $token").build()
                cadena.proceed(peticion)
            }
            .build()
    }

    private fun retrofit(urlBase: String, conToken: Boolean = true): Retrofit = Retrofit.Builder()
        .baseUrl(urlBase)
        .client(if (conToken) clienteConToken else cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val museos: MuseosApi by lazy { retrofit(BuildConfig.URL_MS_MUSEOS).create(MuseosApi::class.java) }
    val pedidos: PedidosApi by lazy { retrofit(BuildConfig.URL_MS_PEDIDOS).create(PedidosApi::class.java) }
    val productos: ProductosApi by lazy { retrofit(BuildConfig.URL_MS_PRODUCTOS).create(ProductosApi::class.java) }
    val obrasArte: ObrasArteApi by lazy { retrofit(BuildConfig.URL_API_OBRAS, conToken = false).create(ObrasArteApi::class.java) }
    val auth: AuthApi by lazy { retrofit(BuildConfig.URL_MS_USUARIOS).create(AuthApi::class.java) }
}
