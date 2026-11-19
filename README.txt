================================================================================
DOCUMENTACION DEL PROYECTO: EXPLORADOR DE BASE DE DATOS SUPABASE
================================================================================

Este proyecto es una aplicación Android desarrollada en Kotlin con Jetpack Compose
para la interfaz de usuario y Retrofit 2 / OkHttp para la comunicación en red con
la API REST de Supabase.

Permite descubrir las tablas disponibles en tu base de datos Supabase y explorar
dinámicamente todos los registros almacenados en cada una de ellas.

--------------------------------------------------------------------------------
ESTRUCTURA DEL CODIGO FUENTE
--------------------------------------------------------------------------------

app/src/main/java/com/example/basededatos/
│
├── MainActivity.kt                      # Punto de entrada de la app
├── data/
│   ├── SupabaseClient.kt                # Cliente OkHttp y Retrofit singleton
│   └── SupabaseApiService.kt            # Interfaz de endpoints HTTP de Retrofit
└── ui/
    ├── viewmodel/
    │   └── MainViewModel.kt             # Gestión de estado UI y corrutinas
    └── navigation/
        └── AppNavigation.kt             # Pantallas en Jetpack Compose y Navegación


--------------------------------------------------------------------------------
EXPLICACION DETALLADA DE CADA ARCHIVO Y CODIGO
--------------------------------------------------------------------------------

1. MainActivity.kt
Ubicación: app/src/main/java/com/example/basededatos/MainActivity.kt

Es la actividad principal y punto de inicio de la aplicación Android.

--------------------------------------------------
package com.example.basededatos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import com.example.basededatos.ui.navigation.AppNavigation
import com.example.basededatos.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    // Instancia el ViewModel vinculado al ciclo de vida de la actividad
    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Establece la interfaz de usuario declarativa con Jetpack Compose
        setContent {
            MaterialTheme {
                AppNavigation(viewModel = mainViewModel)
            }
        }
    }
}
--------------------------------------------------

* ComponentActivity(): Clase base para actividades modernas que utilizan Jetpack Compose.
* by viewModels(): Delegado de Kotlin que crea e inyecta la instancia de MainViewModel,
  conservando el estado ante rotaciones de pantalla.
* setContent { ... }: Reemplaza el tradicional XML por la jerarquía de componentes
  composables de Jetpack Compose.
* MaterialTheme { ... }: Aplica el tema de diseño Material Design 3 a toda la aplicación.


2. SupabaseClient.kt
Ubicación: app/src/main/java/com/example/basededatos/data/SupabaseClient.kt

Configura la conexión HTTP con la API REST de Supabase mediante Retrofit 2 y OkHttp.

--------------------------------------------------
package com.example.basededatos.data

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object SupabaseClient {
    // 1. URL base de la API REST del proyecto en Supabase
    private const val BASE_URL = "https://chdsocgqjmkmdumotiev.supabase.co/rest/v1/"

    // 2. Llave anónima (anon key) para autenticación en Supabase
    private const val ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."

    // 3. Interceptor HTTP para inyectar cabeceras requeridas por Supabase en cada petición
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val newRequest = originalRequest.newBuilder()
            .header("apikey", ANON_KEY)
            .header("Authorization", "Bearer $ANON_KEY")
            .header("Content-Type", "application/json")
            .build()
        chain.proceed(newRequest)
    }

    // 4. Cliente OkHttp con interceptor de autenticación y logger de peticiones
    private val client = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    // 5. Instancia diferida (lazy) del servicio Retrofit
    val apiService: SupabaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }
}
--------------------------------------------------

* object SupabaseClient: Define un objeto Singleton en Kotlin, asegurando una única
  instancia en toda la app.
* authInterceptor: Intercepta cada solicitud saliente para agregar automáticamente
  los encabezados apikey y Authorization: Bearer <ANON_KEY> exigidos por Supabase REST.
