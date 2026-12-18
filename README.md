# Biblioteca-FP v1.3 — Reto 1.2

Aplicación de consola en Java para gestionar el catálogo y los préstamos de una biblioteca: añadir, listar, prestar, devolver y eliminar libros, renovar préstamos, cobrar multas por retraso y simular avisos por email antes del vencimiento. Incluye dos libros de ejemplo al arrancar. Los datos (libros, préstamos, socios, multas y avisos) se mantienen en memoria y se pierden al cerrar. No requiere Maven, Gradle ni base de datos.

## 1. Requisitos e instalación

- JDK 17 o superior (recomendado JDK 21).
- Git y Visual Studio Code (recomendados para el reto).
- En Windows, instalar el JDK desde PowerShell:

```powershell
winget install --id EclipseAdoptium.Temurin.21.JDK -e
```

Alternativa: https://adoptium.net/temurin/releases/ (JDK 21, instalador Windows adecuado a la arquitectura del equipo; habilitar PATH y JAVA_HOME si se ofrecen). Reiniciar la terminal/VS Code tras instalar.

```powershell
java -version
javac -version
```

## 2. Compilación y ejecución

Descomprimir el ZIP o clonar el repositorio. Abrir la carpeta raíz `Biblioteca-FP` en VS Code y ejecutar en la terminal (Windows, Linux o macOS):

```sh
javac -encoding UTF-8 -d out src/main/java/biblioteca/*.java
java -cp out biblioteca.Main
```

`javac` traduce los archivos `.java` a bytecode `.class` en `out/`; `-encoding UTF-8` establece la codificación y `-d out` el destino. `java` ejecuta la clase principal a través de la JVM; `-cp out` indica dónde buscar clases y `biblioteca.Main` incluye el nombre del paquete. Recompilar después de modificar Java.

## 3. Funciones por versión

| Versión | Funciones | Diseño |
|---|---|---|
| v1.0 | Base: listar, añadir, prestar, devolver y eliminar libros. | [arquitectura](docs/arquitectura.md) |
| v1.1 | Renovación de préstamos. Un préstamo nuevo dura 14 días y se puede renovar hasta 2 veces, sumando 14 días al vencimiento actual cada vez. No se puede renovar un préstamo con retraso. El listado muestra la fecha de vencimiento. | [renovación de préstamos](docs/diseno/renovacion-prestamos.md) |
| v1.2 | Multas por retraso. Al devolver un libro después del vencimiento se crea una multa de 0,20 € por día de retraso, con un máximo de 10,00 € por libro. Mientras un socio tenga una multa pendiente no puede sacar más libros. El bibliotecario puede pagar o anular multas. | [multas por retraso](docs/diseno/multas-retraso.md) |
| v1.3 | Notificaciones de vencimiento. Se registran socios con email y se simulan por consola tres avisos por préstamo: 2 días antes del vencimiento, el mismo día y 1 día después si el libro no se ha devuelto. Los avisos se pueden activar o desactivar por socio, no se repiten para el mismo préstamo y vencimiento, y un envío fallido se reintenta una vez al día siguiente. No se envía ningún email real. | [notificaciones de vencimiento](docs/diseno/notificaciones-vencimiento.md) |

## 4. Uso

### Menú

| Opción | Acción | Clave de bibliotecario |
|---|---|---|
| 1 | Listar libros, ID, título, autor y estado. Si está prestado, muestra el prestatario y la fecha de vencimiento. | No |
| 2 | Añadir un libro con título y autor. | No |
| 3 | Prestar un libro disponible indicando ID y prestatario. Se rechaza si el prestatario tiene una multa pendiente. | No |
| 4 | Devolver un libro prestado indicando ID. Si hay retraso, crea la multa y muestra los días y el importe. | No |
| 5 | Eliminar un libro disponible por ID. | No |
| 6 | Renovar el préstamo de un libro indicando ID. | No |
| 7 | Gestionar multas: lista las multas pendientes y permite pagar (`P`) o anular (`A`) una por su número. | Sí |
| 8 | Registrar un socio con su nombre y su email. Los avisos quedan activados. | Sí |
| 9 | Activar (`A`) o desactivar (`D`) los avisos de un socio registrado. | Sí |
| 10 | Revisar los avisos del día: escribe por consola los emails que tocan hoy y reintenta los que fallaron el día anterior. | Sí |
| 0 | Salir. | No |

### Clave del bibliotecario

Las opciones 7, 8, 9 y 10 piden `Clave de bibliotecario:`. La clave se toma de la variable de entorno `BIBLIOTECARIO_CLAVE`; si no está definida, es `bibliotecario`. Si no coincide, la opción se rechaza con `Acceso denegado`. Para usar otra clave:

