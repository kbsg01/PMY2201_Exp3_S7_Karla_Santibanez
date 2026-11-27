# PizzeriaApp – Integrando Kotlin en Android Studio (PMY2201, Semana 5)

**Estudiante:** Karla Santibáñez Gutiérrez
**Actividad:** formativa individual, Semana 5

Profesor, en esta entrega integré la lógica en Kotlin que vengo desarrollando desde la semana 1 (la
pizzería) con el proyecto Android de la semana 4, y la reorganicé en módulos con Gradle. La pantalla
inicial está hecha con Jetpack Compose y muestra un resumen que se actualiza solo cada vez que registro
un cliente o un pedido.

> **Sobre el caso:** las instrucciones de esta semana mencionan una veterinaria («mascotas, dueños y
> consultas»), pero el objetivo, los requerimientos y la pauta piden trabajar con **Cliente, Producto y
> Pedido**. Por eso seguí con el caso de la pizzería, que usa justamente esas tres entidades y es el
> que vengo construyendo desde el inicio.

## Cómo organicé los módulos

```
PizzeriaApp
├── settings.gradle.kts        # include(":ui", ":datos", ":utilidades")
├── gradle/libs.versions.toml  # todas las versiones en un solo lugar
├── ui/                        # app Android: Compose, ViewModel, LiveData y MainActivity
├── datos/                     # Cliente, Producto, Pedido, cálculos, inventario y repositorio (corrutinas)
└── utilidades/                # validaciones, formato de precios y manejo de errores (Resultado)
```

```mermaid
flowchart LR
  UI[":ui<br>MainActivity · Compose · ViewModel"] --> DATOS[":datos<br>modelo · lógica · repositorio"]
  UI --> UTIL[":utilidades<br>validaciones · formato · Resultado"]
  DATOS -->|api| UTIL
```

| Módulo | Tipo | Qué contiene | Depende de |
|---|---|---|---|
| `:utilidades` | Kotlin/JVM | `Validaciones.kt` (Regex para correo, teléfono y nombre; rangos), `Formato.kt` (precios como `$12.990`), `Resultado.kt` (`Exito`/`Error` y la función `intentar`) | — |
| `:datos` | Kotlin/JVM | `modelo/` (Cliente, Producto, Pedido…), `logica/` (descuentos, IVA, promociones), `catalogo/` (menú, inventario, registro sin duplicados), `repositorio/` (`RepositorioPizzeria`, `ResumenSistema`) | `api(:utilidades)`, `kotlinx-coroutines-core` |
| `:ui` | Aplicación Android | `MainActivity`, `PizzeriaViewModel`, `ui/pantallas` (PantallaInicio y Formularios), `ui/theme` | `:datos`, `:utilidades`, Compose BOM, Material 3, `lifecycle-viewmodel-compose`, `lifecycle-livedata-ktx`, `runtime-livedata`, `kotlinx-coroutines-android` |

Dejé `:datos` y `:utilidades` en Kotlin puro (sin nada de Android) a propósito: así se pueden reutilizar
y probar en la JVM sin tener que abrir el emulador.

## Cómo viajan los datos entre la lógica y la pantalla

```mermaid
sequenceDiagram
  participant P as PantallaInicio (Compose)
  participant VM as PizzeriaViewModel
  participant R as RepositorioPizzeria (:datos)
  P->>VM: registrarCliente(nombre, teléfono, correo)
  VM->>R: viewModelScope.launch { registrarCliente(...) }
  R-->>R: withContext(Dispatchers.IO) + validación (:utilidades)
  R-->>VM: Resultado.Exito(EstadoSistema) / Resultado.Error(mensajes)
  VM-->>P: LiveData estado / resumen / aviso
  P-->>P: observeAsState() → se redibuja el resumen
```

1. `MainActivity` obtiene el ViewModel con `by viewModels()` y se lo pasa a `PantallaInicio`.
2. El ViewModel lanza cada operación con `viewModelScope` (**corrutinas**). El repositorio trabaja en
   `Dispatchers.IO`, simula la demora de una base de datos y usa un `Mutex` para que dos operaciones
   no modifiquen las listas al mismo tiempo.
