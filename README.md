# PizzeriaApp – Avanzando hacia Android Studio (PMY2201, Semana 6)

**Estudiante:** Karla Santibáñez Gutiérrez
**Actividad:** sumativa individual, Experiencia 2, Semana 6

Profesor, esta entrega continúa la PizzeriaApp de la semana 5: el mismo proyecto modular (`:ui`,
`:datos` y `:utilidades`) con Jetpack Compose, ViewModel, LiveData y corrutinas. Esta semana agregué lo que
pide la actividad para mejorar la experiencia de uso:

- **Animaciones Fade In/Out** con `AnimatedVisibility`, al abrir la app y al cambiar de pantalla.
- **Menú desplegable** (`DropdownMenu`) con íconos en la barra superior.
- **Notificaciones de progreso** (`CircularProgressIndicator` y `LinearProgressIndicator`) con mensajes
  propios mientras se cargan datos del módulo `:datos`.

Para que el menú tuviera a dónde llevar, separé la app en cuatro pantallas: **Inicio**, **Gestión de
clientes**, **Productos** y **Pedidos**.

## Qué hice en cada paso

### Paso 1 · Animaciones Fade In/Out (`ui/pantallas/AppPizzeria.kt`)

- Cada pantalla está dentro de su propio `AnimatedVisibility` con `fadeIn(tween(600))` y `fadeOut(tween(350))`.
  Al navegar, la pantalla que sale hace **Fade Out** y la nueva hace **Fade In** al mismo tiempo, así que el
  cambio se ve como un fundido. El Fade Out es más corto a propósito, para que la pantalla nueva no tenga que
  esperar.
- **Fade In al abrir la app:** el contenido parte invisible (`iniciada = false`) y en el primer frame un
  `LaunchedEffect` lo pasa a visible, así la pantalla principal aparece de forma gradual.
- La notificación de progreso también entra y sale con Fade In/Out.

### Paso 2 · Menú desplegable con íconos (`BarraSuperior` en `AppPizzeria.kt`)

- Un `TopAppBar` muestra el título de la pantalla actual y un botón de tres puntos («Abrir menú») que despliega
  un `DropdownMenu`.
- Cada opción es un `DropdownMenuItem` con ícono: Inicio (casa), Gestión de clientes (persona), Productos (lista)
  y Pedidos (carro). La pantalla actual se marca con un ✓.
- En las pantallas secundarias aparece una flecha para volver al inicio. El botón **Atrás** del sistema
  (`BackHandler`) también vuelve al inicio con la misma transición, en vez de cerrar la app.
- En la pantalla de inicio dejé además **accesos rápidos** a las mismas pantallas, como tarjetas.

### Paso 3 · Notificaciones de progreso (`PizzeriaViewModel.kt` y `NotificacionProgreso`)

- El ViewModel publica `mensajeCarga: LiveData<String?>`. Mientras hay una operación en curso tiene un texto,
  y cuando termina vuelve a `null`. La interfaz lo observa con `observeAsState()`.
- `NotificacionProgreso` muestra una barra lineal arriba y una tarjeta con `CircularProgressIndicator` y el
  mensaje. Los mensajes cambian según lo que se está haciendo: «Cargando datos...», «Generando resumen...»,
  «Cargando clientes...», «Cargando productos e inventario...», «Cargando pedidos...», «Registrando cliente...»
  y «Registrando pedido...».
- Uso un contador de operaciones activas, para que el indicador no se oculte antes de tiempo si dos operaciones
  se cruzan. Mientras carga, los botones de los formularios quedan deshabilitados.

### Paso 4 · Integración con lo que ya existía

- Al elegir una pantalla en el menú, el ViewModel cambia la pantalla (`navegarA`) y vuelve a pedir los datos al
  `RepositorioPizzeria` del módulo `:datos`. Mientras eso ocurre se ve la notificación de progreso.
- Los formularios de clientes y pedidos son los de la semana 5. Ahora cada uno está en su pantalla, con su
  listado dinámico debajo, y el resumen del inicio se actualiza con lo que se registra.
- Subí la demora simulada del repositorio a 900 ms (`LATENCIA_SIMULADA_MS`) para que la carga se note como si
  viniera de una base de datos real.

```mermaid
flowchart LR
  M["Menú desplegable<br>o acceso rápido"] -->|navegarA| VM["PizzeriaViewModel"]
  VM -->|pantalla| UI["AnimatedVisibility<br>Fade Out → Fade In"]
  VM -->|mensajeCarga| P["NotificacionProgreso<br>«Cargando clientes...»"]
  VM -->|corrutina| R["RepositorioPizzeria<br>(:datos)"]
  R -->|EstadoSistema| VM
```

## Paso 5 · Pruebas en el emulador y ajustes

Probé la app en el emulador **Medium Phone (Android 17, 1080 × 2400)** de tres formas:

1. **Pruebas instrumentadas** (`ui/src/androidTest/.../InteraccionAppTest.kt`, con Compose UI Test) que
   recorren la app real:

   | Prueba | Qué valida | Resultado |
   |---|---|---|
   | `pantallaPrincipalApareceConElResumen` | Tras el Fade In inicial se ve el resumen con 2 clientes y 0 pedidos | ✔ |
   | `menuDesplegableMuestraLasCuatroOpciones` | El menú muestra las 4 opciones y marca la pantalla actual | ✔ |
   | `menuNavegaAClientesConFadeYProgreso` | Al elegir «Gestión de clientes» aparece «Cargando clientes...», la pantalla de inicio sale del árbol (Fade Out) y se muestra la de clientes | ✔ |
   | `accesoRapidoYBotonAtrasVuelvenAlInicio` | El acceso rápido abre Productos y el botón Atrás vuelve al inicio | ✔ |
   | `generarResumenMuestraMensajePersonalizado` | «Generar resumen» muestra su mensaje y este desaparece al terminar | ✔ |
   | `registrarPedidoDesdeElMenuActualizaElResumen` | Pedido desde el menú: «Registrando pedido...», el pedido aparece en la lista y el resumen sube a 1 pedido | ✔ |

   Resultado: **6 de 6 pruebas correctas**. Las 16 pruebas unitarias de `:datos` y `:utilidades` siguen
   pasando (detalle en `evidencias/resultado-pruebas.txt`).
