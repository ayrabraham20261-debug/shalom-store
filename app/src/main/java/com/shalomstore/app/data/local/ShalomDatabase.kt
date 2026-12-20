package com.shalomstore.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.shalomstore.app.data.local.dao.ClienteDao
import com.shalomstore.app.data.local.dao.ExportacionDao
import com.shalomstore.app.data.local.dao.UsuarioDao
import com.shalomstore.app.data.local.dao.FinanzasDao
import com.shalomstore.app.data.local.dao.InventarioDao
import com.shalomstore.app.data.local.dao.ResumenDao
import com.shalomstore.app.data.local.dao.SistemaDao
import com.shalomstore.app.data.local.dao.VentasDao
import com.shalomstore.app.data.local.entidades.AuditoriaEntity
import com.shalomstore.app.data.local.entidades.BloqueNumeracionEntity
import com.shalomstore.app.data.local.entidades.CategoriaEntity
import com.shalomstore.app.data.local.entidades.ClienteEntity
import com.shalomstore.app.data.local.entidades.CostoProductoEntity
import com.shalomstore.app.data.local.entidades.EntregaEntity
import com.shalomstore.app.data.local.entidades.FotoEntity
import com.shalomstore.app.data.local.entidades.GastoEntity
import com.shalomstore.app.data.local.entidades.IngresoStockEntity
import com.shalomstore.app.data.local.entidades.ItemCajaEntity
import com.shalomstore.app.data.local.entidades.MovimientoStockEntity
import com.shalomstore.app.data.local.entidades.PagoEntity
import com.shalomstore.app.data.local.entidades.ProductoEntity
import com.shalomstore.app.data.local.entidades.ConflictoSyncEntity
import com.shalomstore.app.data.local.entidades.PinLocalEntity
import com.shalomstore.app.data.local.entidades.SyncCursorEntity
import com.shalomstore.app.data.local.entidades.TiendaEntity
import com.shalomstore.app.data.local.entidades.TransmisionEntity
import com.shalomstore.app.data.local.entidades.UsuarioEntity
import com.shalomstore.app.data.local.entidades.VarianteEntity
import com.shalomstore.app.data.local.vistas.VistaSaldoCliente
import com.shalomstore.app.data.local.vistas.VistaStockVariante

/**
 * Base de datos del celular: la fuente de verdad de la app.
 * Diseño completo en docs/02-BASE-DE-DATOS.md.
 *
 * IMPORTANTE: ya hay versiones instaladas. Cada cambio de tablas = VERSION + 1 y su migración (nunca borrar datos).
 */
@Database(
    entities = [
        // Tienda y personas
        TiendaEntity::class,
        UsuarioEntity::class,
        AuditoriaEntity::class,
        // Clientes
        ClienteEntity::class,
        // Inventario
        CategoriaEntity::class,
        ProductoEntity::class,
        VarianteEntity::class,
        MovimientoStockEntity::class,
        IngresoStockEntity::class,
        CostoProductoEntity::class,
        // Ventas
        TransmisionEntity::class,
        ItemCajaEntity::class,
        PagoEntity::class,
        EntregaEntity::class,
        // Finanzas
        GastoEntity::class,
        // Sistema
        FotoEntity::class,
        BloqueNumeracionEntity::class,
        SyncCursorEntity::class,
        PinLocalEntity::class,
        ConflictoSyncEntity::class,
    ],
    views = [
        VistaStockVariante::class,
        VistaSaldoCliente::class,
    ],
    version = ShalomDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Convertidores::class)
abstract class ShalomDatabase : RoomDatabase() {

    abstract fun resumenDao(): ResumenDao
    abstract fun clienteDao(): ClienteDao
    abstract fun sistemaDao(): SistemaDao
    abstract fun inventarioDao(): InventarioDao
    abstract fun ventasDao(): VentasDao
    abstract fun finanzasDao(): FinanzasDao
    abstract fun exportacionDao(): ExportacionDao
    abstract fun usuarioDao(): UsuarioDao

    companion object {
        const val NOMBRE_ARCHIVO = "shalom_store.db"

        /** Subir de a uno y agregar la migración correspondiente cuando cambie el esquema. */
        const val VERSION = 1
    }
}
