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
- **D1 · Identidad y base:** paleta negro/oro/champagne siempre oscura, tipografías Italiana, Gloock y Outfit,
  41 íconos propios, monograma (también ícono de la app y del arranque), bienvenida animada, barra inferior
  propia, transiciones, pantalla de perfiles y PIN con teclado redondo.
- **D2 · Inicio, clientes e inventario:** tablero con vendido hoy y tendencia de 7 días, tarjetas de clientes con
  saldo, ficha con avance de pago, vidriera de prendas con fotos 4:5 y ficha con portada grande.
- **D3 · Live, pagos y deudas:** estudio del live con pulso y reloj, pasos numerados y sugerencias con foto;
  caja, pagos e historial con selector dorado; cobranzas con resumen y recordatorio por WhatsApp.
- **D4 · Gastos, ganancias, usuarios y ajustes:** columnas de ventas por hora/día/mes, ganancia y barras por
  categoría; menú Más, ajustes, equipo, registro en línea de tiempo, copias y formularios.
- Consulta nueva de ventas por fecha (sin cambiar tablas: la base sigue en la versión 1) y reglas de agrupado con pruebas.
- Capturas automáticas en un emulador de GitHub Actions con una tienda de muestra (Android 14 y 11).
- Arreglo: "Cambiar de usuario" ya no puede quedar pisado por una actualización atrasada de la sesión.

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
