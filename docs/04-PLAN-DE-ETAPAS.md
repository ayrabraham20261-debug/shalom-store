# SHALOM STORE · Plan de etapas

Cada etapa termina con: código revisado, pruebas automáticas, **APK generado por GitHub Actions** y explicación en español de lo que cambió.

| # | Etapa | Estado |
|---|---|---|
| 0 | Análisis, arquitectura, base de datos y proyecto base | ✅ Lista |
| 1 | Clientes y números de caja | ✅ Lista |
| 2 | Inventario | ✅ Lista |
| 3 | Modo Live y cajas | ✅ Lista |
| 4 | Pagos, deudas, entregas e historial | ✅ Lista |
| 5 | Gastos, costos, ganancias y reportes | ✅ Lista |
| 6 | Copias de seguridad y planillas | ✅ Lista |
| 7 | Usuarios, PIN y permisos (en el celular) | ✅ Lista |
| 8 | Cuentas y sincronización entre celulares (Firebase) | 🟡 Motor listo y probado · falta conectar Firebase |
| D | Rediseño visual de lujo (negro, oro y champagne) | ✅ Listo · ver [05 · Identidad visual](05-DISENO.md) |
| D2 | Rediseño premium: segunda vuelta, pantalla por pantalla | 🟡 En curso · pasos 1 a 4 de 9 listos |
| 9 | Pulido final y versión firmada | Pendiente (después de probar en celulares reales) |

> El orden cambió respecto del plan original: primero se hizo todo lo que funciona en un solo celular
> (ventas, cobros, gastos, copias y permisos) y la sincronización queda para cuando esté el proyecto de Firebase.

---

## Etapa 0 · Base del proyecto ✅
- Arquitectura (doc 01), base de datos (doc 02), sincronización, usuarios y copias (doc 03).
- Proyecto Android con Kotlin, Compose, Hilt y Room. Firma fija: cada APK nuevo se instala encima sin borrar datos.
- GitHub Actions: compila, corre las pruebas y publica el APK en **Releases → "ultima-version"**.

## Etapa 1 · Clientes y números de caja ✅
- Alta, edición, bloqueo y baja lógica de clientes: foto (cámara o galería), nombre, apodo, @ de TikTok, teléfono, dirección, notas.
- Número de caja automático y permanente (bloques por celular) y carga de clientes que ya tenían número.
- Buscador por número, nombre, apodo o @.

## Etapa 2 · Inventario ✅
- Categorías, prendas con código corto, foto y precio; talles y colores con stock calculado por movimientos.
- Ingresos de mercadería con costo (privado), ajustes con motivo, alerta de stock bajo.
- Eliminar prendas (desde la ficha o manteniendo apretada la tarjeta): sale del inventario y del Modo Live,
  las ventas y reportes anteriores no cambian, el stock que tenía queda en cero con un ajuste y queda en el registro.
  No se puede mientras tenga prendas apartadas en alguna caja. Para dejar de venderla un tiempo: "Pausar".

## Etapa 3 · Modo Live y cajas ✅
- Iniciar y finalizar lives. Pantalla rápida: caja → código → talle/color → apartado.
- Cajas acumuladas entre lives, cancelaciones que devuelven stock, resumen de cada live.

## Etapa 4 · Pagos, deudas, entregas e historial ✅
- Pagos parciales (efectivo, transferencia, etc.), reintegros y anulaciones con motivo.
- Saldo por cliente, deudores, cajas vencidas, recordatorio por WhatsApp.
- Entregas (retira, envío, punto de encuentro), devoluciones e historial completo.

## Etapa 5 · Gastos, costos, ganancias y reportes ✅
- Gastos por categoría. Ganancia con costo promedio (los costos solo los ve quien tiene permiso).
- Reportes por período: ventas, cobrado, prendas más vendidas, lives, stock bajo.

## Etapa 6 · Copias de seguridad y planillas ✅
- Copia automática diaria en el celular (quedan las últimas 7) y copia manual.
- “Guardar en…” (Google Drive o cualquier carpeta) y “Compartir” (WhatsApp, mail).
- Restaurar con vista previa y copia de resguardo previa. Planillas CSV para Excel / Google Sheets.

## Etapa 7 · Usuarios, PIN y permisos (en el celular) ✅
- Perfiles con PIN: el dueño/a activa los perfiles con su PIN y recibe un **código de recuperación**.
- Empleados con rol (Administrador/a, Encargado/a, Vendedor/a o Personalizado) y permisos sueltos.
- Los permisos se aplican en las pantallas **y** al guardar (un botón oculto no alcanza para saltearlos).
- Registro de cambios: quién anuló un pago, cambió un precio, ajustó stock, restauró una copia…

