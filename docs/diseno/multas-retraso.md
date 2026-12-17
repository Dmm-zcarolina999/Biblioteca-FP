# Diseño: multas por retraso (v1.2)

Issue relacionada: #4. La implementación se hace en #5 y las pruebas en #6.

## Objetivo

Cobrar una multa cuando un libro se devuelve con retraso y bloquear nuevos préstamos al socio mientras tenga multas pendientes, para animar a devolver los libros a tiempo.

## Reglas

| Regla | Valor |
|-------|-------|
| Importe por día de retraso y libro | 0,20 € |
| Importe máximo por libro | 10,00 € |
| Cuándo empieza el retraso | El día siguiente a la fecha de vencimiento |
| Cuándo se crea la multa | Al devolver el libro, si la fecha de hoy es posterior al vencimiento |
| Quién marca una multa como pagada | Solo el bibliotecario, desde el menú de la consola |
| Quién puede anular una multa | Solo el bibliotecario |

- Los días de retraso son la diferencia entre la fecha de devolución y la fecha de vencimiento. Un libro devuelto el mismo día del vencimiento no tiene retraso.
- El importe es `días de retraso x 0,20 €`, sin pasar nunca de 10,00 € por libro.
- Si el libro se devuelve a tiempo no se crea ninguna multa.
- Mientras un socio tenga alguna multa en estado pendiente no puede sacar más libros. Puede devolver los que ya tiene.
- Cuando todas sus multas están pagadas o anuladas, vuelve a poder pedir libros.
- Una multa anulada queda registrada con ese estado, no se borra, para que se vea quién la anuló y cuándo.

## Datos que hay que guardar

Cada multa guarda:

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `socio` | `String` | Nombre de quien tenía el libro (el prestatario) |
| `idLibro` | `int` | Libro devuelto con retraso |
| `diasRetraso` | `int` | Días entre el vencimiento y la devolución |
| `importe` | `BigDecimal` | Importe ya limitado al máximo |
| `estado` | `PENDIENTE`, `PAGADA` o `ANULADA` | Situación de la multa |
| `fechaPago` | `LocalDate` | Día en que se pagó o se anuló, vacío mientras esté pendiente |
