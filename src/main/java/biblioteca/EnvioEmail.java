package biblioteca;

import java.io.IOException;

/** Canal por el que sale un email. Lanza IOException si el envío falla. */
@FunctionalInterface
public interface EnvioEmail {
    /** Envío simulado: no sale ningún email real, el aviso solo se escribe por consola. Nunca falla. */
    EnvioEmail SIMULADO = (email, asunto, cuerpo) -> { };

    void enviar(String email, String asunto, String cuerpo) throws IOException;
}
