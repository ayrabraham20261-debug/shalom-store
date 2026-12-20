# SHALOM STORE · Sincronización, usuarios y copias de seguridad

---

## 1. Online y offline

- Todo se guarda **primero en el celular** (Room). La app nunca espera a internet: apartar una prenda en pleno live es instantáneo aunque se corte la señal.
- Cada cambio queda marcado como **PENDIENTE** y el motor de sincronización lo sube cuando hay conexión.
- Desde la nube se bajan los cambios hechos en los **otros celulares**.

```mermaid
sequenceDiagram
  participant A as Celular A (vendedora)
  participant RA as Room del celular A
  participant N as Cloud Firestore
  participant B as Celular B (dueña)
  A->>RA: Apartar prenda (sin internet)
  RA-->>A: Listo al instante (PENDIENTE)
  Note over A,N: Vuelve la conexión
  RA->>N: Sube los cambios pendientes en lotes
  N-->>B: Aviso en tiempo real
  B->>B: Lo guarda en su Room y actualiza la pantalla
```

## 2. Cómo sincroniza

| Parte | Cómo funciona |
|---|---|
| **Subida** | Se toman los registros `PENDIENTE` y se suben en lotes de hasta 500 escrituras. El servidor pone la hora (`serverTimestamp`), no el reloj del celular. |
| **Bajada** | Por colección: "todo lo que cambió después de la última vez" (cursor en `sync_cursores`), con un margen de seguridad de 5 minutos para no perder nada. |
| **Tiempo real** | Con la app abierta (sobre todo en un live) escucha los cambios al instante. |
| **Segundo plano** | WorkManager sincroniza cada 15 minutos y apenas vuelve la conexión. |
| **A la vista** | Indicador en la pantalla: "Todo sincronizado", "3 cambios pendientes" o "Conflicto: revisar". |

Firestore guarda su propia caché mínima: la copia completa está en Room, así no se duplica el espacio en el celular.

## 3. Conflictos (cuando dos celulares tocan lo mismo)

**Cómo se detectan (ya programado en `data/sync`):** cada fila del celular guarda en `serverUpdatedAt` la hora de la
última versión del servidor que vio. Al subir, si el servidor sigue en esa versión, el cambio avanza sin discusión.
Si no, alguien la cambió mientras tanto y se aplica la regla de la tabla (`ReglasSync`). Al bajar, nunca se pisan
cambios del celular que todavía no se subieron. Lo que no se puede decidir solo queda en `conflictos_sync`.

| Dato | Regla |
|---|---|
| Apartados nuevos, pagos, movimientos de stock, gastos, auditoría | **Solo se agregan** con id único: nunca chocan. |
| **Stock** | Es la suma de movimientos. Si dos personas venden la última unidad sin internet, el stock queda en **negativo** y la app avisa para resolverlo (ofrecer otra talla, lista de espera o cancelar uno). |
| **Estado de una prenda** | Solo avanza: `APARTADO → ENTREGADO/CANCELADO → DEVUELTO`. Gana el más avanzado. "Entregado" contra "cancelado" lo decide una persona. Al resolver, se agrega un movimiento de stock de compensación. |
| **Datos de clientes y productos** | Gana la última modificación (versión + hora del servidor). La versión que pierde queda en la auditoría. |
| **Pagos** | No se borran ni se editan: se anulan con motivo. |

## 4. Números de caja únicos y permanentes (incluso sin internet)

```mermaid
flowchart LR
  C[Contador en la nube<br/>próximo libre: 121] -->|reserva 10<br/>con internet| A[Celular A<br/>121 a 130]
  C -->|reserva 10| B[Celular B<br/>131 a 140]
  A -->|sin internet usa| A1[121, 122...]
  B -->|sin internet usa| B1[131, 132...]
```

1. En la nube hay un **contador** con el próximo número libre.
2. Cada celular **reserva un bloque** (por ejemplo 10 números) cuando tiene internet, con una transacción: dos celulares nunca reciben el mismo bloque.
3. Sin internet, el celular usa los números de **su** bloque. Cuando le quedan pocos y hay conexión, reserva otro.
4. Cada número usado se registra en `/cajas/{número}`. Las reglas del servidor **no permiten modificarlo ni borrarlo**: es permanente y no se reutiliza aunque el cliente se dé de baja.
5. **Clientes que ya tienen número** (cuaderno, Excel): se cargan con su número, con internet, en el rango manual (del 1 al número anterior a `inicioNumeracionAutomatica`). La numeración automática empieza después, así nunca se pisan.
6. Puede haber **saltos** (por ejemplo, un celular perdido con números sin usar). Es normal y no afecta nada.

## 5. Usuarios, roles y permisos

### Hoy (etapa 7): perfiles con PIN en el celular
- Sin perfiles, la app se usa como dueño/a sin pedir nada.
- **Activar perfiles:** el dueño/a pone su nombre y un PIN de 4 a 6 números. La app le muestra un
  **código de recuperación** (ej. `K7MQ-3XPA`) para anotar en papel: sirve si se olvida el PIN.
