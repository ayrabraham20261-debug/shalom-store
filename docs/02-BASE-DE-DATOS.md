# SHALOM STORE · Base de datos (online y offline)

La misma estructura vive en dos lugares:

- **En cada celular:** Room (SQLite). Es la fuente de verdad: la app lee y escribe acá, con o sin internet.
- **En la nube:** Cloud Firestore. Une a todos los celulares y funciona como copia viva.

El código real de estas tablas está en `app/src/main/java/com/shalomstore/app/data/local/`.

---

## 1. Principios

1. **Local primero.** Todo se guarda en el celular al instante; después se sincroniza.
2. **Campos de control en todas las tablas** que se sincronizan (ver punto 2).
3. **Los movimientos se agregan, no se pisan.** Ventas, pagos, movimientos de stock, gastos y auditoría solo suman filas → dos celulares nunca se pisan.
4. **Stock y saldos se calculan** a partir de los movimientos (vistas `vista_stock_variantes` y `vista_saldo_clientes`). Nadie escribe "stock = 5" a mano.
5. **Plata en centavos** (`Long`). `$ 1.500,50` se guarda como `150050`.
6. **Sin claves foráneas forzadas en SQLite.** La sincronización puede traer un registro "hijo" antes que su "padre"; la integridad la controla la app.
7. **Costos privados.** Los costos están en tablas aparte que solo bajan a los celulares con permiso `VER_COSTOS_Y_GANANCIAS`.
8. **Nada se borra de verdad:** borrado lógico (`deleted = 1`). Los pagos se **anulan** con motivo.

## 2. Campos de control (en todas las tablas sincronizables)

| Campo | Tipo | Para qué sirve |
|---|---|---|
| `id` | TEXT (UUID) | Identificador único creado en el celular, sin necesitar internet |
| `createdAt` / `updatedAt` | INTEGER (ms) | Cuándo se creó / modificó |
| `createdBy` / `updatedBy` | TEXT | Usuario que lo creó / modificó |
| `deviceId` | TEXT | Celular que hizo el último cambio |
| `version` | INTEGER | Sube en cada edición; sirve para resolver conflictos |
| `deleted` | INTEGER 0/1 | Borrado lógico |
| `syncState` | TEXT | `PENDIENTE`, `SINCRONIZADO` o `CONFLICTO` (solo en el celular) |
| `serverUpdatedAt` | INTEGER | Hora del servidor de la última sincronización (solo en el celular) |

## 3. Diagrama

```mermaid
erDiagram
  CLIENTE ||--o{ ITEM_CAJA : "acumula en su caja"
  CLIENTE ||--o{ PAGO : "paga"
  CLIENTE ||--o{ ENTREGA : "recibe"
  ENTREGA ||--o{ ITEM_CAJA : "incluye"
  TRANSMISION ||--o{ ITEM_CAJA : "se aparto en"
  CATEGORIA ||--o{ PRODUCTO : "agrupa"
  PRODUCTO ||--o{ VARIANTE : "talle y color"
  VARIANTE ||--o{ MOVIMIENTO_STOCK : "entradas y salidas"
  VARIANTE ||--o{ ITEM_CAJA : "se aparta como"
  VARIANTE ||--o{ INGRESO_STOCK : "se compra en"
  PRODUCTO ||--o| COSTO_PRODUCTO : "costo privado"
  USUARIO ||--o{ AUDITORIA : "deja registro"
  CLIENTE }o--o| FOTO : "foto"
  PRODUCTO }o--o| FOTO : "foto"
```

## 4. Tablas

### `tienda` — configuración (una fila)
| Campo | Tipo | Nota |
|---|---|---|
| id | TEXT | Id de la tienda en la nube |
| nombre | TEXT | "SHALOM STORE" |
| duenoUid | TEXT | Usuario dueño |
| moneda | TEXT | `ARS` |
| diasLimiteApartado | INTEGER | Días para pagar lo apartado antes de avisar (ej. 7) |
| inicioNumeracionAutomatica | INTEGER | Desde qué número de caja empieza la numeración automática |
| tamanoBloqueNumeracion | INTEGER | Números que reserva cada celular para trabajar sin internet (ej. 10) |

### `usuarios` — personas de la tienda
| Campo | Tipo | Nota |
|---|---|---|
| id | TEXT | Id propio (al llegar Firebase, se vincula con la cuenta) |
| nombre, email | TEXT | `email` vacío para los perfiles con PIN |
| rol | TEXT | `DUENO`, `ADMINISTRADOR`, `ENCARGADO`, `VENDEDOR`, `PERSONALIZADO` |
| permisos | TEXT | Lista de permisos (ver doc 03) |
| activo | INTEGER | 0 = sin acceso |

