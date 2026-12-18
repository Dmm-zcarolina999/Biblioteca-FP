package biblioteca;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Aviso de vencimiento de un préstamo. El préstamo se identifica por idLibro y fechaPrestamo. */
public record Aviso(int idLibro, LocalDate fechaPrestamo, LocalDate fechaVencimiento, Tipo tipo,
                    LocalDate fechaEnvio, Estado estado) {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String BAJA = " Si no quieres recibir estos avisos, pídele al bibliotecario que los desactive.";

    /** Cuándo toca cada aviso, en días que faltan para el vencimiento (negativo si ya ha pasado). */
    public enum Tipo {
        ANTES(2), MISMO_DIA(0), DESPUES(-1);

        private final long diasHastaVencimiento;

        Tipo(long diasHastaVencimiento) {
            this.diasHastaVencimiento = diasHastaVencimiento;
        }

        /** Tipo de aviso que toca cuando faltan esos días para el vencimiento, o null si no toca ninguno. */
        public static Tipo deDias(long diasHastaVencimiento) {
            for (Tipo tipo : values()) {
                if (tipo.diasHastaVencimiento == diasHastaVencimiento) return tipo;
            }
            return null;
        }
    }

    public enum Estado { ENVIADO, ERROR, FALLIDO }

    public Aviso conEstado(Estado nuevoEstado, LocalDate fecha) {
        return new Aviso(idLibro, fechaPrestamo, fechaVencimiento, tipo, fecha, nuevoEstado);
    }

    public String asunto(String titulo) {
        String fecha = fechaVencimiento.format(FECHA);
        return switch (tipo) {
            case ANTES -> "Tu préstamo de \"" + titulo + "\" vence el " + fecha;
            case MISMO_DIA -> "Hoy vence tu préstamo de \"" + titulo + "\"";
            case DESPUES -> "Tu préstamo de \"" + titulo + "\" ha vencido";
        };
    }

    public String cuerpo(String socio, String titulo) {
        String fecha = fechaVencimiento.format(FECHA);
        return switch (tipo) {
            case ANTES -> "Hola " + socio + ": te recordamos que el libro \"" + titulo + "\" vence el " + fecha
                    + ", dentro de 2 días. Puedes devolverlo o renovarlo en la biblioteca." + BAJA;
            case MISMO_DIA -> "Hola " + socio + ": hoy, " + fecha + ", vence el préstamo del libro \"" + titulo
                    + "\". Si lo devuelves hoy no tendrás ninguna multa." + BAJA;
            case DESPUES -> "Hola " + socio + ": el libro \"" + titulo + "\" venció ayer, " + fecha
                    + ", y todavía no lo has devuelto. Al devolverlo se te cobrará una multa de 0,20 € por día"
                    + " de retraso, hasta un máximo de 10,00 € por libro, y no podrás sacar más libros hasta"
                    + " pagarla." + BAJA;
        };
    }
}
