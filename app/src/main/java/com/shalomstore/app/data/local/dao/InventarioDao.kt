package com.shalomstore.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.shalomstore.app.data.local.entidades.CategoriaEntity
import com.shalomstore.app.data.local.entidades.CostoProductoEntity
import com.shalomstore.app.data.local.entidades.IngresoStockEntity
import com.shalomstore.app.data.local.entidades.MovimientoStockEntity
import com.shalomstore.app.data.local.entidades.ProductoEntity
import com.shalomstore.app.data.local.entidades.VarianteEntity
import com.shalomstore.app.domain.modelo.Categoria
import com.shalomstore.app.domain.modelo.CostoProducto
import com.shalomstore.app.domain.modelo.MovimientoVista
import com.shalomstore.app.domain.modelo.ProductoDetalle
import com.shalomstore.app.domain.modelo.ProductoResumen
import com.shalomstore.app.domain.modelo.VarianteConStock
import kotlinx.coroutines.flow.Flow

private const val SELECT_PRODUCTO = """
    SELECT p.id, p.codigo, p.nombre, p.categoriaId, cat.nombre AS categoriaNombre, p.precioVenta,
           f.rutaLocal AS fotoRuta, p.activo,
           COALESCE((SELECT SUM(vs.stock) FROM vista_stock_variantes vs JOIN variantes v ON v.id = vs.varianteId
                     WHERE vs.productoId = p.id AND v.activo = 1), 0) AS stockTotal,
           (SELECT COUNT(*) FROM variantes v WHERE v.productoId = p.id AND v.deleted = 0 AND v.activo = 1) AS variantes,
           (SELECT COUNT(*) FROM vista_stock_variantes vs JOIN variantes v ON v.id = vs.varianteId
             WHERE vs.productoId = p.id AND v.activo = 1 AND vs.stock <= 0) AS variantesSinStock,
           (SELECT GROUP_CONCAT(DISTINCT v.talle) FROM variantes v
             WHERE v.productoId = p.id AND v.deleted = 0 AND v.activo = 1) AS talles,
           (SELECT GROUP_CONCAT(DISTINCT v.color) FROM variantes v
             WHERE v.productoId = p.id AND v.deleted = 0 AND v.activo = 1) AS colores
    FROM productos p
    LEFT JOIN categorias cat ON cat.id = p.categoriaId
    LEFT JOIN fotos f ON f.id = p.fotoId
"""

private const val SELECT_VARIANTE = """
    SELECT v.id, v.productoId, v.talle, v.color, v.precioVenta, v.activo, COALESCE(vs.stock, 0) AS stock
    FROM variantes v LEFT JOIN vista_stock_variantes vs ON vs.varianteId = v.id
    WHERE v.productoId = :productoId AND v.deleted = 0
"""

@Dao
interface InventarioDao {

    // ---- Categorías ----
    @Query("SELECT id, nombre FROM categorias WHERE deleted = 0 ORDER BY orden, nombre")
    fun observarCategorias(): Flow<List<Categoria>>

    @Query("SELECT * FROM categorias WHERE deleted = 0 AND nombre = :nombre COLLATE NOCASE LIMIT 1")
    suspend fun categoriaPorNombre(nombre: String): CategoriaEntity?

    @Query("SELECT COUNT(*) FROM categorias")
    suspend fun cantidadCategorias(): Int

    @Upsert
    suspend fun guardarCategoria(categoria: CategoriaEntity)

    // ---- Productos ----
    @Query(
        """$SELECT_PRODUCTO
        WHERE p.deleted = 0
          AND (:texto = '' OR p.textoBusqueda LIKE '%' || :texto || '%')
          AND (:categoriaId IS NULL OR p.categoriaId = :categoriaId)
        ORDER BY p.activo DESC, p.nombre""",
    )
    fun observarProductos(texto: String, categoriaId: String?): Flow<List<ProductoResumen>>

