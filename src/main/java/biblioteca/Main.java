package biblioteca;

import java.time.format.DateTimeFormatter;
import java.util.Scanner;

/** Interfaz de consola. */
public class Main {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Clave del bibliotecario: se toma de BIBLIOTECARIO_CLAVE o, si no existe, es "bibliotecario". */
    private static final String CLAVE_BIBLIOTECARIO =
            System.getenv().getOrDefault("BIBLIOTECARIO_CLAVE", "bibliotecario");

    public static void main(String[] args) {
        Biblioteca biblioteca = new Biblioteca();
        biblioteca.agregar("Don Quijote de la Mancha", "Miguel de Cervantes");
        biblioteca.agregar("La metamorfosis", "Franz Kafka");
        try (Scanner entrada = new Scanner(System.in)) {
            while (true) {
                System.out.println("\n=== Biblioteca-FP v1.3 ===");
                System.out.println("1. Listar libros\n2. Añadir libro\n3. Prestar libro\n4. Devolver libro\n5. Eliminar libro\n6. Renovar préstamo\n7. Gestionar multas (bibliotecario)\n8. Registrar socio con email (bibliotecario)\n9. Activar o desactivar avisos de un socio (bibliotecario)\n10. Revisar avisos del día (bibliotecario)\n0. Salir");
                System.out.print("Opción: ");
                if (!entrada.hasNextLine()) return;
                String opcion = entrada.nextLine().strip();
                try {
                    switch (opcion) {
                        case "1" -> {
                            if (biblioteca.listar().isEmpty()) System.out.println("Catálogo vacío.");
                            for (Libro libro : biblioteca.listar()) {
                                String estado = libro.disponible() ? "Disponible" : "Prestado a " + libro.prestatario()
                                        + biblioteca.prestamoDe(libro.id())
                                                .map(p -> " (vence el " + p.fechaVencimiento().format(FECHA) + ")")
                                                .orElse("");
                                System.out.printf("%d | %s | %s | %s%n", libro.id(), libro.titulo(), libro.autor(), estado);
                            }
                        }
                        case "2" -> {
                            String titulo = leer(entrada, "Título: ");
                            String autor = leer(entrada, "Autor: ");
                            Libro libro = biblioteca.agregar(titulo, autor);
                            System.out.println("Libro añadido. ID: " + libro.id());
                        }
                        case "3" -> {
                            int id = Integer.parseInt(leer(entrada, "ID: "));
                            String persona = leer(entrada, "Nombre del prestatario: ");
                            System.out.println(biblioteca.prestar(id, persona) ? "Préstamo registrado." : "Libro inexistente o no disponible.");
                        }
                        case "4" -> {
                            int id = Integer.parseInt(leer(entrada, "ID: "));
                            System.out.println(biblioteca.registrarDevolucion(id));
                        }
                        case "5" -> {
                            int id = Integer.parseInt(leer(entrada, "ID: "));
                            System.out.println(biblioteca.eliminar(id) ? "Libro eliminado." : "Libro inexistente o prestado.");
                        }
                        case "6" -> {
                            int id = Integer.parseInt(leer(entrada, "ID: "));
                            System.out.println("Préstamo renovado. Nueva fecha de vencimiento: "
                                    + biblioteca.renovar(id).format(FECHA) + ".");
                        }
                        case "7" -> gestionarMultas(biblioteca, entrada);
                        case "8" -> registrarSocio(biblioteca, entrada);
                        case "9" -> gestionarAvisos(biblioteca, entrada);
                        case "10" -> revisarAvisos(biblioteca, entrada);
                        case "0" -> { System.out.println("Hasta pronto."); return; }
                        default -> System.out.println("Opción no válida.");
                    }
                } catch (IllegalStateException ex) {
                    System.out.println(ex.getMessage());
                } catch (IllegalArgumentException ex) {
                    System.out.println("Entrada no válida: " + ex.getMessage());
                } catch (java.util.NoSuchElementException ex) {
                    return;
                }
            }
        }
    }

    private static void gestionarMultas(Biblioteca biblioteca, Scanner entrada) {
        if (!esBibliotecario(entrada, "gestionar multas")) return;
        var pendientes = biblioteca.multasPendientes();
        if (pendientes.isEmpty()) {
            System.out.println("No hay multas pendientes.");
            return;
        }
        pendientes.forEach((numero, m) -> System.out.printf("%d | %s | libro %d | %d días | %s €%n",
                numero, m.socio(), m.idLibro(), m.diasRetraso(), m.importeTexto()));
        int numero = Integer.parseInt(leer(entrada, "Número de multa: "));
        String accion = leer(entrada, "Acción (P = pagar, A = anular): ").strip();
        if (accion.equalsIgnoreCase("P")) {
            biblioteca.pagarMulta(numero);
            System.out.println("Multa pagada.");
        } else if (accion.equalsIgnoreCase("A")) {
            biblioteca.anularMulta(numero);
            System.out.println("Multa anulada.");
        } else {
            System.out.println("Acción no válida.");
        }
    }

    private static void registrarSocio(Biblioteca biblioteca, Scanner entrada) {
        if (!esBibliotecario(entrada, "gestionar los avisos")) return;
        String nombre = leer(entrada, "Nombre del socio: ");
        String email = leer(entrada, "Email: ");
        Socio socio = biblioteca.registrarSocio(nombre, email);
        System.out.println("Socio registrado: " + socio.nombre() + " (" + socio.email() + ").");
    }

    private static void gestionarAvisos(Biblioteca biblioteca, Scanner entrada) {
        if (!esBibliotecario(entrada, "gestionar los avisos")) return;
        String nombre = leer(entrada, "Nombre del socio: ");
        String accion = leer(entrada, "Acción (A = activar avisos, D = desactivar avisos): ").strip();
        if (accion.equalsIgnoreCase("A")) {
            System.out.println(biblioteca.activarAvisos(nombre));
        } else if (accion.equalsIgnoreCase("D")) {
            System.out.println(biblioteca.desactivarAvisos(nombre));
        } else {
            System.out.println("Acción no válida.");
        }
    }

    private static void revisarAvisos(Biblioteca biblioteca, Scanner entrada) {
        if (!esBibliotecario(entrada, "gestionar los avisos")) return;
        biblioteca.enviarAvisos().forEach(System.out::println);
    }

    /** Pide la clave del bibliotecario. Si no coincide, escribe el rechazo y devuelve false. */
    private static boolean esBibliotecario(Scanner entrada, String accion) {
        if (CLAVE_BIBLIOTECARIO.equals(leer(entrada, "Clave de bibliotecario: "))) return true;
        System.out.println("Acceso denegado: solo el bibliotecario puede " + accion + ".");
        return false;
    }

    private static String leer(Scanner entrada, String mensaje) {
        System.out.print(mensaje);
        return entrada.nextLine();
    }
}