2. **Recorrido grabado**: grabé la pantalla del emulador en cada interacción (`evidencias/videos`) y saqué
   cuadros cada 100 ms para mostrar cómo avanzan las transiciones.
3. **Otras configuraciones de pantalla**: pantalla pequeña (720 × 1280) y modo horizontal, para revisar que el
   menú y el contenido se adapten.

**Ajustes y decisiones para la experiencia de usuario:**

| Situación | Ajuste |
|---|---|
| Las pruebas instrumentadas fallaban en Android 17 con `NoSuchMethodException: InputManager.getInstance` (Espresso 3.6.1) | Actualicé `espresso-core` a 3.7.0 y `androidx.test.ext:junit` a 1.3.0; después pasaron las 6 |
| La demora simulada de 400 ms de la semana 5 es demasiado corta para que se note la carga | La subí a 900 ms y agregué un mensaje distinto para cada pantalla y operación |
| Al ocultarse la notificación, el mensaje pasa a `null` antes de que termine el Fade Out | La tarjeta recuerda el último mensaje para que el texto no desaparezca a mitad de la animación |
| Un Fade Out tan largo como el Fade In haría más lento el cambio de pantalla | Dejé el Fade Out en 350 ms y el Fade In en 600 ms (en los videos el cambio completo toma menos de un segundo) |
| El botón Atrás cerraba la app desde cualquier pantalla | Con `BackHandler` ahora vuelve al inicio con la transición |
| Se podía tocar «Registrar» de nuevo mientras se guardaba | Los botones se deshabilitan mientras hay una operación en curso |

## Paso 6 · Evidencias

Todas están en la carpeta `evidencias/`:

| Archivo | Qué muestra |
|---|---|
| `1-fade-in-pantalla-principal.png` | Secuencia del **Fade In** al abrir la app, con «Cargando datos...» |
| `2-menu-desplegable.png` | El **menú desplegable** con íconos y la pantalla actual marcada |
| `3-transicion-menu-a-clientes.png` | Navegación desde el menú: **Fade Out** del inicio, **Fade In** de clientes y progreso |
| `3b-pantalla-clientes.png` | La pantalla de gestión de clientes ya cargada |
| `4-volver-inicio-generando-resumen.png` | Volver al inicio con la transición y «Generando resumen...» |
| `4a`, `4b`, `4c` | Las **notificaciones de progreso** a tamaño completo: «Cargando clientes...», «Generando resumen...» y «Registrando pedido...» |
| `5-productos-inventario.png` | Pantalla de productos con el menú y el inventario |
| `6-registrar-pedido-progreso.png` | Registro de un pedido: progreso, lista actualizada y confirmación |
| `6b-pedido-registrado.png` | El pedido N° 1 en la lista de pedidos |
| `7-resumen-actualizado.png` | El inicio con el resumen actualizado (1 pedido) |
| `8-pruebas-instrumentadas.png` | Reporte de las 6 pruebas instrumentadas en el emulador |
| `9a-pantalla-pequena-menu.png`, `9b-horizontal-menu.png` | El menú en pantalla pequeña y en horizontal |
| `videos/*.mp4` | Grabaciones de cada interacción, para ver las animaciones en movimiento |
| `resultado-pruebas.txt` | Resultado de las pruebas instrumentadas y unitarias |

## Cómo está organizado el proyecto

```
PizzeriaApp
├── settings.gradle.kts            # include(":ui", ":datos", ":utilidades")
├── gradle/libs.versions.toml      # versiones centralizadas (agregué material-icons-core)
├── ui/                            # app Android
│   ├── src/main/.../PizzeriaViewModel.kt        # estado, pantalla actual y mensajes de carga
│   ├── src/main/.../ui/pantallas/AppPizzeria.kt  # barra con menú, animaciones y progreso
│   ├── src/main/.../ui/pantallas/PantallaInicio.kt, PantallasGestion.kt, Formularios.kt
│   └── src/androidTest/.../InteraccionAppTest.kt
├── datos/                         # modelo, lógica y repositorio (Kotlin puro + corrutinas)
└── utilidades/                    # validaciones, formato y Resultado (Kotlin puro)
```

## Cómo ejecutarlo

1. En Android Studio: **File > Open**, elegir la carpeta `PizzeriaApp` y esperar que Gradle sincronice.
2. Elegir la configuración **ui** y un emulador (yo usé Medium Phone con Android 17).
3. **Run** (Shift + F10).
4. Pruebas instrumentadas, con el emulador abierto: `gradlew.bat :ui:connectedDebugAndroidTest`, o clic derecho
   sobre `ui/src/androidTest` > **Run Tests**.
5. Pruebas unitarias: `gradlew.bat test`.

Gradle 8.9 necesita un JDK entre 17 y 22. Desde Android Studio no hay que configurar nada; para la terminal
dejé `JAVA_HOME` apuntando al JDK 21.

## Versionamiento

El proyecto está en Git. La rama `main` tiene la entrega de la semana 5 y la rama
`feat/animaciones-menu-progreso-s6` tiene los cambios de esta semana, separados en commits pequeños.
