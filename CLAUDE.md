# Instrucciones para trabajar en SHALOM STORE

## Forma de trabajo
- Explicar siempre los avances **en español** (Argentina), claro y sin tecnicismos innecesarios.
- Trabajar **por etapas** según `docs/04-PLAN-DE-ETAPAS.md`. Al cerrar una etapa, actualizar ese plan y los docs afectados.
- **No eliminar ni reemplazar archivos sin revisar primero el proyecto.** Antes de cambiar algo, leer `docs/01` a `docs/03`.
- Cada etapa termina con el APK compilado en GitHub Actions (en verde) y una explicación de qué probar.
- Todo se compila en GitHub Actions: no se depende de una computadora local.

## Reglas de código (no negociables)
- Kotlin + Jetpack Compose + Material 3. MVVM con capas `ui` → `domain` → `data`. Hilt para dependencias.
- **Room es la fuente de verdad.** La UI nunca usa Firebase directamente; solo `data/sync` escribe en Firestore.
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
- Textos de la app en español rioplatense.

## Base de datos
- Versión actual: **1** (`data/local/ShalomDatabase.kt`). Room exporta el esquema en `app/schemas/`.
- Hasta la etapa 6 (solo datos de prueba) se puede ajustar la versión 1.
- Desde la etapa 6: cada cambio de tablas = versión nueva + migración. **Nunca** `fallbackToDestructiveMigration`.

## Compilación y firma
- Versiones fijadas en `gradle/libs.versions.toml` (Gradle 8.10.2, AGP 8.7.3, Kotlin 2.0.21, KSP 2.0.21-1.0.25). No actualizar a mitad de una etapa.
- CI: `.github/workflows/android.yml` corre `./gradlew assembleDebug testDebugUnitTest` y publica `ShalomStore.apk` en Releases (`ultima-version`).
- Firma de prueba fija en `keystore/debug.keystore` (contraseña `android`): permite instalar encima sin perder datos.
- La clave de la versión final **nunca** se sube al repositorio.