- **Empleados:** nombre, rol, permisos sueltos y su PIN. Se pueden desactivar (no se borran: lo que hicieron queda registrado).
- Al abrir la app se elige **quién la usa** y se pone el PIN. "Cambiar de usuario" vuelve a esa pantalla.
- Después de 5 PIN equivocados hay que esperar 30 segundos (y el doble cada error más).
- El PIN no se guarda: se guarda un cálculo (PBKDF2) que no se puede revertir. Los PIN viajan dentro de las copias.
- Los permisos se controlan dos veces: la pantalla oculta lo que no corresponde y, al guardar, `Guardia` rechaza la acción.

### Etapa 8: cuentas con Firebase (varios celulares)

**Ingreso:** email y contraseña con Firebase Authentication.

- **Crear la tienda:** quien la crea queda como **Dueño/a** (puede todo, no se le pueden quitar permisos).
- **Sumar empleados:** el dueño genera un **código de invitación** (vence en 48 h) con el rol elegido. El empleado instala la app, crea su cuenta y pone el código.
- **Dar de baja a un empleado:** se lo desactiva y pierde el acceso al instante. Su celular borra los datos de la tienda en la próxima conexión.
- **Doble control:** la app oculta lo que no corresponde **y** el servidor (reglas de Firestore) rechaza lo no permitido. Un celular modificado no puede saltarse los permisos.
- **Costos y ganancias:** están en colecciones separadas que solo se descargan en los celulares con permiso. Un vendedor ni siquiera los tiene en su teléfono.

### Roles predefinidos (se pueden ajustar permiso por permiso)

| Permiso | Dueño/a | Administrador/a | Encargado/a | Vendedor/a |
|---|:-:|:-:|:-:|:-:|
| Vender / apartar en el live | ✅ | ✅ | ✅ | ✅ |
| Crear y editar clientes | ✅ | ✅ | ✅ | ✅ |
| Registrar pagos | ✅ | ✅ | ✅ | ✅ |
| Armar entregas y envíos | ✅ | ✅ | ✅ | ✅ |
| Cancelar apartados | ✅ | ✅ | ✅ | — |
| Cargar inventario | ✅ | ✅ | ✅ | — |
| Cambiar precios | ✅ | ✅ | ✅ | — |
| Anular pagos | ✅ | ✅ | ✅ | — |
| Cargar gastos | ✅ | ✅ | ✅ | — |
| Ver reportes de ventas | ✅ | ✅ | ✅ | — |
| Ver costos y ganancias | ✅ | ✅ | — | — |
| Invitar empleados y cambiar permisos | ✅ | ✅ | — | — |
| Copias de seguridad | ✅ | ✅ | — | — |
| Configurar la tienda | ✅ | ✅ | — | — |
| Ver auditoría (quién hizo qué) | ✅ | ✅ | — | — |

El código de estos permisos está en `core/modelo/Permisos.kt` y las reglas del servidor (borrador) en `firebase/firestore.rules`.

## 6. Fotos

- Se **comprimen en el celular** antes de guardarlas: clientes a 640 px, prendas a 1080 px, JPG de buena calidad (entre 50 y 150 KB cada una).
- Se guardan en la carpeta privada de la app y se suben a la nube detrás de un "adaptador" (`AlmacenFotos`), así se puede cambiar de servicio sin tocar el resto.
- **Arranque gratis y sin tarjeta:** Firebase Storage hoy exige el plan Blaze (con tarjeta), así que las fotos comprimidas se guardan en Firestore, dentro de su cuota gratuita. Si un día la tienda crece mucho, se pasa a Firebase Storage cambiando solo el adaptador.

## 7. Copias de seguridad (etapa 6, ya funcionando)

| Tipo | Cómo |
|---|---|
| **Automática** | Una vez por día (WorkManager, aunque la app esté cerrada y con batería suficiente). Quedan las últimas 7 en el celular. |
| **Manual** | Botón "Hacer copia ahora" en *Más → Copias de seguridad y planillas*. Quedan las últimas 10. |
| **A Google Drive** | "Guardar en…" abre el selector de Android: se elige Drive (o cualquier carpeta) y se guarda el `.zip`. |
| **Compartir** | Por WhatsApp, mail, etc. |
| **Restaurar** | Con permiso de copias. Antes muestra qué contiene (fecha, clientes, prendas, pagos, fotos) y pide confirmar. Hace una copia "antes de restaurar" (quedan 3) y reinicia la app. |
| **Planillas CSV** | Clientes y saldos, ventas, stock, pagos y gastos. Separador `;` y coma decimal para Excel en español. |
| **Nube (etapa 8)** | Firestore será una copia viva: si se pierde un celular, se entra con el usuario y baja todo. |

**Qué tiene el `.zip`:** `info.properties` (versión de formato, versión de base, fecha, cantidades), `shalom_store.db`
(la base completa, marcada sin WAL para abrirse sola) y `fotos/`. Al restaurar se revisa todo antes de tocar nada:
que sea una copia de SHALOM STORE, que no sea de una versión más nueva, que la base esté sana (`PRAGMA quick_check`)
y se ignoran nombres raros dentro del `.zip`. El formato está en `data/copias/FormatoCopia.kt`, con pruebas.
