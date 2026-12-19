# SHALOM STORE

Sistema de ventas e inventario de ropa para transmisiones en vivo de TikTok.
App Android profesional: funciona **con y sin internet** y en **varios celulares a la vez**.

## Estado

**Etapa 0 lista:** arquitectura, base de datos y proyecto base.
Avance completo en el [plan de etapas](docs/04-PLAN-DE-ETAPAS.md).

## Bajar el APK al celular

1. En este repositorio entrá a **Releases → ultima-version** y tocá `ShalomStore.apk`.
   Enlace fijo a la última versión: `https://github.com/<cuenta>/shalom-store/releases/latest/download/ShalomStore.apk`
2. Instalalo (Android puede pedir permiso para "instalar apps desconocidas").
3. Las versiones nuevas se instalan **encima** de la anterior, sin borrar los datos.

## Documentación

| Documento | Contenido |
|---|---|
| [01 · Arquitectura](docs/01-ARQUITECTURA.md) | Tecnología, capas, módulos y decisiones |
| [02 · Base de datos](docs/02-BASE-DE-DATOS.md) | Tablas, campos, cálculos y estructura en la nube |
| [03 · Sincronización, usuarios y copias](docs/03-SINCRONIZACION-Y-USUARIOS.md) | Online/offline, varios celulares, números de caja, permisos, fotos y copias de seguridad |
| [04 · Plan de etapas](docs/04-PLAN-DE-ETAPAS.md) | Qué se hace en cada etapa y en qué estado está |

## Tecnología

Kotlin · Jetpack Compose (Material 3) · Hilt · Room (SQLite) · Firebase Authentication + Cloud Firestore (desde la etapa 5) · WorkManager · GitHub Actions.

## Compilación

- **Automática:** cada cambio en `main` dispara GitHub Actions (`.github/workflows/android.yml`): compila, corre las pruebas y publica el APK en Releases.
- **En una computadora:** `./gradlew assembleDebug` (requiere JDK 17 y Android SDK).

## Estructura

```
app/                 código de la app (ver docs/01-ARQUITECTURA.md)
docs/                arquitectura, base de datos, sincronización y plan
firebase/            reglas de seguridad de Firestore (borrador)
keystore/            firma de las versiones de prueba (no es la firma final)
gradle/              versiones fijadas de todas las herramientas
```
