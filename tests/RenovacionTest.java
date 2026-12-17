import biblioteca.Biblioteca;
import biblioteca.Libro;
import java.time.LocalDate;

/** Pruebas de la renovación de préstamos (issue #3). Se ejecutan con fechas simuladas. */
public class RenovacionTest {
    private static int pruebas = 0;
    private static LocalDate hoy;

    private static void comprobar(boolean condicion, String nombre) {
        if (!condicion) throw new AssertionError(nombre);
        pruebas++;
        System.out.println("PASS: " + nombre);
    }

    private static String mensajeDeError(Biblioteca b, int id) {
        try {
            b.renovar(id);
            return "NO HUBO ERROR";
        } catch (IllegalStateException ex) {
            return ex.getMessage();
        }
    }

    public static void main(String[] args) {
        hoy = LocalDate.of(2027, 2, 15);
        Biblioteca b = new Biblioteca(() -> hoy);
        Libro libro = b.agregar("Libro A", "Autor A");
        b.prestar(libro.id(), "Ana");

        comprobar(b.prestamoDe(libro.id()).get().fechaVencimiento().equals(LocalDate.of(2027, 3, 1))
                && b.prestamoDe(libro.id()).get().renovaciones() == 0,
                "Préstamo nuevo vence a los 14 días y sin renovaciones");

        hoy = LocalDate.of(2027, 2, 25);
        LocalDate primera = b.renovar(libro.id());
        comprobar(primera.equals(LocalDate.of(2027, 3, 15)), "Primera renovación: vence el 15/03");

        hoy = LocalDate.of(2027, 3, 10);
        LocalDate segunda = b.renovar(libro.id());
        comprobar(segunda.equals(LocalDate.of(2027, 3, 29)), "Segunda renovación: vence el 29/03");

        comprobar(b.prestamoDe(libro.id()).get().renovaciones() == 2, "Se guarda el número de renovaciones");

        hoy = LocalDate.of(2027, 3, 20);
        comprobar(mensajeDeError(b, libro.id()).equals(
                "No se puede renovar: se ha alcanzado el máximo de 2 renovaciones."),
                "Tercera renovación rechazada con el mensaje del diseño");
        comprobar(b.prestamoDe(libro.id()).get().fechaVencimiento().equals(LocalDate.of(2027, 3, 29)),
                "La renovación rechazada no cambia el vencimiento");

        hoy = LocalDate.of(2027, 3, 30);
        comprobar(mensajeDeError(b, libro.id()).equals(
                "No se puede renovar: el préstamo tiene retraso, hay que devolver el libro."),
                "Préstamo con retraso rechazado con el mensaje del diseño");

        hoy = LocalDate.of(2027, 2, 15);
        Libro otro = b.agregar("Libro B", "Autor B");
        b.prestar(otro.id(), "Luis");
        hoy = LocalDate.of(2027, 3, 2);
        comprobar(mensajeDeError(b, otro.id()).equals(
                "No se puede renovar: el préstamo tiene retraso, hay que devolver el libro."),
                "Retraso sin renovaciones previas también se rechaza");

        Libro libre = b.agregar("Libro C", "Autor C");
        comprobar(mensajeDeError(b, libre.id()).equals(
                "No se puede renovar: el libro no tiene un préstamo activo."),
                "Libro sin préstamo rechazado con el mensaje del diseño");

        hoy = LocalDate.of(2027, 4, 1);
        b.devolver(libro.id());
        comprobar(b.prestamoDe(libro.id()).isEmpty(), "Al devolver se descartan los datos del préstamo");

        System.out.println(pruebas + " pruebas superadas.");
    }
}
