# SHALOM STORE · Plan de etapas

Cada etapa termina con: código revisado, **APK generado por GitHub Actions** y explicación en español de lo que cambió y cómo probarlo.

| # | Etapa | Estado |
|---|---|---|
| 0 | Análisis, arquitectura, base de datos y proyecto base | ✅ Lista |
| 1 | Clientes y números de caja | ⏳ Próxima |
| 2 | Inventario | Pendiente |
| 3 | Modo Live y cajas | Pendiente |
| 4 | Pagos, deudas, entregas e historial | Pendiente |
| 5 | Usuarios, roles y permisos | Pendiente |
| 6 | Sincronización entre celulares | Pendiente |
| 7 | Gastos, costos, ganancias y reportes | Pendiente |
| 8 | Copias de seguridad y exportación | Pendiente |
| 9 | Pulido final y versión firmada | Pendiente |

---

## Etapa 0 · Base del proyecto ✅
- Arquitectura (doc 01), base de datos (doc 02), sincronización, usuarios y copias (doc 03).
- Proyecto Android con Kotlin, Compose, Hilt y Room.
- **Base de datos real creada en el celular:** 18 tablas + 2 vistas (stock y saldos).
- Pantalla de inicio que lee la base de datos real (clientes, productos, apartados, deudas).
- Reglas de negocio con pruebas automáticas: dinero en centavos, búsqueda sin tildes, ids, estados de las prendas, permisos.
- Firma fija para las versiones de prueba: cada APK nuevo se instala encima del anterior sin borrar datos.
- GitHub Actions: compila, corre las pruebas y publica el APK en **Releases → "ultima-version"**.

## Etapa 1 · Clientes y números de caja
- Alta, edición y baja lógica de clientes: foto (cámara o galería), nombre, apodo, @ de TikTok, teléfono, dirección, notas.
- Número de caja automático y permanente (bloques del celular). Carga de clientes que ya tienen número.
- Buscador por número, nombre, apodo o @. Ficha del cliente.
- Bloquear clientes que no pagan.

## Etapa 2 · Inventario
- Categorías, productos con código corto, foto y precio.
- Talles y colores (variantes) con stock calculado por movimientos.
- Ingresos de mercadería con costo, ajustes de stock con motivo, alerta de stock bajo.

## Etapa 3 · Modo Live y cajas
- Abrir y cerrar transmisiones.
- Pantalla rápida: número de caja → código de prenda → talle/color → apartado (descuenta stock).
- Cajas acumuladas entre lives, cancelaciones (devuelven stock), total del live en vivo.

## Etapa 4 · Pagos, deudas, entregas e historial
- Pagos parciales con método y comprobante, reintegros, anulación con motivo.
- Saldo y deuda por cliente, lista de deudores, aviso de apartados vencidos.
- Entregas y envíos (retiro, envío, punto de encuentro) e historial completo de compras.

## Etapa 5 · Usuarios, roles y permisos
- Crear proyecto gratis en Firebase (te guío paso a paso).
- Ingreso con email y contraseña, crear la tienda, invitar empleados con código.
- Permisos aplicados en toda la app.

## Etapa 6 · Sincronización entre celulares
- Motor de sincronización (subida, bajada, tiempo real, segundo plano).
- Reserva de bloques de números de caja, resolución de conflictos, indicador de estado.
- Publicar las reglas de seguridad de Firestore.
- **Desde acá ya se pueden cargar datos reales.**

## Etapa 7 · Gastos, costos, ganancias y reportes
- Gastos por categoría, costo promedio, ganancia por período y por live.
- Reportes: ventas por día/mes/live, prendas más vendidas, mejores clientes, stock bajo.

## Etapa 8 · Copias de seguridad y exportación
- Copia automática diaria, copia a Google Drive, copia manual, restauración.
- Exportar a CSV (Excel / Google Sheets).

## Etapa 9 · Pulido final
- Revisión completa, pruebas con varios celulares, ícono y detalles visuales.
- Firma de versión final (la clave nunca se sube al repositorio).

---

### Importante sobre los datos
Hasta la **etapa 6**, usá la app solo con **datos de prueba**: todavía no hay sincronización ni copias, y la estructura puede ajustarse. Desde la etapa 6, cada cambio de la base de datos se hace con migración para no perder nada.