### `clientes`
| Campo | Tipo | Nota |
|---|---|---|
| id | TEXT | |
| **numeroCaja** | INTEGER **ÚNICO** | Personal, **permanente**, nunca se reutiliza (aunque el cliente se dé de baja) |
| nombre | TEXT | |
| apodo | TEXT | Opcional |
| usuarioTiktok | TEXT | Sin "@" y en minúsculas, para buscar rápido |
| telefono, direccion, localidad | TEXT | Para entregas y envíos |
| fotoId | TEXT | Foto del cliente (tabla `fotos`) |
| notas | TEXT | |
| estado | TEXT | `ACTIVO` o `BLOQUEADO` (ej.: no paga) |
| textoBusqueda | TEXT | Nombre + apodo + @ sin tildes, para el buscador |

### `categorias`
`id`, `nombre` (Remeras, Jeans, Buzos…), `orden`.

### `productos` — la prenda
| Campo | Tipo | Nota |
|---|---|---|
| id | TEXT | |
| codigo | TEXT | Código corto para cargar rápido en el live (ej. `R12`) |
| nombre | TEXT | |
| categoriaId | TEXT | |
| descripcion | TEXT | |
| precioVenta | INTEGER | Centavos |
| fotoId | TEXT | |
| activo | INTEGER | |
| textoBusqueda | TEXT | |

### `variantes` — talle + color de una prenda
| Campo | Tipo | Nota |
|---|---|---|
| id | TEXT | **Fijo**: se calcula con producto + talle + color. Si dos celulares crean la misma variante sin internet, no se duplica |
| productoId | TEXT | |
| talle, color | TEXT | |
| codigoBarras | TEXT | Opcional |
| precioVenta | INTEGER | Precio especial (vacío = usa el del producto) |
| activo | INTEGER | |

> El stock **no** es una columna: es la suma de `movimientos_stock` (vista `vista_stock_variantes`).

### `movimientos_stock` — libro de entradas y salidas (solo se agregan filas)
| Campo | Tipo | Nota |
|---|---|---|
| varianteId, productoId | TEXT | |
| tipo | TEXT | `INGRESO`, `APARTADO`, `CANCELACION`, `DEVOLUCION`, `AJUSTE`, `COMPENSACION` |
| cantidad | INTEGER | **+** suma stock, **−** resta |
| referenciaId | TEXT | Ítem de caja, ingreso o ajuste que lo originó |
| nota | TEXT | Motivo de un ajuste |
| fecha | INTEGER | |

### `ingresos_stock` — compras de mercadería 🔒 privada
`loteId` (agrupa una compra), `fecha`, `proveedor`, `productoId`, `varianteId`, `cantidad`, `costoUnitario` (centavos), `nota`.
Cada renglón genera además un movimiento `INGRESO` (sin costo) visible para todos.

### `costos_productos` — costo de referencia 🔒 privada
`id` (= id del producto), `costoUnitario` (centavos).

### `transmisiones` — cada live
`titulo`, `inicio`, `fin`, `estado` (`EN_VIVO` / `FINALIZADA`), `notas`.

### `items_caja` — prendas en la caja de cada cliente (corazón del sistema)
| Campo | Tipo | Nota |
|---|---|---|
| clienteId | TEXT | |
| numeroCaja | INTEGER | Copia del número (es permanente, nunca queda desactualizado) |
| productoId, varianteId | TEXT | Pueden ir vacíos para una prenda suelta no cargada |
| descripcion | TEXT | Foto del momento: "Remera oversize · M · Negro" |
| cantidad | INTEGER | |
| precioUnitario | INTEGER | Centavos, **congelado** al apartar (si después cambia el precio, no afecta) |
| descuento | INTEGER | Descuento total de la línea, centavos |
| transmisionId | TEXT | En qué live se apartó (vacío = venta fuera de live) |
| estado | TEXT | `APARTADO`, `ENTREGADO`, `CANCELADO`, `DEVUELTO` |
| entregaId | TEXT | En qué entrega salió |
| fechaApartado, fechaCierre | INTEGER | |
| motivo | TEXT | De cancelación o devolución |

```mermaid
stateDiagram-v2
  [*] --> APARTADO: se aparta en el live
  APARTADO --> ENTREGADO: entrega / envío
  APARTADO --> CANCELADO: vuelve al stock
  ENTREGADO --> DEVUELTO: devolución
```

