package br.com.oficinatrack.auth.application.port.in;

import java.util.Optional;

public interface ValidarTokenUseCase {
    /** Usuário dono do token, se a assinatura confere e o token não expirou; vazio em qualquer outro caso. */
    Optional<String> usuarioDoToken(String token);
}
