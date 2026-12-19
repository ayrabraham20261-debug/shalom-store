package com.shalomstore.app.data.local.entidades

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shalomstore.app.core.modelo.TipoFoto

/** Fotos comprimidas (clientes, prendas, comprobantes). El archivo vive en la carpeta privada de la app. */
@Entity(tableName = "fotos")
data class FotoEntity(
    @PrimaryKey val id: String,
    val tipo: TipoFoto,
    val rutaLocal: String? = null,
    val ancho: Int = 0,
    val alto: Int = 0,
    val bytes: Long = 0,
    /** true cuando la foto ya está guardada en la nube. */
    val subida: Boolean = false,
    @Embedded val sync: SyncMeta,
)

/** Números de caja reservados por ESTE celular para dar de alta clientes sin internet. No se sincroniza. */
@Entity(tableName = "bloques_numeracion")
data class BloqueNumeracionEntity(
    @PrimaryKey val id: String,
    val desde: Int,
    val hasta: Int,
    /** Próximo número a usar dentro del bloque. */
    val siguiente: Int,
    val reservadoEn: Long,
)

/** Hasta dónde se descargó cada colección desde la nube. No se sincroniza. */
@Entity(tableName = "sync_cursores")
data class SyncCursorEntity(
    @PrimaryKey val coleccion: String,
    val ultimoServerUpdatedAt: Long,
    val ultimaSincronizacion: Long,
)
