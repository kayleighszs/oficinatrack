package br.com.oficinatrack.auth.application.port.out;

import java.util.Optional;

public interface TokenPort {
    String emitir(String username);

    long validadeEmMilissegundos();

    Optional<String> usuarioDoToken(String token);
}
