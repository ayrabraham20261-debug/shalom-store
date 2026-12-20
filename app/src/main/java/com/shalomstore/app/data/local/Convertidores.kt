package com.shalomstore.app.data.local

import androidx.room.TypeConverter
import com.shalomstore.app.core.modelo.Permiso

/** Convierte tipos que SQLite no guarda directamente. (Los enums simples Room ya los guarda por nombre.) */
class Convertidores {

    @TypeConverter
    fun permisosATexto(permisos: Set<Permiso>): String =
        permisos.map { it.name }.sorted().joinToString(",")

    @TypeConverter
    fun textoAPermisos(texto: String): Set<Permiso> =
        texto.split(",")
            .mapNotNull { nombre -> Permiso.entries.firstOrNull { it.name == nombre.trim() } }
            .toSet()

    /** Listas de textos (por ejemplo, los talles de una prenda) que la base junta separadas por comas. */
    @TypeConverter
    fun textoALista(texto: String?): List<String> =
        texto.orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }

    @TypeConverter
    fun listaATexto(lista: List<String>): String = lista.joinToString(",")
}