### `pagos`
| Campo | Tipo | Nota |
|---|---|---|
| clienteId, numeroCaja | | |
| tipo | TEXT | `PAGO` (resta deuda) o `REINTEGRO` (devolución de plata al cliente) |
| monto | INTEGER | Centavos, siempre positivo |
| metodo | TEXT | `EFECTIVO`, `TRANSFERENCIA`, `MERCADO_PAGO`, `TARJETA`, `OTRO` |
| fecha | INTEGER | |
| referencia | TEXT | Nro. de operación |
| comprobanteFotoId | TEXT | Captura del comprobante |
| anulado, motivoAnulacion | | Un pago nunca se borra: se anula y queda registrado |

### `entregas`
`clienteId`, `numeroCaja`, `fecha`, `tipo` (`RETIRO`, `ENVIO`, `PUNTO_DE_ENCUENTRO`), `costoEnvio` (lo que se le cobra al cliente), `empresa`, `codigoSeguimiento`, `direccion`, `estado` (`PREPARANDO`, `DESPACHADA`, `ENTREGADA`), `nota`.

### `gastos`
`fecha`, `categoria` (`ENVIOS`, `PUBLICIDAD`, `PACKAGING`, `SERVICIOS`, `SUELDOS`, `ALQUILER`, `IMPUESTOS`, `COMISIONES`, `OTROS`), `descripcion`, `monto`, `metodo`, `comprobanteFotoId`.

### `fotos`
`tipo` (`CLIENTE`, `PRODUCTO`, `COMPROBANTE`), `rutaLocal`, `ancho`, `alto`, `bytes`, `subida`.

### `auditoria` (solo se agregan filas)
`fecha`, `usuarioId`, `accion` (ej. `PAGO_ANULADO`, `PRECIO_CAMBIADO`), `entidad`, `entidadId`, `detalle` (antes/después).

### Tablas internas (solo en el celular, no se sincronizan)
- `bloques_numeracion`: números de caja reservados por este celular (`desde`, `hasta`, `siguiente`).
- `sync_cursores`: hasta dónde se descargó cada colección.
- `pines_locales`: el PIN de cada perfil **en este celular** (`usuarioId`, `pinHash`, `recuperacionHash` del dueño/a).
  Se guarda el resultado de PBKDF2, nunca el PIN. Viaja dentro de las copias de seguridad.
- `conflictos_sync`: filas que la sincronización no pudo mezclar sola (`tabla`, `filaId`, `datosServidor` en JSON,
  `detectado`). Una persona decide y el cambio avanza.

## 5. Cálculos

| Dato | Cómo se calcula |
|---|---|
| **Stock** de una variante | Suma de `movimientos_stock.cantidad` |
| **Saldo** de un cliente | (prendas apartadas y entregadas + envíos cobrados) − pagos + reintegros. **> 0 debe**, **< 0 tiene saldo a favor** |
| **Vendido en un live** | Prendas apartadas con ese `transmisionId` (no canceladas) |
| **Costo de lo vendido** | Cantidad vendida × costo promedio ponderado de los ingresos de esa prenda |
| **Ganancia** | Ventas − costo de lo vendido − gastos |

> La compra de ropa **no es un gasto**: es inventario. Se convierte en costo recién cuando la prenda se vende. Así la ganancia de cada mes es real.

## 6. Estructura en la nube (Firestore)

```
/tiendas/{tiendaId}                 ← configuración
   /miembros/{uid}                  ← usuarios, rol y permisos
   /clientes/{id}
   /cajas/{numero}                  ← índice que garantiza números únicos y permanentes
   /contadores/cajas                ← próximo número libre
   /bloques/{id}                    ← bloques de números reservados por cada celular
   /categorias/{id}  /productos/{id}  /variantes/{id}
   /movimientos_stock/{id}
   /ingresos_stock/{id}  /costos_productos/{id}   🔒 solo con VER_COSTOS_Y_GANANCIAS
   /transmisiones/{id}  /items_caja/{id}  /pagos/{id}  /entregas/{id}
   /gastos/{id}                     🔒 solo con GESTIONAR_GASTOS
   /fotos/{id}
   /auditoria/{id}
/invitaciones/{codigo}              ← códigos para que se sumen empleados
```

Las reglas de seguridad (borrador) están en `firebase/firestore.rules`.

## 7. Cambios futuros de la base

- Versión actual: **1** (`ShalomDatabase.VERSION`: 20 tablas y 2 vistas). Room guarda la "foto" de cada versión en `app/schemas/` (se genera al compilar).
- Desde la primera versión instalada: **cada cambio = nueva versión + migración**. Nunca se usa el borrado automático de datos.
- Las copias de seguridad guardan la versión de la base: una copia vieja se restaura en una app nueva (Room corre las migraciones al abrirla); una copia de una app más nueva se rechaza con un aviso.
