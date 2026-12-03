# PizzeriaApp – Utilizando patrones en Aplicaciones Móviles (PMY2201, Semana 7)

**Estudiante:** Karla Santibáñez Gutiérrez
**Actividad:** formativa individual, Experiencia 3, Semana 7

Profesor, esta entrega reestructura la PizzeriaApp de la semana 6 con el patrón **MVVM** y los principios
**SOLID** y **KISS**. La app hace lo mismo que antes (inicio con resumen, menú desplegable, animaciones,
progreso, clientes, productos y pedidos), pero ahora cada parte tiene una sola responsabilidad:

- **Model** (módulo `:datos`): datos, lógica de negocio y repositorios detrás de interfaces.
- **ViewModel** (paquete `viewmodel` de `:ui`): `MainViewModel`, `RegistroViewModel` y `ConsultaViewModel`,
  uno por pantalla principal, como pide la actividad.
- **View** (paquete `ui` de `:ui`): Composables que solo dibujan el estado y avisan los eventos.

![Estructura MVVM](evidencias/semana7/00a-estructura-mvvm.png)

## Paso 1 · Análisis y preparación de la estructura

Antes de mover código revisé qué hacía cada clase en la semana 6. Encontré tres problemas:

| Semana 6 | Problema | Semana 7 |
|---|---|---|
| Un solo `PizzeriaViewModel` para las cuatro pantallas | Mezclaba navegación, resumen, formularios y productos | Tres ViewModels, uno por pantalla principal |
| Un solo `RepositorioPizzeria` que guardaba los datos, simulaba la latencia y registraba clientes y pedidos | Varias responsabilidades en una clase y sin interfaz: el ViewModel dependía de la clase concreta | `AlmacenLocal` (datos) + tres repositorios con su interfaz |
| `Formularios.kt` guardaba lo escrito con `rememberSaveable` y calculaba el total del pedido con `calcularTotales` | La vista tenía estado y lógica de negocio | Formularios sin estado: reciben los datos y avisan los cambios |

Con eso definí qué va en cada capa:

| Capa | Clases | Responsabilidad |
|---|---|---|
| Model | `modelo/` (Usuario, Producto, Pedido…), `catalogo/`, `logica/`, `fuente/AlmacenLocal`, `repositorio/` | Reglas de la pizzería y acceso a los datos |
| ViewModel | `MainViewModel`, `RegistroViewModel`, `ConsultaViewModel`, `EstadosUi`, `IndicadorCarga` | Lógica de presentación: estado de cada pantalla y eventos |
| View | `AppPizzeria`, `PantallaInicio`, `PantallasGestion`, `Formularios`, `navegacion/Pantalla` | Dibujar el estado con Jetpack Compose |
| Inyección | `di/ContenedorApp`, `MainActivity` | Crear los repositorios y entregarle a cada ViewModel solo lo que necesita |

![Flujo MVVM](evidencias/semana7/00b-flujo-mvvm.png)

## Paso 2 · Modelo (`datos/`)

- **`fuente/AlmacenLocal`**: es la «base de datos» local. Guarda clientes, pedidos e inventario en memoria,
  simula la demora de una base de datos real (900 ms) y protege los cambios con un `Mutex`, para que dos
  registros al mismo tiempo no se pisen.
- **`repositorio/Repositorios.kt`**: tres interfaces pequeñas, una por entidad:
  `RepositorioClientes`, `RepositorioProductos` y `RepositorioPedidos`.
- **`repositorio/RepositoriosLocales.kt`**: sus implementaciones sobre `AlmacenLocal`. Cada repositorio hace
  una sola cosa (SRP): el de clientes valida y registra clientes; el de productos entrega el menú y el
  inventario; el de pedidos arma el pedido, revisa el stock y lo descuenta.
- **`logica/ArmadoPedidos.kt`**: la lógica que antes estaba en la vista (armar los productos a partir de las
  cantidades y calcular el total con descuentos e IVA). Son funciones puras, fáciles de probar.
- `ResumenSistema.de(clientes, pedidos)` arma el resumen del inicio. Así ya no necesito la clase
  `EstadoSistema`, que juntaba todo.
- El módulo `:datos` no depende de Android, así que el Modelo es independiente de la presentación.

## Paso 3 · ViewModels (`ui/.../viewmodel/`)

| ViewModel | Pantalla | Expone (LiveData) | Eventos |
|---|---|---|---|
| `MainViewModel` | Inicio | `pantalla`, `resumen`, `mensajeCarga` | `navegarA`, `actualizarResumen` |
| `RegistroViewModel` | Gestión de clientes y Pedidos | `formularioCliente`, `listaClientes`, `listaPedidos`, `borrador`, `aviso`, `mensajeCarga` | `cambiarNombre/Telefono/Correo`, `registrarCliente`, `elegirCliente`, `cambiarCantidad`, `registrarPedido` |
| `ConsultaViewModel` | Productos | `inventario`, `mensajeCarga` (el `menu` es una lista fija) | `cargar` |

