# Diseño: renovación de préstamos (v1.1)

Issue relacionada: #1. La implementación se hace en #2 y las pruebas en #3.

## Objetivo

Permitir que un préstamo activo se amplíe sin tener que devolver el libro y volver a sacarlo.

## Reglas

| Regla | Valor |
|-------|-------|
| Duración de un préstamo nuevo | 14 días |
| Días que se amplía al renovar | 14 días |
| Renovaciones máximas por préstamo | 2 |
| Quién puede renovar | El bibliotecario, desde el menú de la consola |

- Los 14 días nuevos se cuentan desde la fecha de vencimiento actual, no desde el día en que se renueva.
- No se puede renovar un préstamo con retraso, es decir, cuando la fecha de hoy es posterior a la de vencimiento.
- No se puede renovar un préstamo que ya tiene 2 renovaciones.
- Un libro sin préstamo activo no se puede renovar.

## Datos que hay que guardar

`Libro` hoy solo guarda quién lo tiene (`prestatario`). Para renovar hace falta saber fechas, así que se añade un préstamo asociado al libro:

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `fechaPrestamo` | `LocalDate` | Día en que se sacó el libro |
| `fechaVencimiento` | `LocalDate` | Día límite de devolución |
| `renovaciones` | `int` | Número de renovaciones hechas (0, 1 o 2) |

Al devolver el libro se descartan estos datos.
