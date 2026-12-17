package biblioteca;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Multa por devolver un libro con retraso. Es inmutable: pagar o anular crea una copia con el nuevo estado. */
public record Multa(String socio, int idLibro, int diasRetraso, BigDecimal importe, Estado estado, LocalDate fechaPago) {
    public static final BigDecimal IMPORTE_POR_DIA = new BigDecimal("0.20");
    public static final BigDecimal IMPORTE_MAXIMO = new BigDecimal("10.00");

    public enum Estado { PENDIENTE, PAGADA, ANULADA }

    /** Crea una multa pendiente: 0,20 € por día de retraso, sin pasar de 10,00 € por libro. */
    public static Multa nueva(String socio, int idLibro, int diasRetraso) {
        BigDecimal importe = IMPORTE_POR_DIA.multiply(BigDecimal.valueOf(diasRetraso)).min(IMPORTE_MAXIMO);
        return new Multa(socio, idLibro, diasRetraso, importe.setScale(2, RoundingMode.UNNECESSARY), Estado.PENDIENTE, null);
    }

    public boolean pendiente() {
        return estado == Estado.PENDIENTE;
    }

    /** Copia de la multa con el estado final indicado y la fecha en que se cerró. */
    public Multa cerrada(Estado nuevoEstado, LocalDate fecha) {
        return new Multa(socio, idLibro, diasRetraso, importe, nuevoEstado, fecha);
    }

    /** Importe con dos decimales y coma, por ejemplo "2,00". */
    public String importeTexto() {
        return textoImporte(importe);
    }

    static String textoImporte(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }
}
