import biblioteca.Biblioteca;
import biblioteca.Libro;
import biblioteca.Multa;
import java.time.LocalDate;

/** Pruebas de las multas por retraso (issue #6). Se ejecutan con fechas simuladas. */
public class MultasTest {
    private static int pruebas = 0;
    private static LocalDate hoy;

    private static void comprobar(boolean condicion, String nombre) {
        if (!condicion) throw new AssertionError(nombre);
        pruebas++;
        System.out.println("PASS: " + nombre);
    }

    public static void main(String[] args) {
        hoy = LocalDate.of(2027, 3, 1);
        Biblioteca b = new Biblioteca(() -> hoy);
        Libro libro = b.agregar("Libro A", "Autor A");

        // Devolución a tiempo: el préstamo vence el 15/03.
        b.prestar(libro.id(), "Ana");
        hoy = LocalDate.of(2027, 3, 15);
        comprobar(b.registrarDevolucion(libro.id()).equals("Devolución registrada."),
                "Devolución el día del vencimiento: mensaje sin retraso");
        comprobar(b.multas().isEmpty(), "Devolución a tiempo no crea multa");

        // 10 días tarde: 2,00 €.
        hoy = LocalDate.of(2027, 3, 1);
        b.prestar(libro.id(), "Ana");
        hoy = LocalDate.of(2027, 3, 25);
        comprobar(b.registrarDevolucion(libro.id()).equals("Devolución registrada con retraso de 10 días. Multa de 2,00 €."),
                "10 días tarde: mensaje de retraso con 2,00 €");
        Multa diez = b.multas().get(0);
        comprobar(diez.socio().equals("Ana") && diez.idLibro() == libro.id() && diez.diasRetraso() == 10
                && diez.importe().compareTo(new java.math.BigDecimal("2.00")) == 0
                && diez.estado() == Multa.Estado.PENDIENTE && diez.fechaPago() == null,
                "La multa guarda socio, libro, días, importe, estado pendiente y sin fecha de pago");

        System.out.println(pruebas + " pruebas superadas.");
    }
}
