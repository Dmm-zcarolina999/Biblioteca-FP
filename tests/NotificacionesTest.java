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

        // Un solo envío por préstamo, tipo y fecha de vencimiento.
        hoy = fecha(24, 2);
        Biblioteca u = new Biblioteca(() -> hoy);
        u.registrarSocio("Ana", "ana@correo.es");
        int idU = u.agregar("Libro U", "Autor").id();
        u.prestar(idU, "Ana");
        comprobar(revisar(u, 8, 3).equals(antes("ana@correo.es", "Ana", "Libro U", "10/03/2027")),
                "Primera revisión del 08/03: sale el aviso previo");
        comprobar(revisar(u, 8, 3).equals(SIN_AVISOS) && u.avisos().size() == 1,
                "Revisar otra vez el mismo día no repite el aviso ni crea otro registro");
        comprobar(u.enviarAvisos().equals(SIN_AVISOS) && u.avisos().size() == 1,
                "La revisión con el reloj tampoco repite el aviso del mismo día");

        // Fallo de envío: un único reintento al día siguiente y después FALLIDO.
        EnvioEmail canal = (email, asunto, cuerpo) -> {
            if (fallar) throw new IOException("sin conexión");
        };
        hoy = fecha(24, 2);
        fallar = true;
        Biblioteca f = new Biblioteca(() -> hoy, canal);
        f.registrarSocio("Ana", "ana@correo.es");
        int idF = f.agregar("Libro F", "Autor").id();
        f.prestar(idF, "Ana");
        comprobar(revisar(f, 8, 3).equals(List.of("[EMAIL 09:00] Error al enviar el aviso a ana@correo.es. Se reintentará mañana.")),
                "08/03: si falla el envío sale el mensaje de error del diseño");
        comprobar(f.avisos().size() == 1 && f.avisos().get(0).estado() == Aviso.Estado.ERROR
                        && f.avisos().get(0).fechaEnvio().equals(fecha(8, 3))
                        && f.avisos().get(0).tipo() == Aviso.Tipo.ANTES
                        && f.avisos().get(0).fechaVencimiento().equals(fecha(10, 3)),
                "El aviso fallido se guarda con estado ERROR, tipo, vencimiento y fecha del intento");
        comprobar(revisar(f, 8, 3).equals(SIN_AVISOS) && f.avisos().get(0).estado() == Aviso.Estado.ERROR,
                "El reintento no se hace el mismo día, solo al día siguiente");
        comprobar(revisar(f, 9, 3).equals(List.of("[EMAIL 09:00] Error al reenviar el aviso a ana@correo.es. No se volverá a intentar.")),
                "09/03: si falla también el reintento sale el mensaje del diseño");
        comprobar(f.avisos().size() == 1 && f.avisos().get(0).estado() == Aviso.Estado.FALLIDO
                        && f.avisos().get(0).fechaEnvio().equals(fecha(9, 3)),
                "Tras el segundo fallo el aviso queda FALLIDO con la fecha del reintento");
        fallar = false;
        comprobar(revisar(f, 10, 3).equals(delDia("ana@correo.es", "Ana", "Libro F", "10/03/2027"))
                        && f.avisos().get(0).estado() == Aviso.Estado.FALLIDO && f.avisos().size() == 2,
                "Un aviso FALLIDO no se vuelve a intentar y el aviso del día sale con normalidad");

        // Fallo y reintento correcto: se reenvía con el mismo texto.
        hoy = fecha(24, 2);
        fallar = true;
        Biblioteca r = new Biblioteca(() -> hoy, canal);
        r.registrarSocio("Ana", "ana@correo.es");
        int idR = r.agregar("Libro R", "Autor").id();
        r.prestar(idR, "Ana");
        revisar(r, 8, 3);
        fallar = false;
        comprobar(revisar(r, 9, 3).equals(antes("ana@correo.es", "Ana", "Libro R", "10/03/2027")),
                "09/03: el reintento correcto envía el mismo texto del aviso previo");
        comprobar(r.avisos().size() == 1 && r.avisos().get(0).estado() == Aviso.Estado.ENVIADO
                        && r.avisos().get(0).fechaEnvio().equals(fecha(9, 3)),
                "Tras el reintento correcto el aviso pasa a ENVIADO");
        comprobar(revisar(r, 10, 3).equals(delDia("ana@correo.es", "Ana", "Libro R", "10/03/2027")),
                "El aviso del día del 10/03 se envía con normalidad");

        // Un reintento pendiente se cancela si el libro se devuelve o se renueva antes.
        hoy = fecha(24, 2);
        fallar = true;
        Biblioteca c = new Biblioteca(() -> hoy, canal);
        c.registrarSocio("Ana", "ana@correo.es");
        c.registrarSocio("Beto", "beto@correo.es");
        int idDevuelto = c.agregar("Libro devuelto", "Autor").id();
        int idRenovado = c.agregar("Libro renovado", "Autor").id();
        c.prestar(idDevuelto, "Ana");
        c.prestar(idRenovado, "Beto");
        revisar(c, 8, 3);
        fallar = false;
        hoy = fecha(9, 3);
        c.devolver(idDevuelto);
        c.renovar(idRenovado);
        comprobar(revisar(c, 9, 3).equals(SIN_AVISOS) && c.avisos().isEmpty(),
                "09/03: devolver o renovar cancela el reintento pendiente");

        // Socio con avisos desactivados.
        hoy = fecha(24, 2);
        Biblioteca d = new Biblioteca(() -> hoy);
        d.registrarSocio("Ana", "ana@correo.es");
        int idD = d.agregar("Libro D", "Autor").id();
        d.prestar(idD, "Ana");
        comprobar(d.desactivarAvisos("Ana").equals("Avisos desactivados para Ana."),
                "Desactivar los avisos devuelve el mensaje del diseño");
        comprobar(revisar(d, 8, 3).equals(SIN_AVISOS) && revisar(d, 10, 3).equals(SIN_AVISOS)
                        && revisar(d, 11, 3).equals(SIN_AVISOS) && d.avisos().isEmpty(),
                "Con los avisos desactivados no sale ni se guarda ningún aviso");
        comprobar(d.activarAvisos("Ana").equals("Avisos activados para Ana."),
                "Activar los avisos devuelve el mensaje del diseño");
        comprobar(revisar(d, 11, 3).equals(retraso("ana@correo.es", "Ana", "Libro D", "10/03/2027")),
                "Al activarlos de nuevo vuelven los avisos que toquen ese día");

        hoy = fecha(24, 2);
        Biblioteca p = new Biblioteca(() -> hoy);
        p.registrarSocio("Ana", "ana@correo.es");
        int idP = p.agregar("Libro P", "Autor").id();
        p.prestar(idP, "Ana");
        revisar(p, 8, 3);
        p.desactivarAvisos("Ana");
        comprobar(revisar(p, 10, 3).equals(SIN_AVISOS) && p.avisos().size() == 1,
                "Desactivar los avisos cancela también los previstos para los días siguientes");

        // Socios sin registrar o sin avisos que cumplan las condiciones.
        hoy = fecha(24, 2);
        Biblioteca n = new Biblioteca(() -> hoy);
        int idN = n.agregar("Libro N", "Autor").id();
        n.prestar(idN, "Persona sin registrar");
        comprobar(revisar(n, 8, 3).equals(SIN_AVISOS) && n.avisos().isEmpty(),
                "Un prestatario que no es socio registrado no recibe avisos");

        // Nombre de socio sin distinguir mayúsculas.
        hoy = fecha(24, 2);
        Biblioteca m = new Biblioteca(() -> hoy);
        m.registrarSocio("Ana", "ana@correo.es");
        int idM = m.agregar("Libro M", "Autor").id();
        m.prestar(idM, "ANA");
        comprobar(m.socio("aNa").isPresent() && m.socio("aNa").get().nombre().equals("Ana"),
                "El socio se encuentra con cualquier combinación de mayúsculas");
        comprobar(revisar(m, 8, 3).equals(antes("ana@correo.es", "Ana", "Libro M", "10/03/2027")),
                "Prestar a \"ANA\" avisa al socio registrado como \"Ana\" y lo saluda con su nombre");
        comprobar(m.desactivarAvisos("aNA").equals("Avisos desactivados para Ana.")
                        && !m.socio("ana").get().avisosActivados(),
                "Desactivar los avisos con otras mayúsculas afecta al mismo socio");
        m.registrarSocio("ANA", "nuevo@correo.es");
        comprobar(m.socios().size() == 1 && m.socio("Ana").get().email().equals("nuevo@correo.es")
                        && m.socio("Ana").get().nombre().equals("Ana") && !m.socio("Ana").get().avisosActivados(),
                "Registrar otra vez con otras mayúsculas actualiza el email y conserva el nombre y los avisos desactivados");

        System.out.println(pruebas + " pruebas superadas.");
    }
}
