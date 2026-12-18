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