```powershell
$env:BIBLIOTECARIO_CLAVE = "miclave"
java -cp out biblioteca.Main
```

```sh
BIBLIOTECARIO_CLAVE=miclave java -cp out biblioteca.Main
```

### Avisos de vencimiento

- Un socio solo recibe avisos si se ha registrado con la opción 8 con el mismo nombre que se escribe al prestar (sin distinguir mayúsculas) y tiene los avisos activados.
- El programa no lanza la revisión por sí solo a las 09:00: hay que elegir la opción 10. Los avisos solo salen en su día exacto (2 días antes, el mismo día y 1 día después del vencimiento), así que hay que revisar cada día; los reintentos se hacen en la primera revisión de un día posterior.
- El programa usa la fecha real del sistema. Para probar fechas concretas están los tests, que crean la biblioteca con un reloj simulado.

## 5. Estructura

- `src/main/java/biblioteca/Main.java`: menú y entrada/salida de consola.
- `src/main/java/biblioteca/Libro.java`: modelo de un libro.
- `src/main/java/biblioteca/Prestamo.java`: fechas de préstamo y vencimiento y número de renovaciones.
- `src/main/java/biblioteca/Multa.java`: multa por retraso con su importe y estado (`PENDIENTE`, `PAGADA` o `ANULADA`).
- `src/main/java/biblioteca/Socio.java`: nombre, email y si acepta avisos.
- `src/main/java/biblioteca/Aviso.java`: aviso de vencimiento, su tipo, su estado y sus textos.
- `src/main/java/biblioteca/EnvioEmail.java`: canal de envío de emails, simulado por defecto.
- `src/main/java/biblioteca/Biblioteca.java`: catálogo, préstamos, renovaciones, multas, socios y avisos.
- `docs/arquitectura.md`: arquitectura de la versión inicial.
- `docs/diseno/`: diseños de cada versión: [renovación de préstamos](docs/diseno/renovacion-prestamos.md), [multas por retraso](docs/diseno/multas-retraso.md) y [notificaciones de vencimiento](docs/diseno/notificaciones-vencimiento.md).
- `tests/`: pruebas automatizadas y [pruebas manuales](tests/README.md).
- `.github/`: plantillas de Issues, PR y guías de ramas, commits, Milestones y Releases.
- `.gitignore`: excluye binarios, archivos locales y datos generados.

## 6. Pruebas

Después de compilar el proyecto, ejecutar:

```sh
javac -encoding UTF-8 -cp out -d out tests/*.java
java -cp out BibliotecaTest
java -cp out RenovacionTest
java -cp out MultasTest
java -cp out NotificacionesTest
```

Cada prueba escribe una línea `PASS: ...` por comprobación y termina con `N pruebas superadas.`; si algo falla, lanza un `AssertionError` con el nombre de la comprobación.

| Prueba | Qué comprueba | Resultado esperado |
|---|---|---|
| `BibliotecaTest` | Catálogo y préstamos básicos (v1.0). | 10 pruebas superadas |
| `RenovacionTest` | Fechas, contador y errores de la renovación (v1.1). | 10 pruebas superadas |
| `MultasTest` | Importes, tope de 10,00 €, bloqueo de préstamos, pago y anulación (v1.2). | 18 pruebas superadas |
| `NotificacionesTest` | Avisos de Ana, Beto y Carla, fallos y reintento, avisos desactivados y nombres sin mayúsculas (v1.3). | 39 pruebas superadas |

Consultar también las [pruebas manuales](tests/README.md) y la [arquitectura](docs/arquitectura.md).

## 7. Flujo de trabajo individual del reto

Cada alumno debe crear y gestionar su propio repositorio, completar las tres Milestones y las nueve Issues. El grupo se utiliza exclusivamente para la presentación final; no se reparten las tareas de Git ni se comparte el repositorio.

Publicar la versión inicial en `main`, crear `develop` desde ella y publicar ambas ramas. Crear una rama por Issue. Las ramas DOCS y FEATURE parten de develop; TEST puede partir de FEATURE para probar la mejora. Cuando las tres tareas estén listas, abrir las PR e integrar en orden DOCS, FEATURE y TEST mediante merge commits. Las PR de Issues apuntan a `develop` (usar `Refs #N`). Al integrar las tres tareas de una Milestone en `develop`, abrir una PR de `develop` a `main` con `Closes #N` para cada Issue que se completa. Revisar personalmente los cambios, integrar, actualizar ramas y crear el tag/release correspondiente. No trabajar directamente en `main` ni `develop`. Consultar [.github/CONTRIBUTING.md](.github/CONTRIBUTING.md).

Las plantillas de ramas, commits, Milestones y Releases se consultan manualmente. Crear las etiquetas que falten antes de abrir Issues. No subir `out/` ni datos locales.
