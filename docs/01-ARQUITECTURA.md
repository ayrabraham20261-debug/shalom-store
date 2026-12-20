# SHALOM STORE · Arquitectura

Sistema de ventas e inventario de ropa para transmisiones en vivo de TikTok.
Funciona en varios celulares Android a la vez, **con y sin internet**.

> Documento vivo: se actualiza al cerrar cada etapa. Ver también
> [02 · Base de datos](02-BASE-DE-DATOS.md), [03 · Sincronización, usuarios y copias](03-SINCRONIZACION-Y-USUARIOS.md)
> y [04 · Plan de etapas](04-PLAN-DE-ETAPAS.md).

---

## 1. Decisiones principales

| Tema | Decisión | Por qué |
|---|---|---|
| Plataforma | Android nativo: **Kotlin + Jetpack Compose (Material 3)** | Es el estándar actual de Android: rápido, acceso completo a cámara, archivos y tareas en segundo plano. |
| Organización del código | **Capas UI → Dominio → Datos** (MVVM + Clean Architecture), flujo de datos en un solo sentido | Cada parte se cambia sin romper las otras. Se puede crecer por etapas sin rehacer. |
| Base de datos en el celular | **Room (SQLite)** como *fuente de verdad* | Las pantallas leen siempre del celular: la app anda igual sin internet y responde al instante. |
| Nube | **Firebase Authentication + Cloud Firestore** | Gratis para el tamaño de una tienda, cambios en tiempo real entre celulares y reglas de seguridad del lado del servidor. |
| Sincronización | **Motor propio "offline-first"**: cambios pendientes + descarga incremental + escucha en tiempo real | Control total sobre los casos delicados: stock, números de caja, pagos. |
| Tareas en segundo plano | **WorkManager** | Sincroniza y hace copias aunque la app esté cerrada, cuidando la batería. |
| Inyección de dependencias | **Hilt** | Estándar de Android para conectar las piezas de forma ordenada y probable. |
| Navegación | **Navigation Compose con rutas tipadas** | Pantallas conectadas sin errores de texto. |
| Dinero | **Enteros en centavos (Long)**, nunca decimales | Evita errores de redondeo en saldos y deudas. |
| Identificadores | **UUID creados en el celular** | Se pueden crear registros sin internet sin chocar con otros celulares. |
| Borrado | **Lógico** (`deleted = true`), nunca físico | El borrado también se sincroniza, queda auditado y se puede deshacer. |
| Compilación | **GitHub Actions** genera el APK en cada cambio | No hace falta una computadora potente: el APK se baja desde el celular. |

## 2. Capas

```mermaid
flowchart TB
  subgraph UI["Presentación (Jetpack Compose)"]
    P[Pantallas] --> VM[ViewModels<br/>estado con StateFlow]
  end
  subgraph DOM["Dominio (Kotlin puro, sin Android)"]
    UC[Casos de uso<br/>RegistrarApartado, RegistrarPago,<br/>AsignarNumeroDeCaja...] --> RI[Interfaces de repositorios]
  end
  subgraph DATA["Datos"]
    R[Repositorios] --> ROOM[(Room / SQLite<br/>fuente de verdad)]
    SYNC[Motor de sincronización<br/>WorkManager] --> ROOM
    SYNC <--> FS[(Cloud Firestore)]
    AUTH[Firebase Auth]
    BK[Copias de seguridad] --> ROOM
  end
  VM --> UC
  UC --> RI
  RI -. implementa .-> R
```

Reglas que no se rompen:

1. **La UI nunca habla con Firebase.** Todo pasa por repositorios.
2. **Room es la fuente de verdad.** Las pantallas observan Room; la nube solo alimenta a Room.
3. **El motor de sincronización es el único que escribe en Firestore.**
4. **El dominio no conoce Android**: se puede probar con tests rápidos.

## 3. Estructura del proyecto