## Rediseño visual (D) ✅
Pedido: identidad de **lujo tecnológico y boutique internacional**, sin cambiar funciones ni arquitectura.
- **Parte 1 · Identidad y base:** paleta negro/oro/champagne siempre oscura, tipografías Italiana, Gloock y Outfit,
  41 íconos propios, monograma (también ícono de la app y del arranque), bienvenida animada, barra inferior
  propia, transiciones, pantalla de perfiles y PIN con teclado redondo.
- **Parte 2 · Inicio, clientes e inventario:** tablero con vendido hoy y tendencia de 7 días, tarjetas de clientes con
  saldo, ficha con avance de pago, vidriera de prendas con fotos 4:5 y ficha con portada grande.
- **Parte 3 · Live, pagos y deudas:** estudio del live con pulso y reloj, pasos numerados y sugerencias con foto;
  caja, pagos e historial con selector dorado; cobranzas con resumen y recordatorio por WhatsApp.
- **Parte 4 · Gastos, ganancias, usuarios y ajustes:** columnas de ventas por hora/día/mes, ganancia y barras por
  categoría; menú Más, ajustes, equipo, registro en línea de tiempo, copias y formularios.
- Consulta nueva de ventas por fecha (sin cambiar tablas: la base sigue en la versión 1) y reglas de agrupado con pruebas.
- Capturas automáticas en un emulador de GitHub Actions con una tienda de muestra (Android 14 y 11).
- Arreglo: "Cambiar de usuario" ya no puede quedar pisado por una actualización atrasada de la sesión.

## Rediseño premium (D2) 🟡
Pedido: que la app se vea como una aplicación comercial de lujo (negro profundo, dorado metálico y champagne),
**sin perder ninguna función**, sin cambiar reglas del negocio ni la base de datos y paso a paso, con aprobación del plan.

| Paso | Qué se hace | Estado |
|---|---|---|
| 1 | Análisis del proyecto y propuesta | ✅ Aprobado el 20/12/2026 |
| 2 | Piezas base (campos, ventanas, interruptores, casillas, avisos y menús) e Inicio nuevo | ✅ Versión 0.8.2 |
| 3 | Inventario y prendas | ✅ Versión 0.8.3 |
| 4 | Clientes y cajas (con el aviso de cajas vencidas en el Inicio) | ✅ Versión 0.8.4 |
| 5 | Modo Live | Pendiente |
| 6 | Pagos, deudas y entregas (con la pantalla nueva "Entregas y envíos") | Pendiente |
| 7 | Gastos, reportes y configuración (sincronización y preferencias) | Pendiente |
| 8 | Unificar detalles visuales y animaciones | Pendiente |
| 9 | Pruebas completas y compilación final | Pendiente |

**Paso 2 · Piezas base e Inicio (0.8.2)**
- Campos de texto de la casa: rótulo arriba en mayúsculas espaciadas y caja oscura que se enciende en oro al escribir
  (también el buscador, los selectores y los campos de PIN). Así cambian todos los formularios de una vez.
- Las 15 ventanas emergentes (cobrar, entregar, devolución, ingreso de mercadería, ajuste de stock, gasto, cliente nuevo
  en el live, PIN, recuperación, copias y confirmaciones) pasan a una sola ventana de la casa: tarjeta oscura con filo
  dorado, título en Gloock, botones dorados y coral para lo que no se puede deshacer.
- Interruptores, casillas y opciones propios; avisos propios (tarjeta que flota abajo); menús oscuros con íconos.
- Inicio: accesos rápidos arriba de todo; **ganancia del mes** (solo para quien puede ver ganancias, igual que en
  Reportes); **pedidos de hoy** (clientes que compraron hoy); **clientes activos** (compraron en los últimos 30 días);
  "Por agotarse" como tarjeta; **actividad reciente** (apartados, pagos y entregas; tocando uno se abre la ficha).
  Los pagos de la actividad solo los ve quien cobra o mira reportes.
- Datos: dos lecturas nuevas (clientes que compraron y actividad reciente), sin tocar tablas: la base sigue en la versión 1.
- Pruebas nuevas: actividad reciente y "hace cuánto" (87 pruebas en total). Capturas nuevas: actividad, ventana de cobro,
  cliente nuevo y permisos; la tienda de muestra suma un envío.

**Paso 3 · Inventario y prendas (0.8.3)**
- Vidriera: cada prenda lleva su **código como etiqueta de diseñador** sobre la foto y el **estado del stock**
  ("5 en stock", "Quedan 2", "Agotada", "Pausada"; en ámbar si se agotó algún talle o color). Las pausadas y agotadas
  se ven apenas apagadas. Abajo: nombre, talles ("S · M · L", "36 a 46" o "Talle único") y **puntos con el color real**.
