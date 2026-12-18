package biblioteca;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Lógica de negocio del catálogo y los préstamos. */
public class Biblioteca {
    private final Map<Integer, Libro> libros = new LinkedHashMap<>();
    private final Map<Integer, Prestamo> prestamos = new HashMap<>();
    private final List<Multa> multas = new ArrayList<>();
    private final Map<String, Socio> socios = new LinkedHashMap<>();
    private final List<Aviso> avisos = new ArrayList<>();
    private final Supplier<LocalDate> reloj;
    private final EnvioEmail envio;
    private int siguienteId = 1;

    public Biblioteca() {
        this(LocalDate::now);
    }

    /** Permite indicar de dónde sale la fecha de hoy, para poder probar fechas concretas. */
    public Biblioteca(Supplier<LocalDate> reloj) {
        this(reloj, EnvioEmail.SIMULADO);
    }

    /** Permite indicar también el canal de email, por ejemplo para simular que un envío falla. */
    public Biblioteca(Supplier<LocalDate> reloj, EnvioEmail envio) {
        this.reloj = reloj;
        this.envio = envio;
    }

    public Libro agregar(String titulo, String autor) {
        Libro libro = new Libro(siguienteId, validar(titulo), validar(autor), null);
        libros.put(siguienteId++, libro);
        return libro;
    }

    public List<Libro> listar() {
        return new ArrayList<>(libros.values());
    }

    /**
     * Presta un libro. Devuelve false si no existe o no está disponible.
     * Lanza IllegalStateException con el mensaje del diseño si el socio tiene multas pendientes.
     */
    public boolean prestar(int id, String persona) {
        Libro libro = libros.get(id);
        if (libro == null || !libro.disponible()) return false;
        String socio = validar(persona);
        BigDecimal pendiente = deudaPendiente(socio);
        if (pendiente.signum() > 0) {
            throw new IllegalStateException("No se puede prestar: el socio tiene una multa pendiente de "
                    + Multa.textoImporte(pendiente) + " €, hay que pagarla antes de sacar más libros.");
        }
        libros.put(id, new Libro(id, libro.titulo(), libro.autor(), socio));
        prestamos.put(id, Prestamo.nuevo(reloj.get()));
        return true;
    }

    public boolean devolver(int id) {
        try {
            registrarDevolucion(id);
            return true;
        } catch (IllegalStateException ex) {
            return false;
        }
    }

    /**
     * Devuelve un libro y devuelve el mensaje del diseño. Si hay retraso crea una multa pendiente.
     * Lanza IllegalStateException si el libro no existe o no estaba prestado.
     */
    public String registrarDevolucion(int id) {
        Libro libro = libros.get(id);
        if (libro == null || libro.disponible()) {
            throw new IllegalStateException("Libro inexistente o no prestado.");
        }
        Prestamo prestamo = prestamos.get(id);
        long dias = prestamo == null ? 0 : ChronoUnit.DAYS.between(prestamo.fechaVencimiento(), reloj.get());
        libros.put(id, new Libro(id, libro.titulo(), libro.autor(), null));
        prestamos.remove(id);
        if (dias <= 0) return "Devolución registrada.";
        Multa multa = Multa.nueva(libro.prestatario(), id, (int) dias);
        multas.add(multa);
        return "Devolución registrada con retraso de " + dias + " días. Multa de " + multa.importeTexto() + " €.";
    }

    public boolean eliminar(int id) {
        Libro libro = libros.get(id);
        if (libro == null || !libro.disponible()) return false;
        libros.remove(id);
        return true;
    }

    /** Devuelve los datos del préstamo activo de un libro, si lo tiene. */
    public Optional<Prestamo> prestamoDe(int id) {
        return Optional.ofNullable(prestamos.get(id));
    }

