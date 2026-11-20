# PizzeriaApp – Integrando Kotlin en Android Studio (PMY2201, Semana 5)

La lógica Kotlin de la pizzería (semanas 1 a 4) se integra al proyecto Android como un **sistema
modular gestionado con Gradle**. La pantalla inicial (Jetpack Compose) muestra un **resumen que se
actualiza en vivo** al registrar clientes y pedidos.

> **Nota sobre el caso:** las instrucciones de la semana 5 mencionan una veterinaria («mascotas, dueños
> y consultas»), pero el objetivo, los requerimientos y la pauta piden gestionar **Cliente, Producto y
> Pedido**. Se mantiene el caso de la pizzería desarrollado desde la semana 1, que usa exactamente esas
> tres entidades.

## Módulos

```
PizzeriaApp
├── settings.gradle.kts        # include(":ui", ":datos", ":utilidades")
├── gradle/libs.versions.toml  # versiones centralizadas
├── ui/                        # Aplicación Android: Compose, ViewModel, LiveData, MainActivity
├── datos/                     # Cliente, Producto, Pedido, cálculos, inventario y repositorio (corrutinas)
└── utilidades/                # Validaciones, formato de precios y manejo de errores (Resultado)
```

```mermaid
flowchart LR
  UI[":ui<br>MainActivity · Compose · ViewModel"] --> DATOS[":datos<br>modelo · lógica · repositorio"]
  UI --> UTIL[":utilidades<br>validaciones · formato · Resultado"]
  DATOS -->|api| UTIL
```

| Módulo | Tipo | Contenido | Dependencias |
|---|---|---|---|
| `:utilidades` | Kotlin/JVM | `Validaciones.kt` (Regex de correo, teléfono y nombre, rangos), `Formato.kt` (`$12.990`), `Resultado.kt` (`Exito`/`Error`, `intentar`) | — |
| `:datos` | Kotlin/JVM | `modelo/` (Cliente, Producto, Pedido…), `logica/` (descuentos, IVA, promociones), `catalogo/` (menú, inventario, registro sin duplicados), `repositorio/` (`RepositorioPizzeria`, `ResumenSistema`) | `api(:utilidades)`, `kotlinx-coroutines-core` |
| `:ui` | Android application | `MainActivity`, `PizzeriaViewModel`, `ui/pantallas` (PantallaInicio, Formularios), `ui/theme` | `:datos`, `:utilidades`, Compose BOM, Material 3, `lifecycle-viewmodel-compose`, `lifecycle-livedata-ktx`, `runtime-livedata`, `kotlinx-coroutines-android` |

`:datos` y `:utilidades` son Kotlin puro: no dependen de Android, se reutilizan y se prueban en la JVM sin emulador.

## Flujo de datos (lógica ↔ interfaz)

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
  P-->>P: observeAsState() → recomposición del resumen
```

1. `MainActivity` obtiene el ViewModel con `by viewModels()` y se lo entrega a `PantallaInicio`.
2. El ViewModel lanza cada operación en `viewModelScope` (**corrutinas**). El repositorio trabaja en
   `Dispatchers.IO`, simula la latencia de una base de datos y protege los datos con un `Mutex`.
3. El resultado se publica en **LiveData** (`estado`, `resumen` derivado con `map`, `cargando`, `aviso`).
4. Compose observa con `observeAsState()`: al registrar un cliente o un pedido, el resumen cambia solo.

## Mensaje de resumen (Paso 5)

La tarjeta superior muestra:

- **Clientes registrados** (parte con 2 clientes de ejemplo).
- **Pedidos realizados**.
- **Último cliente registrado**.

y el texto `Clientes registrados: N · Pedidos realizados: M · Último cliente: X`.
Se actualiza al usar los formularios **Registrar cliente** y **Nuevo pedido**.

Validaciones y errores que se pueden demostrar:

- Nombre, teléfono o correo inválidos → se listan los errores bajo el formulario.
- Correo ya registrado → «Ya existe un cliente con el correo…».
- Pedido sin productos → «Agrega al menos un producto al pedido.»
- Ingredientes insuficientes (por ejemplo, 3 pizzas Veggie: solo hay aceitunas para 2) → pasos de reabastecimiento.

## Cómo ejecutar

1. Android Studio: **File > Open** → carpeta `PizzeriaApp`. Esperar la sincronización de Gradle.
2. En la barra superior elegir la configuración **ui** y un AVD (Pixel 4, API 31 o superior).
3. **Run** (Shift + F10).
4. Pruebas unitarias (JVM): `gradlew.bat :utilidades:test :datos:test`, o clic derecho sobre la carpeta
   `test` de cada módulo > **Run Tests**.

## Pruebas

| Clase | Módulo | Qué valida |
|---|---|---|
| `UtilidadesTest` | `:utilidades` | Formato de pesos, teléfonos, nombres, errores de cliente, `Resultado` |
| `LogicaPizzeriaTest` | `:datos` | Totales, descuentos, promociones (@Promocionable), igualdad, inventario, repartidores |
| `RepositorioPizzeriaTest` | `:datos` | Resumen inicial y actualización dinámica, validaciones, stock, 20 registros concurrentes |

Resultado de la última ejecución: ver `evidencias/pruebas-unitarias.txt` (16 pruebas, 0 fallas).

## Capturas solicitadas

Ver `evidencias/LEEME.txt`.

## Versionamiento

Repositorio Git local: rama `main` con el proyecto de la semana 4 y rama `feat/modularizacion-s5`
con los cambios de esta semana en commits atómicos (Conventional Commits).
