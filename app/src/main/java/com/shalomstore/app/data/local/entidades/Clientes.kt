package com.shalomstore.app.data.local.entidades

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shalomstore.app.core.modelo.EstadoCliente

@Entity(
    tableName = "clientes",
    indices = [
        Index(value = ["numeroCaja"], unique = true),
        Index(value = ["usuarioTiktok"]),
    ],
)
data class ClienteEntity(
    @PrimaryKey val id: String,
    /** Número de caja personal: ÚNICO y PERMANENTE. Nunca se cambia ni se reutiliza. */
    val numeroCaja: Int,
    val nombre: String,
    val apodo: String? = null,
    /** Usuario de TikTok sin "@" y en minúsculas (ver Textos.usuarioTiktok). */
    val usuarioTiktok: String? = null,
    val telefono: String? = null,
    val direccion: String? = null,
    val localidad: String? = null,
    val fotoId: String? = null,
    val notas: String? = null,
    val estado: EstadoCliente = EstadoCliente.ACTIVO,
    /** Nombre + apodo + @ sin tildes ni mayúsculas, para el buscador. */
    val textoBusqueda: String = "",
    @Embedded val sync: SyncMeta,
)
