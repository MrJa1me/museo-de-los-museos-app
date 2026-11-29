package com.example.museo_de_los_museos_app.remote

import com.example.museo_de_los_museos_app.remote.dto.AuthRespuestaDto
import com.example.museo_de_los_museos_app.remote.dto.LoginDto
import com.example.museo_de_los_museos_app.remote.dto.RegistroDto
import com.example.museo_de_los_museos_app.remote.dto.UsuarioDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Endpoints de ms-usuarios (AuthController en Spring Boot). */
interface AuthApi {

    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginDto): AuthRespuestaDto

    @POST("api/auth/registro")
    suspend fun registrar(@Body datos: RegistroDto): AuthRespuestaDto

    @GET("api/auth/yo")
    suspend fun yo(): UsuarioDto
}