    /**
     * Renueva el préstamo de un libro y devuelve la nueva fecha de vencimiento.
     * Lanza IllegalStateException con el mensaje del diseño si no se puede renovar.
     */
    public LocalDate renovar(int id) {
        Prestamo prestamo = prestamos.get(id);
        if (prestamo == null) {
            throw new IllegalStateException("No se puede renovar: el libro no tiene un préstamo activo.");
        }
        if (reloj.get().isAfter(prestamo.fechaVencimiento())) {
            throw new IllegalStateException("No se puede renovar: el préstamo tiene retraso, hay que devolver el libro.");
        }
        if (prestamo.renovaciones() >= Prestamo.MAX_RENOVACIONES) {
            throw new IllegalStateException("No se puede renovar: se ha alcanzado el máximo de "
                    + Prestamo.MAX_RENOVACIONES + " renovaciones.");
        }
        Prestamo renovado = new Prestamo(prestamo.fechaPrestamo(),
                prestamo.fechaVencimiento().plusDays(Prestamo.DIAS_RENOVACION),
                prestamo.renovaciones() + 1);
        prestamos.put(id, renovado);
        return renovado.fechaVencimiento();
    }

    /** Multas pendientes con su número (1, 2, 3...), que no cambia al cerrar otras multas. */
    public Map<Integer, Multa> multasPendientes() {
        Map<Integer, Multa> resultado = new LinkedHashMap<>();
        for (int i = 0; i < multas.size(); i++) {
            if (multas.get(i).pendiente()) resultado.put(i + 1, multas.get(i));
        }
        return resultado;
    }

    /** Todas las multas, también las pagadas y anuladas, en orden de creación. */
    public List<Multa> multas() {
        return new ArrayList<>(multas);
    }

    /** Marca como pagada una multa pendiente. Lanza IllegalStateException si no existe o ya está cerrada. */
    public void pagarMulta(int numero) {
        cerrarMulta(numero, Multa.Estado.PAGADA);
    }

    /** Anula una multa pendiente. Lanza IllegalStateException si no existe o ya está cerrada. */
    public void anularMulta(int numero) {
        cerrarMulta(numero, Multa.Estado.ANULADA);
    }

    private void cerrarMulta(int numero, Multa.Estado estado) {
        if (numero < 1 || numero > multas.size() || !multas.get(numero - 1).pendiente()) {
            throw new IllegalStateException("No existe una multa pendiente con ese número.");
        }
        multas.set(numero - 1, multas.get(numero - 1).cerrada(estado, reloj.get()));
    }

