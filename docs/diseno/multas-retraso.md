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

## Ejemplo de importes

| Días de retraso | Cálculo | Importe de la multa |
|-----------------|---------|---------------------|
| 0 | Devuelto a tiempo | Sin multa |
| 1 | 1 x 0,20 € | 0,20 € |
| 10 | 10 x 0,20 € | 2,00 € |
| 50 | 50 x 0,20 € = 10,00 € | 10,00 € |
| 60 | 60 x 0,20 € = 12,00 €, se limita al máximo | 10,00 € |

## Cómo se marca una multa como pagada o anulada

1. El bibliotecario elige en el menú la opción de multas y ve la lista de multas pendientes con su número.
2. Elige el número de la multa y la acción: pagar o anular.
3. La multa cambia de estado y se guarda la fecha en `fechaPago`.
4. Si el socio no tiene más multas pendientes, desde ese momento puede volver a sacar libros.

## Mensajes

El texto es exactamente este y las pruebas de #6 lo comprueban palabra por palabra.

| Caso | Mensaje |
|------|---------|
| Socio con multa pendiente intenta sacar un libro | `No se puede prestar: el socio tiene una multa pendiente de X,XX €, hay que pagarla antes de sacar más libros.` |
| Libro devuelto con retraso | `Devolución registrada con retraso de N días. Multa de X,XX €.` |
| Libro devuelto a tiempo | `Devolución registrada.` |
| Multa pagada | `Multa pagada.` |
| Multa anulada | `Multa anulada.` |
| Número de multa que no existe o ya cerrada | `No existe una multa pendiente con ese número.` |

`X,XX` es el importe con dos decimales y coma, y `N` es el número de días de retraso.
