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

    private static String validar(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El texto no puede estar vacío.");
        }
        return texto.strip();
    }
}
