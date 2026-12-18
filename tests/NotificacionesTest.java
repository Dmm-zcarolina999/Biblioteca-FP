import biblioteca.Aviso;
import biblioteca.Biblioteca;
import biblioteca.EnvioEmail;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Pruebas de las notificaciones de vencimiento (issue #9). Se ejecutan con fechas simuladas. */
public class NotificacionesTest {
    private static final String BAJA = " Si no quieres recibir estos avisos, pídele al bibliotecario que los desactive.";
    private static final List<String> SIN_AVISOS = List.of("No hay avisos que enviar hoy.");

    private static int pruebas = 0;
    private static LocalDate hoy;
    private static boolean fallar = false;

    private static void comprobar(boolean condicion, String nombre) {
        if (!condicion) throw new AssertionError(nombre);
        pruebas++;
        System.out.println("PASS: " + nombre);
    }

    private static LocalDate fecha(int dia, int mes) {
        return LocalDate.of(2027, mes, dia);
    }

    private static List<String> correo(String email, String asunto, String cuerpo) {
        return List.of("[EMAIL 09:00] Para: " + email, "Asunto: " + asunto, cuerpo);
    }

    private static List<String> antes(String email, String socio, String titulo, String vence) {
        return correo(email, "Tu préstamo de \"" + titulo + "\" vence el " + vence,
                "Hola " + socio + ": te recordamos que el libro \"" + titulo + "\" vence el " + vence
                        + ", dentro de 2 días. Puedes devolverlo o renovarlo en la biblioteca." + BAJA);
    }

    private static List<String> delDia(String email, String socio, String titulo, String vence) {
        return correo(email, "Hoy vence tu préstamo de \"" + titulo + "\"",
                "Hola " + socio + ": hoy, " + vence + ", vence el préstamo del libro \"" + titulo
                        + "\". Si lo devuelves hoy no tendrás ninguna multa." + BAJA);
    }

    private static List<String> retraso(String email, String socio, String titulo, String vence) {
        return correo(email, "Tu préstamo de \"" + titulo + "\" ha vencido",
                "Hola " + socio + ": el libro \"" + titulo + "\" venció ayer, " + vence
                        + ", y todavía no lo has devuelto. Al devolverlo se te cobrará una multa de 0,20 € por día"
                        + " de retraso, hasta un máximo de 10,00 € por libro, y no podrás sacar más libros hasta"
                        + " pagarla." + BAJA);
    }

    @SafeVarargs
    private static List<String> juntar(List<String>... partes) {
        List<String> todo = new ArrayList<>();
        for (List<String> parte : partes) todo.addAll(parte);
        return todo;
    }

    private static List<String> revisar(Biblioteca b, int dia, int mes) {
        hoy = fecha(dia, mes);
        return b.enviarAvisos(hoy);
    }

    public static void main(String[] args) {
        // Escenario del diseño: tres préstamos que vencen el 10/03/2027.
        hoy = fecha(24, 2);
        Biblioteca b = new Biblioteca(() -> hoy);
        b.registrarSocio("Ana", "ana@correo.es");
        b.registrarSocio("Beto", "beto@correo.es");
        b.registrarSocio("Carla", "carla@correo.es");
        int ana = b.agregar("Libro de Ana", "Autor A").id();
        int beto = b.agregar("Libro de Beto", "Autor B").id();
        int carla = b.agregar("Libro de Carla", "Autor C").id();
        b.prestar(ana, "Ana");
        b.prestar(beto, "Beto");
        b.prestar(carla, "Carla");
        comprobar(b.prestamoDe(ana).get().fechaVencimiento().equals(fecha(10, 3))
                && b.prestamoDe(beto).get().fechaVencimiento().equals(fecha(10, 3))
                && b.prestamoDe(carla).get().fechaVencimiento().equals(fecha(10, 3)),
                "Los tres préstamos vencen el 10/03/2027");

        comprobar(revisar(b, 7, 3).equals(SIN_AVISOS), "07/03: faltan 3 días y no sale ningún aviso");

        List<String> dia08 = revisar(b, 8, 3);
        comprobar(dia08.equals(juntar(
                antes("ana@correo.es", "Ana", "Libro de Ana", "10/03/2027"),
                antes("beto@correo.es", "Beto", "Libro de Beto", "10/03/2027"),
                antes("carla@correo.es", "Carla", "Libro de Carla", "10/03/2027"))),
                "08/03: los tres reciben el aviso previo con el texto del diseño");
        comprobar(dia08.get(0).equals("[EMAIL 09:00] Para: ana@correo.es")
                && dia08.get(1).equals("Asunto: Tu préstamo de \"Libro de Ana\" vence el 10/03/2027")
                && dia08.get(2).equals("Hola Ana: te recordamos que el libro \"Libro de Ana\" vence el 10/03/2027,"
                        + " dentro de 2 días. Puedes devolverlo o renovarlo en la biblioteca."
                        + " Si no quieres recibir estos avisos, pídele al bibliotecario que los desactive."),
                "El aviso previo de Ana coincide palabra por palabra con el diseño");

        comprobar(revisar(b, 9, 3).equals(SIN_AVISOS), "09/03: ningún aviso, el día anterior ya salió el previo");
        b.devolver(beto);
        b.renovar(carla);
        comprobar(b.prestamoDe(beto).isEmpty() && b.prestamoDe(carla).get().fechaVencimiento().equals(fecha(24, 3)),
                "09/03: Beto devuelve y Carla renueva hasta el 24/03/2027");

        comprobar(revisar(b, 10, 3).equals(delDia("ana@correo.es", "Ana", "Libro de Ana", "10/03/2027")),
                "10/03: solo Ana recibe el aviso del día; Beto devolvió y a Carla ya no le toca");
        comprobar(revisar(b, 11, 3).equals(retraso("ana@correo.es", "Ana", "Libro de Ana", "10/03/2027")),
                "11/03: solo Ana recibe el aviso de retraso con el texto del diseño");
        comprobar(revisar(b, 12, 3).equals(SIN_AVISOS), "12/03: no hay más avisos para Ana");

        long deAna = b.avisos().stream().filter(a -> a.idLibro() == ana).count();
        comprobar(deAna == 3 && b.avisos().stream().filter(a -> a.idLibro() == ana)
                        .map(Aviso::tipo).toList().equals(List.of(Aviso.Tipo.ANTES, Aviso.Tipo.MISMO_DIA, Aviso.Tipo.DESPUES))
                        && b.avisos().stream().filter(a -> a.idLibro() == ana)
                        .allMatch(a -> a.estado() == Aviso.Estado.ENVIADO),
                "Ana recibe exactamente 3 avisos: antes, del día y de retraso, todos enviados");
        comprobar(b.avisos().stream().filter(a -> a.idLibro() == beto).count() == 1,
                "Beto solo recibió el aviso previo antes de devolver");

        comprobar(revisar(b, 21, 3).equals(SIN_AVISOS), "21/03: Carla aún no tiene aviso con su nueva fecha");
        comprobar(revisar(b, 22, 3).equals(antes("carla@correo.es", "Carla", "Libro de Carla", "24/03/2027")),
                "22/03: Carla recibe el aviso previo con el nuevo vencimiento 24/03/2027");
        comprobar(revisar(b, 24, 3).equals(delDia("carla@correo.es", "Carla", "Libro de Carla", "24/03/2027")),
                "24/03: Carla recibe el aviso del día");
        comprobar(revisar(b, 25, 3).equals(retraso("carla@correo.es", "Carla", "Libro de Carla", "24/03/2027")),
                "25/03: Carla recibe el aviso de retraso si no devuelve");
        comprobar(b.avisos().stream().filter(a -> a.idLibro() == carla).count() == 4
                        && b.avisos().stream().filter(a -> a.idLibro() == carla && a.fechaVencimiento().equals(fecha(24, 3))).count() == 3,
                "Carla tiene 4 avisos: 1 con el vencimiento antiguo y 3 con el nuevo");

        System.out.println(pruebas + " pruebas superadas.");
    }
}