    private BigDecimal deudaPendiente(String socio) {
        return multas.stream()
                .filter(m -> m.pendiente() && m.socio().equalsIgnoreCase(socio))
                .map(Multa::importe)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Registra un socio con su email y los avisos activados. Si ya existe, actualiza el email y conserva los avisos. */
    public Socio registrarSocio(String nombre, String email) {
        String nombreLimpio = validar(nombre);
        String emailLimpio = validar(email);
        if (!emailLimpio.contains("@")) {
            throw new IllegalArgumentException("El email no es válido.");
        }
        Socio anterior = socios.get(clave(nombreLimpio));
        Socio socio = new Socio(anterior == null ? nombreLimpio : anterior.nombre(), emailLimpio,
                anterior == null || anterior.avisosActivados());
        socios.put(clave(nombreLimpio), socio);
        return socio;
    }

    public Optional<Socio> socio(String nombre) {
        return nombre == null ? Optional.empty() : Optional.ofNullable(socios.get(clave(nombre)));
    }

    public List<Socio> socios() {
        return new ArrayList<>(socios.values());
    }

    /** Activa los avisos de un socio y devuelve el mensaje del diseño. */
    public String activarAvisos(String nombre) {
        Socio socio = cambiarAvisos(nombre, true);
        return "Avisos activados para " + socio.nombre() + ".";
    }

    /** Desactiva los avisos de un socio y devuelve el mensaje del diseño. */
    public String desactivarAvisos(String nombre) {
        Socio socio = cambiarAvisos(nombre, false);
        return "Avisos desactivados para " + socio.nombre() + ".";
    }

    private Socio cambiarAvisos(String nombre, boolean activados) {
        Socio socio = socio(nombre).orElseThrow(() -> new IllegalStateException("No existe el socio " + nombre + "."));
        Socio nuevo = new Socio(socio.nombre(), socio.email(), activados);
        socios.put(clave(socio.nombre()), nuevo);
        return nuevo;
    }

    /** Todos los avisos guardados, en orden de creación. */
    public List<Aviso> avisos() {
        return new ArrayList<>(avisos);
    }

    /** Revisión de las 09:00 con la fecha de hoy del reloj. */
    public List<String> enviarAvisos() {
        return enviarAvisos(reloj.get());
    }

    /**
     * Revisión de las 09:00 de la fecha indicada: reintenta los avisos con error del día anterior y envía los
     * que tocan hoy (2 días antes, el mismo día y 1 día después del vencimiento). Devuelve las líneas que hay
     * que escribir por consola, con los textos del diseño.
     */
    public List<String> enviarAvisos(LocalDate hoy) {
        List<String> salida = new ArrayList<>();
        reintentarAvisos(hoy, salida);
        for (Libro libro : libros.values()) {
            Prestamo prestamo = prestamos.get(libro.id());
            if (libro.disponible() || prestamo == null) continue;
            Aviso.Tipo tipo = Aviso.Tipo.deDias(ChronoUnit.DAYS.between(hoy, prestamo.fechaVencimiento()));
            if (tipo == null) continue;
            Optional<Socio> socio = socioConAvisos(libro.prestatario());
            if (socio.isEmpty() || yaAvisado(libro.id(), prestamo, tipo)) continue;
            Aviso aviso = new Aviso(libro.id(), prestamo.fechaPrestamo(), prestamo.fechaVencimiento(), tipo,
                    hoy, Aviso.Estado.ENVIADO);
            try {
                enviar(aviso, libro, socio.get(), salida);
                avisos.add(aviso);
            } catch (IOException | RuntimeException ex) {
                avisos.add(aviso.conEstado(Aviso.Estado.ERROR, hoy));
                salida.add("[EMAIL 09:00] Error al enviar el aviso a " + socio.get().email() + ". Se reintentará mañana.");
            }
        }
        if (salida.isEmpty()) salida.add("No hay avisos que enviar hoy.");
        return salida;
    }

    /** Un único reintento, al día siguiente. Se cancela si el libro se devolvió o renovó, o el socio ya no acepta avisos. */
    private void reintentarAvisos(LocalDate hoy, List<String> salida) {
        List<Aviso> resultado = new ArrayList<>();
        for (Aviso aviso : avisos) {
            if (aviso.estado() != Aviso.Estado.ERROR || !aviso.fechaEnvio().isBefore(hoy)) {
                resultado.add(aviso);
                continue;
            }
            Libro libro = libros.get(aviso.idLibro());
            Prestamo prestamo = prestamos.get(aviso.idLibro());
            boolean vigente = libro != null && !libro.disponible() && prestamo != null
                    && prestamo.fechaPrestamo().equals(aviso.fechaPrestamo())
                    && prestamo.fechaVencimiento().equals(aviso.fechaVencimiento());
            Optional<Socio> socio = vigente ? socioConAvisos(libro.prestatario()) : Optional.empty();
            if (socio.isEmpty()) continue;
            try {
                enviar(aviso, libro, socio.get(), salida);
                resultado.add(aviso.conEstado(Aviso.Estado.ENVIADO, hoy));
            } catch (IOException | RuntimeException ex) {
                resultado.add(aviso.conEstado(Aviso.Estado.FALLIDO, hoy));
                salida.add("[EMAIL 09:00] Error al reenviar el aviso a " + socio.get().email()
                        + ". No se volverá a intentar.");
            }
        }
        avisos.clear();
        avisos.addAll(resultado);
    }

    private void enviar(Aviso aviso, Libro libro, Socio socio, List<String> salida) throws IOException {
        String asunto = aviso.asunto(libro.titulo());
        String cuerpo = aviso.cuerpo(socio.nombre(), libro.titulo());
        envio.enviar(socio.email(), asunto, cuerpo);
        salida.add("[EMAIL 09:00] Para: " + socio.email());
        salida.add("Asunto: " + asunto);
        salida.add(cuerpo);
    }

    private Optional<Socio> socioConAvisos(String nombre) {
        return socio(nombre).filter(s -> s.avisosActivados() && !s.email().isBlank());
    }

    private boolean yaAvisado(int idLibro, Prestamo prestamo, Aviso.Tipo tipo) {
        return avisos.stream().anyMatch(a -> a.idLibro() == idLibro
                && a.fechaPrestamo().equals(prestamo.fechaPrestamo())
                && a.fechaVencimiento().equals(prestamo.fechaVencimiento())
                && a.tipo() == tipo);
    }

    private static String clave(String nombre) {
        return nombre.strip().toLowerCase(Locale.ROOT);
    }

    private static String validar(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El texto no puede estar vacío.");
        }
        return texto.strip();
    }
}
