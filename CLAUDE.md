# Instrucciones para trabajar en SHALOM STORE

## Forma de trabajo
- Explicar siempre los avances **en español** (Argentina), claro y sin tecnicismos innecesarios.
- Trabajar **por etapas** según `docs/04-PLAN-DE-ETAPAS.md`. Al cerrar una etapa, actualizar ese plan y los docs afectados.
- **No eliminar ni reemplazar archivos sin revisar primero el proyecto.** Antes de cambiar algo, leer `docs/01` a `docs/03`.
- Cada etapa termina con el APK compilado en GitHub Actions (en verde) y una explicación de qué probar.
- Pruebas: `app/src/test` (JUnit 4). Las reglas de negocio van en `domain/reglas` en Kotlin puro para poder probarlas.
- Todo se compila en GitHub Actions: no se depende de una computadora local.

## Reglas de código (no negociables)
- Kotlin + Jetpack Compose + Material 3. MVVM con capas `ui` → `domain` → `data`. Hilt para dependencias.
- **Room es la fuente de verdad.** La UI nunca usa Firebase directamente; solo `data/sync` escribe en Firestore.
- Sincronización: `MotorSync` trabaja con `AlmacenSync` (Room, `AlmacenSyncRoom`) y `ServidorRemoto` (Firestore en la etapa 8).
  Las reglas de mezcla están en `ReglasSync` (Kotlin puro, con pruebas). Una tabla nueva que se sincroniza va en `TablasSync`
  y necesita las columnas de `SyncMeta`.
- **Dinero:** `Long` en centavos (`core/util/Dinero.kt`). Nunca `Double` ni `Float` para montos.
- **Ids:** `Ids.nuevo()` (UUID). Variantes: `Ids.variante(productoId, talle, color)`.
- Toda entidad sincronizable lleva `@Embedded val sync: SyncMeta`. Toda escritura local usa `SyncMeta.nuevo(...)` o `.modificado(...)` (sube la versión y queda `PENDIENTE`).
- **Borrado lógico** con `SyncMeta.borrado(...)`. Los pagos se anulan, nunca se borran.
- Tablas de solo agregar: `pagos`, `movimientos_stock`, `gastos`, `auditoria` (y las altas de `items_caja`).
- Stock y saldos salen de las vistas `vista_stock_variantes` y `vista_saldo_clientes`. Nunca guardar stock a mano.
- Los enums se guardan **por nombre** en la base: no renombrar constantes existentes.
- Sin `@ForeignKey` en Room: la sincronización puede traer hijos antes que padres.
- Número de caja: único y permanente. Nunca se reasigna ni se reutiliza.
- Costos (`ingresos_stock`, `costos_productos`) solo con el permiso `VER_COSTOS_Y_GANANCIAS`.
- **Permisos dos veces:** la pantalla oculta lo que no corresponde y el repositorio llama a `guardia.exigir(Permiso.X)` antes de escribir. Toda escritura nueva necesita su control.
- La sesión sale de `SesionRepositorio.actual()`. Sin perfiles es `Sesion.DUENO_LOCAL`; bloqueado es `Sesion.SIN_ACCESO` (sin permisos).
- PIN y códigos de recuperación solo con `core/util/Pin.kt` (PBKDF2). Nunca guardar ni mostrar un PIN en texto.
- Copias: el formato vive en `data/copias/FormatoCopia.kt` (Kotlin puro, con pruebas). Si cambia, subir `FORMATO`.
- Textos de la app en español rioplatense.

## Diseño (ver `docs/05-DISENO.md`)
- Siempre oscuro: colores de `Paleta`/`Degradados`, tipografías de `Fuentes`/`Estilos`. No usar colores sueltos.
- Íconos solo de `IconosShalom` (trazo fino 1,5 sobre 24×24). No usar `Icons.*` de Material.
- Pantallas con `PantallaPrincipal`/`PantallaInterna`; tarjetas `TarjetaShalom`; acciones `BotonDorado`/`BotonContorno`
  (`BotonPeligro` para lo que no se deshace).
- Campos con `CampoTexto`/`CampoDinero`/`CampoBusqueda`/`SelectorOpciones`/`CampoPin`; ventanas con `DialogoShalom`
  (o `DialogoConfirmar`/`DialogoTexto`); menús con `MenuShalom`; `InterruptorShalom`, `CasillaShalom`, `FilaOpcion`.
  No usar `AlertDialog`, `OutlinedTextField`, `Switch`, `Checkbox` ni `RadioButton` de Material.
- Número de caja: `InsigniaCaja` en listas y `MedallaCaja` cuando tiene que verse en grande. Montos en listas con `Dinero.limpio`.
- Prendas: código con `EtiquetaCodigo`, stock con `PildoraStock` (estado de `ReglasInventario.estadoStock`), colores reales
  solo desde `core/util/ColoresDePrenda.kt` (`PuntoDeColor`), cantidades con `ContadorShalom`.
- Gráficos con `Graficos.kt`: una serie por gráfico, valores al tocar, barras ordenadas en vez de tortas.
- Rediseñar = cambiar la vista: no tocar view models, reglas ni base de datos salvo que haga falta un dato nuevo.

## Base de datos
- Versión actual: **1** (`ShalomDatabase.VERSION`). Room exporta el esquema en `app/schemas/`.
- Ya hay versiones instaladas: cada cambio de tablas = `VERSION` + 1 y su migración. **Nunca** `fallbackToDestructiveMigration`.
- Las copias guardan la versión de la base; no se restaura una copia de una versión más nueva.

## Compilación y firma
- Versiones fijadas en `gradle/libs.versions.toml` (Gradle 8.10.2, AGP 8.7.3, Kotlin 2.0.21, KSP 2.0.21-1.0.25). No actualizar a mitad de una etapa.
- CI: `.github/workflows/android.yml` corre `./gradlew assembleDebug testDebugUnitTest` y publica `ShalomStore.apk` en Releases (`ultima-version`).
- Firma de prueba fija en `keystore/debug.keystore` (contraseña `android`): permite instalar encima sin perder datos.
- La clave de la versión final **nunca** se sube al repositorio.