    @Query(
        """$SELECT_PRODUCTO
        WHERE p.deleted = 0 AND p.activo = 1 AND p.textoBusqueda LIKE '%' || :texto || '%'
        ORDER BY CASE WHEN LOWER(p.codigo) = LOWER(:codigo) THEN 0 ELSE 1 END, p.nombre
        LIMIT 30""",
    )
    suspend fun buscarParaVenta(texto: String, codigo: String): List<ProductoResumen>

    @Query(
        """SELECT p.id, p.codigo, p.nombre, p.categoriaId, c.nombre AS categoriaNombre, p.descripcion, p.precioVenta,
                  p.fotoId, f.rutaLocal AS fotoRuta, p.activo
           FROM productos p
           LEFT JOIN categorias c ON c.id = p.categoriaId
           LEFT JOIN fotos f ON f.id = p.fotoId
           WHERE p.id = :id AND p.deleted = 0""",
    )
    fun observarProducto(id: String): Flow<ProductoDetalle?>

    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun producto(id: String): ProductoEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM productos WHERE LOWER(codigo) = LOWER(:codigo) AND deleted = 0 AND id != :exceptoId)")
    suspend fun existeCodigo(codigo: String, exceptoId: String): Boolean

    @Query("SELECT COUNT(*) FROM productos")
    suspend fun cantidadProductos(): Int

    /** Prendas de este producto que siguen apartadas en alguna caja (no se puede eliminar mientras tanto). */
    @Query("SELECT COALESCE(SUM(cantidad), 0) FROM items_caja WHERE productoId = :productoId AND deleted = 0 AND estado = 'APARTADO'")
    suspend fun prendasApartadasDeProducto(productoId: String): Int

    @Upsert
    suspend fun guardarProducto(producto: ProductoEntity)

    // ---- Variantes y stock ----
    @Query(SELECT_VARIANTE)
    fun observarVariantes(productoId: String): Flow<List<VarianteConStock>>

    @Query(SELECT_VARIANTE)
    suspend fun variantes(productoId: String): List<VarianteConStock>

    @Query("SELECT * FROM variantes WHERE productoId = :productoId")
    suspend fun variantesDeProducto(productoId: String): List<VarianteEntity>

    @Query("SELECT * FROM variantes WHERE id = :id")
    suspend fun variante(id: String): VarianteEntity?

    @Query("SELECT COALESCE(SUM(cantidad), 0) FROM movimientos_stock WHERE varianteId = :varianteId AND deleted = 0")
    suspend fun stockDe(varianteId: String): Int

    @Upsert
    suspend fun guardarVariantes(variantes: List<VarianteEntity>)

    @Insert
    suspend fun insertarMovimiento(movimiento: MovimientoStockEntity)

    @Query(
        """SELECT m.id, m.fecha, m.tipo, m.cantidad, v.talle, v.color, m.nota
           FROM movimientos_stock m JOIN variantes v ON v.id = m.varianteId
           WHERE m.productoId = :productoId AND m.deleted = 0
           ORDER BY m.fecha DESC LIMIT 100""",
    )
    fun observarMovimientos(productoId: String): Flow<List<MovimientoVista>>

    // ---- Costos (privados) ----
    @Insert
    suspend fun insertarIngresos(ingresos: List<IngresoStockEntity>)

    @Query("SELECT * FROM costos_productos WHERE id = :productoId")
    suspend fun costo(productoId: String): CostoProductoEntity?

    @Upsert
    suspend fun guardarCosto(costo: CostoProductoEntity)

    @Query(
        """SELECT (SELECT costoUnitario FROM costos_productos WHERE id = :productoId AND deleted = 0) AS costoReferencia,
                  (SELECT CASE WHEN SUM(cantidad) > 0 THEN SUM(cantidad * costoUnitario) / SUM(cantidad) END
                   FROM ingresos_stock WHERE productoId = :productoId AND deleted = 0) AS costoPromedio""",
    )
    fun observarCosto(productoId: String): Flow<CostoProducto>
}
