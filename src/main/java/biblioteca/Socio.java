package biblioteca;

/** Socio con sus datos de contacto para los avisos. Se identifica por el nombre, sin distinguir mayúsculas. */
public record Socio(String nombre, String email, boolean avisosActivados) {
}