* HttpLoggingInterceptor: Muestra en el Logcat la información completa de las peticiones HTTP
  y respuestas (JSON, códigos de respuesta, cabeceras).
* by lazy: Inicializa Retrofit únicamente la primera vez que se accede a apiService,
  optimizando recursos.


3. SupabaseApiService.kt
Ubicación: app/src/main/java/com/example/basededatos/data/SupabaseApiService.kt

Define la interfaz con las anotaciones de Retrofit para realizar las peticiones a la API REST.

--------------------------------------------------
package com.example.basededatos.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

// Modelo fuertemente tipado para la tabla 'actuadores'
data class ActuadorModel(
    val id_actuador: Int,
    val id_cuartel: Int?,
    val nombre_actuador: String?,
    val tipo_actuador: String?,
    val estado_actual: String?
)

// Modelo fuertemente tipado para la tabla 'items'
data class ItemModel(
    val id: Int?,
    val title: String?,
    val description: String?
)

interface SupabaseApiService {

    // 1. Obtiene la especificación OpenAPI para descubrir las tablas del proyecto
    @GET("./")
    suspend fun getOpenApiSchema(
        @Header("Accept") accept: String = "application/openapi+json"
    ): JsonObject

    // 2. Consulta específica fuertemente tipada para la tabla 'actuadores'
    @GET("actuadores")
    suspend fun getActuadores(): List<ActuadorModel>

    // 3. Consulta específica fuertemente tipada para la tabla 'items'
    @GET("items")
    suspend fun getItems(): List<ItemModel>

    // 4. Consulta dinámica para cualquier tabla del proyecto devolviendo un arreglo JSON
    @GET("{tableName}")
    suspend fun getTableData(
        @Path("tableName") tableName: String,
        @Query("select") select: String = "*"
    ): JsonArray
}
--------------------------------------------------

* @GET("./"): Obtiene el esquema OpenAPI en JSON desde Supabase, permitiendo analizar
  automáticamente qué tablas existen.
* @GET("{tableName}"): Permite realizar consultas dinámicas pasándole el nombre de cualquier
  tabla en la variable @Path("tableName").
* suspend fun: Indica que son funciones de corrutina para ejecutarse de forma asíncrona
  sin bloquear el hilo principal (UI).


4. MainViewModel.kt
Ubicación: app/src/main/java/com/example/basededatos/ui/viewmodel/MainViewModel.kt

Gestiona la lógica de negocio, las peticiones asíncronas y los estados reactivos de la interfaz de usuario.

--------------------------------------------------
package com.example.basededatos.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.basededatos.data.SupabaseClient
import com.google.gson.JsonElement
import kotlinx.coroutines.launch

data class TableRow(val fields: Map<String, String>)

class MainViewModel : ViewModel() {

    var tables by mutableStateOf<List<String>>(emptyList())
        private set

    var selectedTable by mutableStateOf<String?>(null)
        private set

    var tableRows by mutableStateOf<List<TableRow>>(emptyList())
        private set

    var columns by mutableStateOf<List<String>>(emptyList())
        private set

    var isLoadingTables by mutableStateOf(false)
        private set

