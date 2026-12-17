package biblioteca;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Lógica de negocio del catálogo y los préstamos. */
public class Biblioteca {
    private final Map<Integer, Libro> libros = new LinkedHashMap<>();
    private final Map<Integer, Prestamo> prestamos = new HashMap<>();
    private final List<Multa> multas = new ArrayList<>();
    private final Supplier<LocalDate> reloj;
    private int siguienteId = 1;

    public Biblioteca() {
        this(LocalDate::now);
    }

    /** Permite indicar de dónde sale la fecha de hoy, para poder probar fechas concretas. */
    public Biblioteca(Supplier<LocalDate> reloj) {
        this.reloj = reloj;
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

    private static String validar(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El texto no puede estar vacío.");
        }
        return texto.strip();
    }
}
