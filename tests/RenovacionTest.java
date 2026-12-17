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

        System.out.println(pruebas + " pruebas superadas.");
    }
}
