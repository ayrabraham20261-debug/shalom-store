package com.shalomstore.app.data.local.entidades

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shalomstore.app.core.modelo.Permiso
import com.shalomstore.app.core.modelo.Rol

/** Configuración de la tienda (una fila). */
@Entity(tableName = "tienda")
data class TiendaEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val duenoUid: String? = null,
    val moneda: String = "ARS",
    /** Días que tiene un cliente para pagar lo apartado antes de que la app avise. */
    val diasLimiteApartado: Int = 7,
    /** Desde qué número empieza la numeración automática de cajas (los anteriores son para clientes que ya tenían número). */
    val inicioNumeracionAutomatica: Int = 1,
    /** Cuántos números de caja reserva cada celular para poder trabajar sin internet. */
    val tamanoBloqueNumeracion: Int = 10,
    @Embedded val sync: SyncMeta,
)

/** Personas que usan la app en esta tienda (copia local de /tiendas/{id}/miembros). */
@Entity(tableName = "usuarios", indices = [Index(value = ["email"])])
data class UsuarioEntity(
    /** Mismo id que en Firebase Authentication. */
    @PrimaryKey val id: String,
    val nombre: String,
    val email: String,
    val rol: Rol,
    val permisos: Set<Permiso>,
    val activo: Boolean = true,
    @Embedded val sync: SyncMeta,
)

/** Registro de quién hizo qué. Solo se agregan filas: nunca se editan ni se borran. */
@Entity(
    tableName = "auditoria",
    indices = [Index(value = ["fecha"]), Index(value = ["entidadId"])],
)
data class AuditoriaEntity(
    @PrimaryKey val id: String,
    val fecha: Long,
    val usuarioId: String?,
    /** Ej.: PAGO_ANULADO, PRECIO_CAMBIADO, CLIENTE_BLOQUEADO. */
    val accion: String,
    /** Tabla afectada, ej.: "pagos". */
    val entidad: String,
    val entidadId: String?,
    /** Detalle legible o el antes/después del cambio. */
    val detalle: String? = null,
    @Embedded val sync: SyncMeta,
)
