package com.example.basededatos.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

// 1. Modelo específico para la tabla 'actuadores'
data class ActuadorModel(
    val id_actuador: Int,
    val id_cuartel: Int?,
    val nombre_actuador: String?,
    val tipo_actuador: String?,
    val estado_actual: String?
)

// 2. Modelo genérico por si necesitas consultar otras tablas básicas
data class ItemModel(
    val id: Int?,
    val title: String?,
    val description: String?
)

interface SupabaseApiService {

    // Obtiene la especificación OpenAPI de la raíz REST de Supabase para descubrir las tablas existentes
    @GET("./")
    suspend fun getOpenApiSchema(
        @Header("Accept") accept: String = "application/openapi+json"
    ): JsonObject

    // Consulta específica para la tabla 'actuadores'
    @GET("actuadores")
    suspend fun getActuadores(): List<ActuadorModel>

    // Consulta específica para la tabla 'items'
    @GET("items")
    suspend fun getItems(): List<ItemModel>

    // Consulta cualquier tabla dinámicamente devolviendo un JsonArray
    @GET("{tableName}")
    suspend fun getTableData(
        @Path("tableName") tableName: String,
        @Query("select") select: String = "*"
    ): JsonArray
}
