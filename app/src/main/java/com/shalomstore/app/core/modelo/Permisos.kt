package com.shalomstore.app.core.modelo

/**
 * Lo que puede hacer cada persona dentro de la tienda.
 * Se guardan por NOMBRE (en el celular y en las reglas de Firestore): no renombrar.
 */
enum class Permiso(val descripcion: String) {
    VENDER("Registrar apartados y ventas (Modo Live)"),
    CANCELAR_APARTADOS("Cancelar apartados y devolver prendas al stock"),
    GESTIONAR_CLIENTES("Crear y editar clientes"),
    GESTIONAR_INVENTARIO("Cargar prendas, talles, colores y stock"),
    EDITAR_PRECIOS("Cambiar precios de venta"),
    VER_COSTOS_Y_GANANCIAS("Ver costos, márgenes y ganancias"),
    REGISTRAR_PAGOS("Registrar pagos de clientes"),
    ANULAR_PAGOS("Anular pagos (queda registrado quién y por qué)"),
    GESTIONAR_ENTREGAS("Armar entregas y envíos"),
    GESTIONAR_GASTOS("Cargar y ver gastos"),
    VER_REPORTES("Ver reportes de ventas"),
    GESTIONAR_USUARIOS("Invitar empleados y cambiar permisos"),
    HACER_COPIAS("Hacer y restaurar copias de seguridad"),
    CONFIGURAR_TIENDA("Cambiar la configuración de la tienda"),
    VER_AUDITORIA("Ver quién hizo cada cambio"),
}

/** Roles predefinidos. Son plantillas: después se puede ajustar permiso por permiso. */
enum class Rol(val etiqueta: String) {
    DUENO("Dueño/a"),
    ADMINISTRADOR("Administrador/a"),
    ENCARGADO("Encargado/a"),
    VENDEDOR("Vendedor/a"),
    PERSONALIZADO("Personalizado");

    fun permisosPorDefecto(): Set<Permiso> = when (this) {
        DUENO, ADMINISTRADOR -> Permiso.entries.toSet()
        ENCARGADO -> setOf(
            Permiso.VENDER,
            Permiso.CANCELAR_APARTADOS,
            Permiso.GESTIONAR_CLIENTES,
            Permiso.GESTIONAR_INVENTARIO,
            Permiso.EDITAR_PRECIOS,
            Permiso.REGISTRAR_PAGOS,
            Permiso.ANULAR_PAGOS,
            Permiso.GESTIONAR_ENTREGAS,
            Permiso.GESTIONAR_GASTOS,
            Permiso.VER_REPORTES,
        )
        VENDEDOR -> setOf(
            Permiso.VENDER,
            Permiso.GESTIONAR_CLIENTES,
            Permiso.REGISTRAR_PAGOS,
            Permiso.GESTIONAR_ENTREGAS,
        )
        PERSONALIZADO -> emptySet()
    }
}

/** El dueño/a siempre puede todo; el resto, solo lo que tiene marcado. */
fun tienePermiso(rol: Rol, permisos: Set<Permiso>, permiso: Permiso): Boolean =
    rol == Rol.DUENO || permiso in permisos