- Cada ViewModel recibe **interfaces** por el constructor. No conoce `AlmacenLocal`, `Context` ni ningún
  Composable.
- Exponen `LiveData` de solo lectura y guardan el `MutableLiveData` como privado. Usan `viewModelScope` para
  las corrutinas, que se cancelan solas cuando el ViewModel se destruye.
- Los datos llegan a la vista ya preparados (`FilaClienteUi`, `PedidoUi`, `ProductoUi`, `StockUi`): precios
  formateados, teléfonos normalizados y clientes ordenados con el más reciente primero.
- El indicador de progreso de la semana 6 quedó en una clase pequeña, `IndicadorCarga`, que reutilizan los tres
  ViewModels. Así no repito el contador de operaciones en cada uno.
- Lo escrito en el formulario vive en el `RegistroViewModel`. Por eso se conserva al rotar la pantalla, y solo
  se limpia cuando el registro sale bien; si el Modelo lo rechaza, queda lo escrito junto al error.

## Paso 4 · Vistas (`ui/.../ui/pantallas/`)

- Cada pantalla tiene dos partes: una función que observa su ViewModel (`PantallaClientes(viewModel)`) y una
  función **sin estado** que solo dibuja (`ContenidoClientes(lista, formulario, onRegistrar, …)`). La segunda se
  puede revisar en un Preview o en una prueba sin crear un ViewModel.
- `Formularios.kt` ya no tiene `remember`, ni `rememberSaveable`, ni cálculos: recibe el texto y los errores, y
  avisa cada cambio con un `onValueChange`.
- `AppPizzeria` es el punto de entrada de la vista: a cada pantalla le entrega solo su ViewModel, y la
  estructura común (barra, menú, Fade In/Out y progreso) quedó en `ContenidoApp`, que no sabe nada de los datos.

## Paso 5 · SOLID y KISS

| Principio | Dónde se aplica |
|---|---|
| **S** – Responsabilidad única | `AlmacenLocal` guarda, cada repositorio trabaja con una entidad, `ArmadoPedidos` calcula, cada ViewModel atiende una pantalla y cada Composable dibuja |
| **O** – Abierto/cerrado | Para cambiar la lista local por Room o una API basta otra implementación de las interfaces; los ViewModels y las vistas no cambian |
| **L** – Sustitución de Liskov | Las pruebas reemplazan los repositorios por versiones falsas (`ClientesFalsos`, `PedidosFalsos`, `ProductosFalsos`) y los ViewModels funcionan igual |
| **I** – Segregación de interfaces | Tres interfaces pequeñas. `ConsultaViewModel` solo recibe `RepositorioProductos` y `MainViewModel` no recibe productos |
| **D** – Inversión de dependencias | Los ViewModels dependen de las interfaces. `ContenedorApp` crea las implementaciones y las entrega con `viewModelFactory { initializer { … } }` |
| **KISS** | Un contenedor manual de dependencias en vez de agregar Hilt para tres ViewModels, una lista local en vez de una base de datos y LiveData, que ya usaba el proyecto, en vez de otra librería |

## Paso 6 · Pruebas y validación

Separé las pruebas por capa:

1. **Modelo (JVM, 17 pruebas):** `RepositoriosLocalesTest` reemplaza a la prueba del repositorio anterior. Revisa
   el resumen inicial, clientes inválidos o duplicados, pedidos sin productos o sin stock, el armado del total y
   que 20 registros concurrentes no se pierdan. `LogicaPizzeriaTest` y `UtilidadesTest` siguen igual.
2. **ViewModels con repositorios falsos (JVM, 8 pruebas):** con `InstantTaskExecutorRule` y un
   `StandardTestDispatcher` controlo el tiempo. Así compruebo que primero aparece «Cargando…» y después el dato,
   que el formulario se limpia al registrar, que un error del Modelo se muestra como aviso y que navegar a la
   misma pantalla no vuelve a cargar.
3. **Integración Modelo + ViewModel (JVM, 2 pruebas):** `IntegracionModeloViewModelTest` usa los repositorios
   reales. Lo que se registra en `RegistroViewModel` aparece en `MainViewModel` y en `ConsultaViewModel` (el
   inventario baja), y los errores de validación del Modelo llegan al formulario.
