# SHALOM STORE · Identidad visual

Lujo tecnológico y boutique internacional: **negro profundo, oro metálico y champagne**.
Todas las pantallas usan las mismas piezas, así la app se siente una sola cosa.

## Colores (`ui/tema/Colores.kt`)

| Uso | Nombre en el código | Color |
|---|---|---|
| Fondo | `Paleta.Negro` / `NegroProfundo` | #08080A / #050506 |
| Tarjetas | `Degradados.tarjeta` (#17171B → #0E0E11) con `Degradados.bordeTarjeta` (filo dorado que se apaga) | |
| Oro | `Paleta.Oro` · `OroClaro` · `OroOscuro` · `Bronce` | #C9A54C · #E8D3A2 · #8C6A2F · #9E7A35 |
| Champagne (brillos, cifras) | `Paleta.Champagne` | #F1E3C6 |
| Texto | `Paleta.Marfil` · `TextoSecundario` · `TextoTenue` | #F3EEE6 · #A39E95 · #6F6A62 |
| Estados | `Jade` (pagado, entra) · `Coral` (debe, sale) · `Ambar` (aviso) · `RojoLive` (en vivo) | |

La app es **siempre oscura** (no cambia con el modo claro del celular).
El dorado metálico se pinta con `Degradados.oro` / `oroHorizontal` (`Modifier.dorado()` sirve para textos e íconos).

## Tipografías (licencia SIL OFL, copias en `assets/licencias`)

- **Italiana**: marca y títulos grandes (SHALOM, "Clientes", "Hola, Abigail").
- **Gloock**: cifras y destacados (montos, número de caja, stock).
- **Outfit**: todo el resto. Los rótulos chicos van en mayúsculas espaciadas (`Estilos.rotulo`).

## Íconos y logo

- `ui/tema/IconosShalom.kt`: 42 íconos propios de trazo fino (1,5 sobre 24×24, puntas redondeadas).
  **No se usan los íconos de Material**: si falta uno, se agrega acá con el mismo trazo.
- `ui/tema/Logo.kt`: monograma (doble anillo dorado con la "S") y la marca escrita.
  El mismo dibujo es el ícono de la app (`res/drawable/ic_launcher_*`), con versión monocromática.

## Piezas para armar pantallas (`ui/componentes`)

| Pieza | Para qué |
|---|---|
| `PantallaPrincipal` / `PantallaInterna` | Fondo de lujo, título en Italiana, botón redondo para volver |
| `TarjetaShalom` (`destacada` = brillo dorado) · `TarjetaOro` | Tarjetas con profundidad y borde sutil; se achican al tocarlas |
| `BotonDorado` · `BotonContorno` · `BotonPeligro` · `BotonFlotanteDorado` · `BotonRedondo` | Acción principal, secundaria, la que no se deshace (coral), flotante y de barra |
| `Rotulo` · `TextoDorado` · `CifraAnimada` | Rótulos espaciados, texto en oro, montos que "cuentan" |
| `Pildora` · `ChipFiltro` · `SelectorSegmentos` | Estados (stock, vencida, bloqueado), filtros (pueden llevar la `cantidad` al final) y pestañas |
| `InsigniaCaja` · `MedallaCaja` | Número de caja: etiqueta chica con borde dorado (listas) o medalla grande con "CAJA" arriba y el número en Gloock (ficha y formulario) |
| `IconoEnCirculo` · `AtajoRedondo` · `TarjetaIndicador` | Íconos con aro dorado, accesos rápidos e indicadores del tablero |
| `FotoPrenda` · `FotoCuadrada` · `FotoRedonda` | Fotos de prendas (4:5) y de clientes con anillo dorado |
| `LineaTendencia` · `ColumnasVentas` · `BarrasRanking` | Gráficos: tendencia, ventas por hora/día/mes (se tocan) y rankings |
| `PulsoEnVivo` · `BarraAvance` · `Modifier.aparecer()` | Punto rojo que late, avance de pago, entradas escalonadas |

### Campos, ventanas y avisos (`Campos.kt` y `Ventanas.kt`)

| Pieza | Cómo se ve |
|---|---|
| `CampoTexto` · `CampoDinero` · `CampoPin` | Rótulo arriba en mayúsculas espaciadas y caja oscura de esquinas suaves; al escribir se aclara y el borde pasa a oro (coral si hay un error). Los montos llevan el "$" en Gloock dorado |
| `CampoBusqueda` · `SelectorOpciones` | Buscador en píldora con lupa dorada y cruz para borrar; selector que se ve como campo y abre el menú de la casa |
| `InterruptorShalom` · `CasillaShalom` · `OpcionShalom` (`FilaOpcion`, `FilaCasilla`) | Cápsula que se llena de oro; casilla que se llena de oro con tilde; aro que se vuelve dorado con un punto de oro |
| `DialogoShalom` · `DialogoConfirmar` · `DialogoTexto` | Ventana: tarjeta un escalón más clara con filo dorado, ícono en aro, título en Gloock, filete y botones de la casa (uno al lado del otro si los textos son cortos) |
| `MenuShalom` · `OpcionMenu` | Menú oscuro redondeado, con ícono dorado (coral para eliminar) y tilde en la opción elegida |
| `AvisoShalom` | Aviso que flota abajo con filo dorado; si el mensaje empieza con ✔ lleva un círculo dorado con tilde |
| `ContadorShalom` | Número en Gloock entre un botón − y uno + (también se escribe): stock e ingresos de mercadería |

### Prendas (`Prendas.kt`)

| Pieza | Cómo se ve |
|---|---|
| `EtiquetaCodigo` | El código como etiqueta de ropa de diseñador: negro translúcido, filo dorado y un ojalito de oro |
| `PildoraStock` | "5 en stock" (champagne), "Quedan 2" o algún talle agotado (ámbar), "Agotada" (coral), "Pausada" (gris) |
| `PuntoDeColor` · `PuntosDeColor` | Puntos con el color real de la prenda; si el color no se conoce, un aro vacío |
| `ChipFiltro` (con `icono` o `punto`) | El filtro "Poco stock" lleva el aviso ámbar; los colores del formulario, su punto |

Los colores reales de las prendas ("Bordó", "Gris melange", "Azul marino") salen solo de `core/util/ColoresDePrenda.kt`:
no son colores de la marca, muestran cómo es la ropa.

### Clientes y cajas

- **Lista:** cada tarjeta empieza con una franja apenas dorada con el número de caja en grande (filo de oro a la derecha),
  después la foto, el nombre y, abajo, “apodo” · @tiktok; a la derecha, lo que debe (coral), su saldo a favor (verde)
  o "Al día". Filtros: Todos, Deben, Caja abierta y Bloqueados, cada uno con su cantidad.
- **Ficha:** tarjeta con la foto y la `MedallaCaja` arriba; nombre en Italiana, apodo y @ (se toca para abrir su perfil
  de TikTok) y tres datos: prendas, lives y última compra. Si está bloqueado, un aviso con el botón para desbloquear.
- **Prendas de la caja e historial:** foto chica de la prenda, nombre y, abajo, talle y color con su punto.
  El historial agrupa por live (o por día fuera del live) con la píldora del estado de hoy de cada prenda
  (En la caja, Entregada, Cancelada o Devuelta; las que ya no suman se ven tachadas) y las entregas.
- Montos en listas: `Dinero.limpio` (sin ",00" cuando no hay centavos, exacto cuando los hay).

## Movimiento

- Bienvenida: el anillo se dibuja, aparece la "S", un reflejo la cruza y se escribe SHALOM STORE (≈2 s, se saltea tocando).
- Entre pestañas la pantalla se funde; al entrar a una ficha se desliza apenas desde el costado.
- Las listas aparecen escalonadas; los montos cuentan hasta su valor; el live tiene pulso y reloj.
- Las ventanas aparecen con un leve acercamiento; los campos se encienden en oro mientras se escribe;
  interruptores, casillas y opciones cambian con una transición corta.

## Gráficos

Una sola serie por gráfico, marcas finas en oro sobre negro, grilla casi invisible y el valor elegido
escrito arriba (se toca otra columna para verlo). Para comparar partes se usan barras ordenadas
(no tortas), todas desde la misma línea.

## Fotos

La app muestra las fotos reales de las prendas que se cargan con la cámara o la galería.
Sin foto, aparece una percha dorada sobre negro. Las fotos de las capturas automáticas son
ilustraciones de muestra que viajan solo en la prueba (no van dentro de la app).

## Capturas automáticas

En las ramas de trabajo, GitHub Actions instala la app en un emulador, carga una tienda de muestra
con los repositorios reales (`app/src/androidTest/.../DatosDeMuestra.kt`) y saca una captura de cada
pantalla (`CapturasTest.kt`). Quedan como artefacto "capturas-N" de la ejecución.
