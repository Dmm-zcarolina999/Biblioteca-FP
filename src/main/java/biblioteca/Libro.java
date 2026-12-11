package biblioteca;

/** Modelo inmutable de un libro del catálogo. */
public record Libro(int id, String titulo, String autor, String prestatario) {
    public boolean disponible() {
        return prestatario == null;
    }
}
