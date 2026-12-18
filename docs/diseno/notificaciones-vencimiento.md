# Diseño: notificaciones de vencimiento (v1.3)

Issue relacionada: #7. La implementación se hace en #8 y las pruebas en #9.

## Objetivo

Avisar al socio de que se acerca o ha pasado la fecha de devolución de un libro, para que lo devuelva o lo renueve a tiempo y no llegue a pagar una multa. No se envía ningún email real: los avisos se simulan escribiéndolos por consola.

## Reglas

| Regla | Valor |
|-------|-------|
| Aviso previo | 2 días antes de la fecha de vencimiento |
| Aviso del día | El mismo día del vencimiento |
| Aviso de retraso | 1 día después del vencimiento, si el libro no se ha devuelto |
| Hora de envío | 09:00 de cada día |
| Envíos por aviso | Una sola vez por préstamo, tipo de aviso y fecha de vencimiento |
| Reintento si falla un envío | Al día siguiente, a las 09:00 |
| Quién puede desactivar los avisos de un socio | El bibliotecario, desde el menú de la consola, a petición del socio |

- Cada día a las 09:00 se revisan los préstamos activos y, para cada uno, se compara la fecha de hoy con la fecha de vencimiento: si faltan 2 días toca el aviso previo, si es el mismo día toca el aviso del día y si ha pasado 1 día toca el aviso de retraso. Cualquier otra diferencia no genera aviso.
- No se avisa de un libro que ya se ha devuelto: al devolverlo desaparece el préstamo y con él sus avisos pendientes.
- Si el préstamo se renueva, los avisos se recalculan con la nueva fecha de vencimiento. Los avisos de la fecha anterior que todavía no se habían enviado ya no se envían, y los de la nueva fecha se envían aunque ya se hubiera enviado el aviso equivalente para la fecha anterior.
- Un aviso no se repite: si ya se envió (o se está reintentando) un aviso de ese tipo para ese préstamo y esa fecha de vencimiento, no se vuelve a crear.
- El socio puede desactivar los avisos y volver a activarlos. Si los tiene desactivados, no se envía ninguno ni se guarda ningún aviso. Se comprueba en el momento de enviar, así que desactivarlos hoy cancela también los que estaban previstos para mañana.
- Un socio sin email registrado tampoco recibe avisos.
- Si un envío falla, se guarda el error y se reintenta al día siguiente a las 09:00 con el mismo texto. Se hace un único reintento: si también falla, el aviso queda como fallido y no se vuelve a intentar. Un reintento pendiente se cancela si el libro se devuelve o se renueva antes.
- Si el programa no está en marcha a las 09:00 de un día, los avisos de ese día no se recuperan al arrancar. El aviso solo se envía en su día exacto, salvo los reintentos.

## Datos que hay que guardar

Hoy el préstamo (`Prestamo`) solo guarda fechas y renovaciones, y el socio es únicamente el nombre del prestatario en `Libro`. Para avisar hace falta saber a dónde escribirle y si quiere recibir avisos, así que se añade un socio con sus datos de contacto, identificado por su nombre (sin distinguir mayúsculas, igual que en las multas):

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `nombre` | `String` | Nombre del socio, el mismo que se escribe al prestar |
| `email` | `String` | Dirección a la que se simula el envío |
| `avisosActivados` | `boolean` | `true` si acepta recibir avisos, `true` por defecto al registrarlo |

Prestar un libro a un nombre que no tiene socio registrado sigue funcionando como hasta ahora, pero esa persona no recibe avisos.

Cada aviso guarda:

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `idLibro` | `int` | Libro prestado |
| `fechaPrestamo` | `LocalDate` | Día en que se sacó el libro. Junto con `idLibro` identifica el préstamo, porque al devolverlo los datos del préstamo se descartan y el mismo libro puede volver a prestarse |
| `fechaVencimiento` | `LocalDate` | Vencimiento al que corresponde el aviso. Cambia al renovar, por eso permite enviar de nuevo los avisos de la fecha nueva |
| `tipo` | `ANTES`, `MISMO_DIA` o `DESPUES` | Aviso previo (2 días antes), del día o de retraso (1 día después) |
| `fechaEnvio` | `LocalDate` | Día en que se envió o se intentó enviar por última vez |
| `estado` | `ENVIADO`, `ERROR` o `FALLIDO` | `ENVIADO` si salió bien, `ERROR` si falló y queda un reintento pendiente, `FALLIDO` si falló también el reintento |