4. **Integración Vista + ViewModel + Modelo en el emulador (10 pruebas instrumentadas):** a las 6 de la
   semana 6 agregué 4:

   | Prueba nueva | Qué valida |
   |---|---|
   | `clienteRegistradoApareceEnPedidosYEnElResumen` | Un cliente registrado aparece en el selector de Pedidos y en el resumen del inicio (3 clientes) |
   | `erroresDeValidacionSeMuestranYElFormularioConservaLoEscrito` | Con un correo duplicado se ve el error y lo escrito no se pierde |
   | `productosMuestraElInventarioDescontadoDespuesDeUnPedido` | Después de pedir 2 Pepperoni, Productos muestra el inventario descontado |
   | `contenidoNoSuperaElAnchoMaximoEnPantallasGrandes` | En la tablet el contenido no pasa de 840 dp (ajuste de esta semana) |

   Para que cada prueba parta con los mismos datos, `ContenedorApp.reiniciar()` vuelve a crear los repositorios
   antes de abrir la actividad.

**Resultado:** las 10 pruebas instrumentadas pasan en el **teléfono** (Medium Phone, 1080 × 2400) y también en
una **tablet** (Medium Tablet, 2560 × 1600, en horizontal), y las 27 pruebas JVM pasan. El detalle está en
`evidencias/semana7/resultado-pruebas.txt`.

**Ajustes que salieron de las pruebas:**

| Situación | Ajuste |
|---|---|
| En la semana 6 me sugirió probar también en una tablet. En la tablet en horizontal, las tarjetas y formularios se estiraban de borde a borde (capturas `t0-antes-…`) | El contenido ahora queda centrado con un ancho máximo de 840 dp (`ANCHO_MAXIMO_CONTENIDO`), y una prueba instrumentada lo verifica |
| Dos pruebas nuevas fallaron porque «Registrar cliente» es a la vez el título de la tarjeta y el texto del botón | La prueba busca el nodo que tiene esa etiqueta **y** se puede tocar (`hasClickAction()`) |
| Las carpetas `build/` de los módulos no estaban en `.gitignore` | Agregué `build/` para que no se cuelen compilados en el repositorio ni en el ZIP |

## Paso 7 · Evidencias

Todas están en `evidencias/semana7/`:

| Archivo | Qué muestra |
|---|---|
| `00a-estructura-mvvm.png` | Módulos y paquetes del proyecto separados en Model, ViewModel y View |
| `00b-flujo-mvvm.png` | Cómo viajan los eventos y el estado entre la vista, los ViewModels y los repositorios |
| `telefono/01-inicio-mainviewmodel.png` | Inicio con el resumen que entrega `MainViewModel` (2 clientes, 0 pedidos) |
| `telefono/02-registro-validacion-errores.png` | `RegistroViewModel` devuelve el error del correo y el formulario conserva lo escrito |
| `telefono/03-cliente-registrado-lista.png` | Cliente registrado: el formulario se limpia, la lista sube a 3 y aparece el aviso |
| `telefono/04-pedido-borrador-total.png` | Pedido en preparación: el total estimado lo calcula el Modelo y lo publica el ViewModel |
| `telefono/05-pedido-registrado.png` | Pedido N° 1 registrado y listado |
| `telefono/06-…`, `06b-…` | Productos con `ConsultaViewModel`: menú e inventario ya descontado por el pedido |
| `telefono/07-inicio-resumen-actualizado.png` | Inicio con 3 clientes, 1 pedido y Camila Rojas como último cliente |
| `tablet/t0-antes-ajuste-ancho-*.png` | Tablet antes del ajuste: contenido estirado a todo el ancho |
| `tablet/t1` a `t7` | El mismo recorrido en la tablet, ya con el contenido centrado |
| `tablet/t8-inicio-vertical.png` | La tablet en vertical |
| `resultado-pruebas.txt` | Resultado de todas las pruebas en ambos dispositivos |

Las evidencias de la semana 6 quedaron en la rama `main`, que conserva esa entrega tal como la envié.

## Cómo ejecutarlo

1. En Android Studio: **File > Open**, elegir la carpeta `PizzeriaApp` y esperar que Gradle sincronice.
2. Elegir la configuración **ui** y un emulador (yo usé Medium Phone y Medium Tablet con Android 17).
3. **Run** (Shift + F10).
4. Pruebas unitarias: `gradlew.bat test`.
5. Pruebas instrumentadas, con el emulador abierto: `gradlew.bat :ui:connectedDebugAndroidTest`.

Gradle 8.9 necesita un JDK entre 17 y 22. Desde Android Studio no hay que configurar nada; para la terminal
dejé `JAVA_HOME` apuntando al JDK 21.

## Versionamiento

El proyecto está en Git. La rama `main` tiene la entrega de la semana 6 y la rama `chore/mvvm-solid-s7` tiene
la reestructuración de esta semana, separada en commits pequeños: primero el Modelo y sus pruebas, después los
ViewModels, la inyección, las vistas y, al final, las pruebas de integración y los ajustes.
