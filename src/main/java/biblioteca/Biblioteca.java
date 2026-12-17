package biblioteca;

import java.time.LocalDate;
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

    public boolean prestar(int id, String persona) {
        Libro libro = libros.get(id);
        if (libro == null || !libro.disponible()) return false;
        libros.put(id, new Libro(id, libro.titulo(), libro.autor(), validar(persona)));
        prestamos.put(id, Prestamo.nuevo(reloj.get()));
        return true;
    }

    public boolean devolver(int id) {
        Libro libro = libros.get(id);
        if (libro == null || libro.disponible()) return false;
        libros.put(id, new Libro(id, libro.titulo(), libro.autor(), null));
        prestamos.remove(id);
        return true;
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

    private static String validar(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El texto no puede estar vacío.");
        }
        return texto.strip();
    }
}