## Textos de los avisos

Los marcadores se sustituyen así: `{socio}` es el nombre del socio, `{titulo}` el título del libro y `{fecha}` la fecha de vencimiento con formato `dd/MM/yyyy`. El texto es exactamente este y las pruebas de #9 lo comprueban palabra por palabra.

### Aviso previo (`ANTES`, 2 días antes)

- Asunto: `Tu préstamo de "{titulo}" vence el {fecha}`
- Cuerpo: `Hola {socio}: te recordamos que el libro "{titulo}" vence el {fecha}, dentro de 2 días. Puedes devolverlo o renovarlo en la biblioteca. Si no quieres recibir estos avisos, pídele al bibliotecario que los desactive.`

### Aviso del día (`MISMO_DIA`)

- Asunto: `Hoy vence tu préstamo de "{titulo}"`
- Cuerpo: `Hola {socio}: hoy, {fecha}, vence el préstamo del libro "{titulo}". Si lo devuelves hoy no tendrás ninguna multa. Si no quieres recibir estos avisos, pídele al bibliotecario que los desactive.`

### Aviso de retraso (`DESPUES`, 1 día después)

- Asunto: `Tu préstamo de "{titulo}" ha vencido`
- Cuerpo: `Hola {socio}: el libro "{titulo}" venció ayer, {fecha}, y todavía no lo has devuelto. Al devolverlo se te cobrará una multa de 0,20 € por día de retraso, hasta un máximo de 10,00 € por libro, y no podrás sacar más libros hasta pagarla. Si no quieres recibir estos avisos, pídele al bibliotecario que los desactive.`

## Ejemplo con fechas concretas

Tres socios sacan un libro cada uno y los tres vencen el 10/03/2027. Ana no lo devuelve a tiempo, Beto lo devuelve el 09/03 y Carla lo renueva el 09/03, con lo que su nuevo vencimiento es el 24/03/2027 (se suman 14 días a 10/03). Todos tienen email y avisos activados.

| Fecha (09:00) | Ana (vence 10/03) | Beto (vence 10/03) | Carla (vence 10/03, renueva) |
|---------------|-------------------|--------------------|------------------------------|
| 08/03/2027 | Aviso previo | Aviso previo | Aviso previo |
| 09/03/2027 | Sin aviso | Sin aviso. Devuelve el libro durante el día | Sin aviso. Renueva durante el día, nuevo vencimiento 24/03 |
| 10/03/2027 | Aviso del día | Sin aviso, ya devuelto | Sin aviso, el vencimiento ya no es hoy |
| 11/03/2027 | Aviso de retraso | Sin aviso | Sin aviso |
| 22/03/2027 | Sin aviso | Sin aviso | Aviso previo con la fecha 24/03/2027 |
| 24/03/2027 | Sin aviso | Sin aviso | Aviso del día |
| 25/03/2027 | Sin aviso | Sin aviso | Aviso de retraso, si no lo ha devuelto |

Si Ana devuelve el libro el 12/03/2027, tiene 2 días de retraso y la multa es de 0,40 € (ver `multas-retraso.md`).

Ejemplo de fallo: el 08/03/2027 el envío del aviso previo a Ana falla. Se guarda con estado `ERROR` y `fechaEnvio` 08/03. El 09/03 a las 09:00 se reintenta con el mismo texto: si sale bien pasa a `ENVIADO`, y si falla otra vez pasa a `FALLIDO` y no se vuelve a intentar. El aviso del día del 10/03 se envía con normalidad en cualquiera de los dos casos.

## Mensajes

Cada aviso simulado se escribe por consola con estas tres líneas y el texto de la sección anterior ya con los marcadores sustituidos:

```
[EMAIL 09:00] Para: {email}
Asunto: {asunto}
{cuerpo}
```

El resto de mensajes es exactamente este y las pruebas de #9 lo comprueban palabra por palabra.

| Caso | Mensaje |
|------|---------|
| Falla un envío | `[EMAIL 09:00] Error al enviar el aviso a {email}. Se reintentará mañana.` |
| Falla el reintento | `[EMAIL 09:00] Error al reenviar el aviso a {email}. No se volverá a intentar.` |
| Se desactivan los avisos de un socio | `Avisos desactivados para {socio}.` |
| Se activan los avisos de un socio | `Avisos activados para {socio}.` |
| La revisión de las 09:00 no tiene avisos que enviar | `No hay avisos que enviar hoy.` |

`{email}` es el email del socio y `{socio}` su nombre.
