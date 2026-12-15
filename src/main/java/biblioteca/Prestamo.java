package biblioteca;

import java.time.LocalDate;

/** Datos de un préstamo activo: cuándo se sacó el libro, cuándo vence y cuántas veces se ha renovado. */
public record Prestamo(LocalDate fechaPrestamo, LocalDate fechaVencimiento, int renovaciones) {
    public static final int DIAS_PRESTAMO = 14;
    public static final int DIAS_RENOVACION = 14;
    public static final int MAX_RENOVACIONES = 2;

    /** Crea un préstamo nuevo que empieza hoy y no tiene renovaciones. */
    public static Prestamo nuevo(LocalDate hoy) {
        return new Prestamo(hoy, hoy.plusDays(DIAS_PRESTAMO), 0);
    }
}
