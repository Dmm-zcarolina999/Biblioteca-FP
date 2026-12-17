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

    private static String mensajeAlPrestar(Biblioteca b, int id, String socio) {
        try {
            b.prestar(id, socio);
            return "NO HUBO ERROR";
        } catch (IllegalStateException ex) {
            return ex.getMessage();
        }
    }

    private static String mensajeAlCerrar(Runnable accion) {
        try {
            accion.run();
            return "NO HUBO ERROR";
        } catch (IllegalStateException ex) {
            return ex.getMessage();
        }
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

        // Bloqueo mientras la multa está pendiente.
        comprobar(mensajeAlPrestar(b, libro.id(), "Ana").equals(
                "No se puede prestar: el socio tiene una multa pendiente de 2,00 €, hay que pagarla antes de sacar más libros."),
                "Prestar bloqueado con multa pendiente, con el mensaje del diseño");
        comprobar(b.listar().get(0).disponible() && b.prestamoDe(libro.id()).isEmpty(),
                "El préstamo bloqueado no cambia el libro");
        comprobar(b.prestar(libro.id(), "Luis"), "Otro socio sin multas sí puede prestar");
        hoy = LocalDate.of(2027, 3, 26);
        b.devolver(libro.id());

        // Pagar y volver a prestar.
        comprobar(b.multasPendientes().containsKey(1), "La multa figura en la lista de pendientes con su número");
        b.pagarMulta(1);
        comprobar(b.multas().get(0).estado() == Multa.Estado.PAGADA
                && b.multas().get(0).fechaPago().equals(LocalDate.of(2027, 3, 26)),
                "Pagar cambia el estado y guarda la fecha de pago");
        comprobar(b.multasPendientes().isEmpty(), "Una multa pagada ya no está pendiente");
        comprobar(b.prestar(libro.id(), "Ana"), "Tras pagar, el socio puede prestar otra vez");
        comprobar(mensajeAlCerrar(() -> b.pagarMulta(1)).equals("No existe una multa pendiente con ese número."),
                "Pagar una multa ya cerrada se rechaza con el mensaje del diseño");

        // 60 días tarde: se limita a 10,00 €.
        hoy = LocalDate.of(2027, 4, 1);
        b.devolver(libro.id());
        Libro otro = b.agregar("Libro B", "Autor B");
        hoy = LocalDate.of(2027, 5, 1);
        b.prestar(otro.id(), "Marta");
        hoy = LocalDate.of(2027, 5, 15).plusDays(60);
        comprobar(b.registrarDevolucion(otro.id()).equals("Devolución registrada con retraso de 60 días. Multa de 10,00 €."),
                "60 días tarde: el importe se limita a 10,00 € y no 12,00 €");
        comprobar(b.multas().get(1).importe().compareTo(new java.math.BigDecimal("10.00")) == 0,
                "El importe guardado es el máximo de 10,00 €");

        // Anular.
        comprobar(mensajeAlPrestar(b, otro.id(), "marta").equals(
                "No se puede prestar: el socio tiene una multa pendiente de 10,00 €, hay que pagarla antes de sacar más libros."),
                "El bloqueo no depende de mayúsculas en el nombre");
        b.anularMulta(2);
        comprobar(b.multas().get(1).estado() == Multa.Estado.ANULADA
                && b.multas().get(1).fechaPago().equals(hoy),
                "Anular deja la multa registrada como anulada con su fecha");
        comprobar(b.prestar(otro.id(), "Marta"), "Tras anular, el socio puede prestar otra vez");
        comprobar(mensajeAlCerrar(() -> b.anularMulta(2)).equals("No existe una multa pendiente con ese número.")
                && mensajeAlCerrar(() -> b.pagarMulta(99)).equals("No existe una multa pendiente con ese número."),
                "Multa ya cerrada o inexistente se rechaza con el mensaje del diseño");

        System.out.println(pruebas + " pruebas superadas.");
    }
}