3. El resultado se publica en **LiveData** (`estado`, `resumen`, que se deriva con `map`, `cargando`
   y `aviso`).
4. Compose observa esos LiveData con `observeAsState()`, así que al registrar un cliente o un pedido
   el resumen cambia sin que yo tenga que refrescar nada a mano.

## Mensaje de resumen (Paso 5)

La tarjeta de arriba muestra:

- **Clientes registrados** (la app parte con 2 clientes de ejemplo).
- **Pedidos realizados**.
- **Último cliente registrado**.

Debajo aparece el mismo resumen en una línea:
`Clientes registrados: N · Pedidos realizados: M · Último cliente: X`.
Se actualiza al usar los formularios **Registrar cliente** y **Nuevo pedido**.

También dejé validaciones que se pueden probar en la app:

- Nombre, teléfono o correo inválidos: se listan los errores bajo el formulario.
- Correo repetido: «Ya existe un cliente con el correo…».
- Pedido sin productos: «Agrega al menos un producto al pedido.»
- Ingredientes insuficientes (por ejemplo, 3 pizzas Veggie, porque solo hay aceitunas para 2): se
  muestran los pasos para reabastecer.

## Cómo ejecutarlo

1. En Android Studio: **File > Open** y elegir la carpeta `PizzeriaApp`. Esperar que Gradle sincronice.
2. Elegir la configuración **ui** y un emulador (yo usé un Medium Phone con API 37).
3. **Run** (Shift + F10).
4. Pruebas unitarias: `gradlew.bat :utilidades:test :datos:test`, o clic derecho sobre la carpeta
   `test` de cada módulo > **Run Tests**.

Gradle 8.9 necesita un JDK entre 17 y 22. Android Studio usa su propio JDK, así que desde el IDE no hay
que configurar nada; para correrlo desde la terminal yo dejé `JAVA_HOME` apuntando al JDK 21.

## Pruebas

| Clase | Módulo | Qué revisa |
|---|---|---|
| `UtilidadesTest` | `:utilidades` | Formato de pesos, teléfonos, nombres, errores de cliente y `Resultado` |
| `LogicaPizzeriaTest` | `:datos` | Totales, descuentos, promociones (@Promocionable), igualdad, inventario y repartidores |
| `RepositorioPizzeriaTest` | `:datos` | Resumen inicial y su actualización, validaciones, stock y 20 registros al mismo tiempo |

Resultado: **16 pruebas, 0 fallas** (detalle en `evidencias/pruebas-unitarias.txt`). Además compilé la
app completa con `:ui:assembleDebug` sin errores.

## Evidencias

Todas están en la carpeta `evidencias/`:

| Archivo | Qué muestra |
|---|---|
| `1-estructura-modular.png` | Android Studio con los módulos `ui`, `datos` y `utilidades` y el `settings.gradle.kts` |
| `2-pantalla-inicial-resumen.png` | La app recién abierta en el emulador: 2 clientes, 0 pedidos, último cliente Diego Fuentes |
| `3a-cliente-registrado.png` | Después de registrar a Camila Rojas: el resumen sube a 3 clientes y cambia el último cliente |
| `3b-pedido-en-preparacion.png` | Armando un pedido para Camila (2 Pepperoni y 1 bebida) con el total estimado |
| `3c-resumen-actualizado.png` | El resumen con 3 clientes, 1 pedido y Camila Rojas como último cliente |
| `3d-listado-clientes-y-pedidos.png` | Las listas de clientes y pedidos con los datos nuevos |
| `4-validaciones.png` | El formulario con datos inválidos y los mensajes de error |
| `pruebas-unitarias.txt` | Resultado de las pruebas JUnit de `:datos` y `:utilidades` |

## Versionamiento

El proyecto está en Git: la rama `main` tiene el proyecto como quedó en la semana 4 y la rama
`feat/modularizacion-s5` tiene los cambios de esta semana, separados en commits pequeños.
