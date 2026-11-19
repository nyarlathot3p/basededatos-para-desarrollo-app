package com.example.basededatos.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.basededatos.data.SupabaseClient
import com.google.gson.JsonElement
import kotlinx.coroutines.launch

// Modelo para representar una fila dinámica como un mapa de pares clave-valor
data class TableRow(val fields: Map<String, String>)

class MainViewModel : ViewModel() {

    // Lista de tablas detectadas en Supabase
    var tables by mutableStateOf<List<String>>(emptyList())
        private set

    // Tabla actualmente seleccionada
    var selectedTable by mutableStateOf<String?>(null)
        private set

    // Registros de la tabla seleccionada
    var tableRows by mutableStateOf<List<TableRow>>(emptyList())
        private set

    // Lista de nombres de columnas
    var columns by mutableStateOf<List<String>>(emptyList())
        private set

    // Estados de carga y error
    var isLoadingTables by mutableStateOf(false)
        private set

    var isLoadingData by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        fetchTables()
    }

    // Descubre las tablas desde la especificación OpenAPI de Supabase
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

    // Carga el contenido de la tabla seleccionada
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

    // Agregar una tabla manualmente si se desea explorar otra tabla
    fun addCustomTable(tableName: String) {
        val trimmed = tableName.trim()
        if (trimmed.isNotEmpty() && !tables.contains(trimmed)) {
            tables = (tables + trimmed).sorted()
        }
    }
}