    var isLoadingData by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        fetchTables()
    }

    fun fetchTables() {
        viewModelScope.launch {
            isLoadingTables = true
            errorMessage = null
            try {
                val schema = SupabaseClient.apiService.getOpenApiSchema()
                val detectedTables = mutableSetOf<String>()

                if (schema.has("paths")) {
                    val pathsObj = schema.getAsJsonObject("paths")
                    for (path in pathsObj.keySet()) {
                        val tableName = path.removePrefix("/")
                        if (tableName.isNotEmpty() && !tableName.contains("/")) {
                            detectedTables.add(tableName)
                        }
                    }
                }

                if (schema.has("definitions")) {
                    val defsObj = schema.getAsJsonObject("definitions")
                    for (defName in defsObj.keySet()) {
                        if (!defName.startsWith("rpc/")) {
                            detectedTables.add(defName)
                        }
                    }
                }

                if (detectedTables.isEmpty()) {
                    detectedTables.add("actuadores")
                    detectedTables.add("items")
                }

                tables = detectedTables.sorted()
            } catch (e: Exception) {
                tables = listOf("actuadores", "items")
                errorMessage = "No se pudieron obtener las tablas automáticamente: ${e.localizedMessage}"
            } finally {
                isLoadingTables = false
            }
        }
    }

    fun fetchTableData(tableName: String) {
        selectedTable = tableName
        viewModelScope.launch {
            isLoadingData = true
            errorMessage = null
            tableRows = emptyList()
            columns = emptyList()

            try {
                val jsonArray = SupabaseClient.apiService.getTableData(tableName)
                val rows = mutableListOf<TableRow>()
                val colSet = mutableSetOf<String>()

                for (element in jsonArray) {
                    if (element.isJsonObject) {
                        val obj = element.asJsonObject
                        val map = mutableMapOf<String, String>()
                        for (entry in obj.entrySet()) {
                            colSet.add(entry.key)
                            map[entry.key] = parseJsonValue(entry.value)
                        }
                        rows.add(TableRow(map))
                    }
                }

                columns = colSet.toList()
                tableRows = rows
            } catch (e: Exception) {
                errorMessage = "Error al consultar la tabla '$tableName': ${e.localizedMessage}"
            } finally {
                isLoadingData = false
            }
        }
    }

    private fun parseJsonValue(element: JsonElement): String {
        return when {
            element.isJsonNull -> "null"
            element.isJsonPrimitive -> element.asJsonPrimitive.asString
            else -> element.toString()
        }
    }

    fun addCustomTable(tableName: String) {
        val trimmed = tableName.trim()
        if (trimmed.isNotEmpty() && !tables.contains(trimmed)) {
            tables = (tables + trimmed).sorted()
        }
    }
}
--------------------------------------------------

* mutableStateOf / by: Estados observables en Jetpack Compose. Cuando cambia el valor de un estado,
  los componentes composables se vuelven a dibujar automáticamente (recomposición).
* viewModelScope.launch: Ejecuta las llamadas asíncronas dentro del Scope del ViewModel,
  cancelándolas automáticamente si la pantalla se destruye.


5. AppNavigation.kt
Ubicación: app/src/main/java/com/example/basededatos/ui/navigation/AppNavigation.kt

Define la navegación entre pantallas y los componentes composables de la interfaz de usuario.

* NavHost / AppNavigation: Configura el grafo de navegación entre la pantalla de inicio
  ("table_list") y la pantalla de detalle ("table_detail/{tableName}").
* TableListScreen: Muestra la lista de tablas detectadas en Supabase con buscador, recarga
  y un cuadro de diálogo para consultar tablas por nombre.
* TableDetailScreen: Muestra las filas obtenidas en la tabla seleccionada en tarjetas
  desplegando los pares (Campo -> Valor).


6. AndroidManifest.xml
Ubicación: app/src/main/AndroidManifest.xml

Manifiesto de configuración de la aplicación Android.

* Declara el permiso fundamental: <uses-permission android:name="android.permission.INTERNET" />
* Registra MainActivity como actividad principal ejecutable (MAIN / LAUNCHER).


--------------------------------------------------------------------------------
RESUMEN DEL FLUJO DE EJECUCION
--------------------------------------------------------------------------------

1. La app se ejecuta lanzando MainActivity.
2. MainActivity inicializa MainViewModel y renderiza AppNavigation.
3. Al crearse MainViewModel, su bloque init llama a fetchTables(), el cual usa SupabaseClient
   y SupabaseApiService para solicitar el esquema OpenAPI a Supabase.
4. TableListScreen muestra las tablas encontradas (actuadores, items, etc.).
5. Al hacer clic en una tabla, se llama a fetchTableData(tableName), se navega a
   TableDetailScreen y se renderizan todas las filas obtenidas en tarjetas.