- Filtro **"Poco stock"** junto a las categorías: agotadas, con 2 unidades o menos, o con algún talle o color agotado.
- Ficha: etiqueta del código y estado en la portada; **grilla talle × color** con el stock de cada combinación
  (ámbar si queda una, coral si no hay; se desliza de costado si hay muchos talles); tocando un número se ajusta.
- **Ajuste de stock** nuevo: se pone cuántas hay ahora (escribiendo o con − y +) y la app calcula cuántas se suman o restan;
  motivos frecuentes con un toque (Recuento, Falla, Pérdida, Apareció, Regalo o canje).
- **Ingreso de mercadería** con un contador por talle y color, cuántas hay de cada una y el total que entra.
- Formulario de prenda por secciones (foto, la prenda, precio, talles, colores, descripción); los colores muestran su punto.
- Datos: el resumen de cada prenda trae sus talles y colores (lectura nueva; las tablas no cambian: la base sigue en la versión 1).
- Reglas nuevas con pruebas: estado del stock, orden de los talles y colores reales de las prendas (93 pruebas en total).

**Paso 4 · Clientes y cajas (0.8.4)**
- Lista de clientes: filtros **Todos, Deben, Caja abierta y Bloqueados**, cada uno con su cantidad; arriba, cuántos son
  y, en "Deben", el total adeudado (solo para quien cobra o mira reportes). Cada tarjeta empieza con el **número de caja
  en grande**; abajo del nombre va “apodo” · @tiktok y a la derecha lo que debe, su saldo a favor o "Al día".
- Ficha: tarjeta con la foto y la **medalla de la caja**, nombre, apodo y @ (tocándolo se abre su perfil de TikTok) y
  un **resumen de compras**: prendas, lives en los que compró y última compra. Si está bloqueado, un aviso explica que
  no se le puede apartar y trae el botón para desbloquearlo.
- Caja: cada prenda con su **foto**, el nombre y, abajo, talle y color con su punto.
- **Historial de compras**: agrupado por live (o por día, si fue fuera del live), con el estado de hoy de cada prenda
  (en la caja, entregada, cancelada o devuelta; las que no suman se ven tachadas) y las entregas y envíos.
- Formulario de cliente por secciones (foto, número de caja, quién es, contacto y envíos, notas); el @ de TikTok avisa
  mientras se escribe si tiene algún carácter que no va.
- **Aviso de cajas vencidas en el Inicio** (para quien cobra): cuántas cajas pasaron el plazo para pagar; tocándolo,
  Cobranzas abre con el filtro **Vencidas**. Cada caja vencida dice hace cuántos días está abierta.
- Datos: las prendas de la caja traen la foto de la prenda (lectura nueva; las tablas no cambian: la base sigue en la versión 1).
- Reglas nuevas con pruebas: filtros de clientes, resumen de compras, historial por live, cajas vencidas y nombre de la
  prenda separado del talle y color (100 pruebas en total). La tienda de las capturas suma un live de hace 9 días.

## Etapa 8 · Cuentas y sincronización entre celulares
**Parte 1 · Motor de sincronización ✅** (no necesita Firebase)
- Sube lo pendiente de cada celular y baja lo que cambiaron los demás, por tandas, sin perder filas.
- Reglas de mezcla por tabla: último cambio gana (clientes, prendas del inventario…), los borrados no se deshacen,
  movimientos y auditoría solo se agregan, los pagos anulados quedan anulados, el estado de una prenda solo avanza.
- "Entregada en un celular y cancelada en otro" queda marcado como conflicto para que lo decida una persona.
- Probado con dos celulares simulados trabajando sin conexión (13 situaciones) y el SQL probado sobre la base real.

**Parte 2 · Conectar Firebase** (necesita que crees el proyecto gratis; te guío paso a paso)
- Ingreso con cuenta, crear la tienda e invitar empleados con código; cada uno en su celular.
- Conexión del motor con Cloud Firestore, tiempo real durante el live y sincronización en segundo plano.
- Reserva de bloques de números de caja en la nube, fotos, pantalla de conflictos e indicador de estado.
- Publicar las reglas de seguridad de Firestore. Los perfiles con PIN siguen sirviendo para un celular compartido.

## Etapa 9 · Pulido final
- Ajustes según lo que encuentres usándola en el live, pruebas con varios celulares, detalles visuales.
- Firma de versión final (la clave nunca se sube al repositorio).

---

### Importante sobre los datos
- Desde esta versión, **cada cambio en la base de datos se hace con migración**: actualizar la app no borra nada.
- La primera compilación real la hace GitHub Actions. Usá la app unos días con **datos de prueba**;
  cuando veas que todo anda bien, empezá con datos reales y guardá copias en Google Drive con “Guardar en…”.
- Hasta la etapa 8, cada celular tiene sus propios datos (no se comparten entre celulares).