```
app/src/main/java/com/shalomstore/app/
├── ShalomApp.kt              ← arranque de la app (Hilt) y copia diaria automática
├── MainActivity.kt
├── core/
│   ├── modelo/               ← permisos, roles y estados (enums del negocio)
│   └── util/                 ← Dinero (centavos), Textos, Ids, Fechas, Teléfonos, Csv, Pin
├── data/
│   ├── local/                ← Room: base de datos, entidades, DAOs, vistas
│   ├── servicios/            ← sesión y PIN, permisos (Guardia), sellos, auditoría, fotos
│   ├── copias/               ← copias de seguridad (.zip), copia diaria y planillas CSV
│   ├── repositorio/          ← implementaciones de repositorios
│   ├── remoto/               ← (etapa 8) Firestore
│   └── sync/                 ← (etapa 8) motor de sincronización
├── domain/
│   ├── modelo/               ← modelos que usan las pantallas
│   ├── repositorio/          ← interfaces
│   └── reglas/               ← reglas del negocio en Kotlin puro, con pruebas automáticas
├── di/                       ← módulos de Hilt
└── ui/
    ├── RaizApp.kt            ← bienvenida animada, pantalla de PIN o la app, según quién la usa
    ├── tema/                 ← identidad visual: paleta negro y oro, tipografías, íconos propios, logo
    ├── navegacion/           ← rutas, barra inferior propia y transiciones
    ├── componentes/          ← piezas comunes (tarjetas, botones, gráficos, campos, diálogos, fotos)
    └── bienvenida/ inicio/ acceso/ clientes/ inventario/ live/ cobranzas/ finanzas/ usuarios/ ajustes/
```

## 4. Módulos de la app

| Módulo | Qué resuelve | Etapa |
|---|---|---|
| Clientes y cajas | Número de caja **único y permanente**, foto, nombre, apodo, @ de TikTok, teléfono y dirección. Búsqueda por número, nombre o @. | 1 |
| Inventario | Prendas, categorías, talles, colores, precios, stock por movimientos, ingresos de mercadería. | 2 |
| Modo Live | Pantalla rápida para usar durante la transmisión: caja → prenda → talle/color → apartado. | 3 |
| Cajas | Prendas apartadas que se **acumulan entre transmisiones** hasta la entrega. | 3 |
| Pagos y deudas | Pagos parciales, saldo calculado solo, entregas y envíos, historial de compras. | 4 |
| Usuarios y permisos | Dueño/a, administradores y empleados con permisos por función. | 5 |
| Sincronización | Varios celulares trabajando juntos, con y sin internet. | 6 |
| Gastos y ganancias | Gastos, costo de lo vendido, ganancia por período y por live, reportes. | 7 |
| Copias de seguridad | Automáticas, manuales, a Google Drive y restauración. | 8 |

## 5. Cómo se usa en un live (flujo principal)

1. Se abre una **transmisión** en Modo Live.
2. Una clienta comenta. Se la busca por **número de caja** o **@usuario** (o se la crea en segundos: el número se asigna solo).
3. Se elige la prenda por **código**, talle y color → queda **APARTADA** en su caja y se descuenta del stock.
4. Las prendas se **acumulan** en la caja entre lives.
5. La clienta paga todo o una parte: el **saldo** se calcula solo.
6. Se arma la **entrega o envío**: las prendas pasan a **ENTREGADAS**.

## 6. Escalabilidad

- **Varias tiendas** desde el diseño: en la nube todo cuelga de `/tiendas/{id}`. Mañana se puede sumar otra marca o sucursal.
- **Índices** en todas las columnas de búsqueda y listas paginadas para miles de clientes y prendas.
- **Fotos desacopladas**: se cambian de servicio sin tocar pantallas (ver doc 03).
- **Un módulo Gradle con paquetes separados** por ahora: compila más rápido en GitHub Actions. Cuando crezca se separa en módulos (`:core:database`, `:core:sync`, `:feature:live`…) sin cambiar la lógica.

## 7. Versiones fijadas

Estables y probadas entre sí (`gradle/libs.versions.toml`). Se actualizan en una etapa dedicada, nunca a mitad de una funcionalidad.

| Herramienta | Versión |
|---|---|
| Gradle | 8.10.2 |
| Android Gradle Plugin | 8.7.3 |
| Kotlin / KSP | 2.0.21 / 2.0.21-1.0.25 |
| Compose BOM | 2024.10.01 |
| Room | 2.6.1 |
| Hilt | 2.52 |
| Navigation Compose | 2.8.4 |
| Android mínimo / objetivo | 8.0 (API 26) / API 35 |
| Java | 17 |

## 8. Reglas de trabajo

- No se eliminan ni reemplazan archivos sin revisar primero el proyecto.
- Cada etapa termina con un **APK compilado por GitHub Actions** y la explicación de avances en español.
- Desde la primera versión instalada, **todo cambio de la base de datos lleva migración**: nunca se pierden datos al actualizar.
