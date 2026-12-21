# SHALOM STORE

Sistema de ventas e inventario de ropa para transmisiones en vivo de TikTok.
App Android profesional: funciona **con y sin internet** y en **varios celulares a la vez**.

## Estado

**Etapas 0 a 7 listas:** clientes con número de caja, inventario con talles y colores, Modo Live,
cajas y apartados, pagos y deudas, entregas, gastos y ganancias, reportes, copias de seguridad,
planillas para Excel, y usuarios con PIN y permisos.

**Rediseño visual listo:** identidad de lujo en negro, oro y champagne en todas las pantallas
(logo, bienvenida animada, tablero con gráficos, vidriera de prendas con fotos, estudio del live).
Detalle en [05 · Identidad visual](docs/05-DISENO.md).

**Rediseño premium en curso (paso 4 de 9):** piezas de la casa en toda la app (campos, ventanas, interruptores,
avisos), Inicio nuevo con ganancia del mes, pedidos de hoy, clientes activos, actividad reciente y aviso de cajas
vencidas; inventario con estado del stock, filtro "Poco stock", grilla talle × color y ajustes con − y +;
clientes con filtros, número de caja destacado, resumen de compras e historial por live.

**Etapa 8 en curso:** el motor de sincronización entre celulares ya está programado y probado;
falta conectarlo con Firebase (hace falta crear el proyecto). Detalle en el [plan de etapas](docs/04-PLAN-DE-ETAPAS.md).

## Qué hace la app hoy

| Sección | Qué se puede hacer |
|---|---|
| **Inicio** | Lo vendido hoy con la tendencia de la semana, accesos rápidos, aviso de cajas vencidas, live en curso, ganancia del mes, pedidos de hoy, clientes activos, cajas abiertas, deuda total, stock por agotarse y actividad reciente |
| **Live** | Iniciar el live y apartar en segundos: número de caja → código → talle/color |
| **Clientes** | Lista con filtros (deben, caja abierta, bloqueados) y el número de caja bien visible; ficha con foto, apodo, @ de TikTok (abre su perfil), número de caja permanente, resumen de compras, caja con fotos de las prendas, pagos e historial por live con entregas y devoluciones |
| **Inventario** | Vidriera con fotos, código como etiqueta, estado del stock, talles y colores; filtro "Poco stock"; grilla talle × color; ingresos con costo y ajustes con − y +; pausar o eliminar prendas |
| **Más** | Cajas (con filtro de vencidas) y deudores, reportes y ganancias, gastos, copias, planillas, usuarios, registro de cambios, ajustes |

## Bajar el APK al celular

1. En este repositorio entrá a **Releases → ultima-version** y tocá `ShalomStore.apk`.
   Enlace fijo a la última versión: `https://github.com/ayrabraham20261-debug/shalom-store/releases/latest/download/ShalomStore.apk`
2. Instalalo (Android puede pedir permiso para "instalar apps desconocidas").
3. Las versiones nuevas se instalan **encima** de la anterior, sin borrar los datos.

## Documentación

| Documento | Contenido |
|---|---|
| [01 · Arquitectura](docs/01-ARQUITECTURA.md) | Tecnología, capas, módulos y decisiones |
| [02 · Base de datos](docs/02-BASE-DE-DATOS.md) | Tablas, campos, cálculos y estructura en la nube |
| [03 · Sincronización, usuarios y copias](docs/03-SINCRONIZACION-Y-USUARIOS.md) | Online/offline, varios celulares, números de caja, permisos, fotos y copias de seguridad |
| [04 · Plan de etapas](docs/04-PLAN-DE-ETAPAS.md) | Qué se hace en cada etapa y en qué estado está |
| [05 · Identidad visual](docs/05-DISENO.md) | Colores, tipografías, íconos, piezas de pantalla, gráficos y capturas automáticas |

## Tecnología

Kotlin · Jetpack Compose (Material 3) · Hilt · Room (SQLite) · WorkManager · GitHub Actions · Firebase Authentication + Cloud Firestore (etapa 8).

## Compilación

- **Automática:** cada cambio en `main` dispara GitHub Actions (`.github/workflows/android.yml`): compila, corre las pruebas y publica el APK en Releases.
- **En una computadora:** `./gradlew assembleDebug` (requiere JDK 17 y Android SDK).
- **Pruebas automáticas:** `./gradlew testDebugUnitTest` (reglas de negocio, dinero, copias de seguridad, PIN y permisos).
- **Capturas de pantalla:** en las ramas de trabajo, un emulador recorre la app con datos de muestra y guarda una captura de cada pantalla.

## Estructura

```
app/                 código de la app (ver docs/01-ARQUITECTURA.md)
docs/                arquitectura, base de datos, sincronización y plan
firebase/            reglas de seguridad de Firestore (borrador)
keystore/            firma de las versiones de prueba (no es la firma final)
gradle/              versiones fijadas de todas las herramientas
```
