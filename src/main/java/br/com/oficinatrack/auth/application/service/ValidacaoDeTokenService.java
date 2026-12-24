package br.com.oficinatrack.auth.application.service;

import br.com.oficinatrack.auth.application.port.in.ValidarTokenUseCase;
import br.com.oficinatrack.auth.application.port.out.TokenPort;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Separado do login de propósito: o filtro JWT depende só daqui, e não do AuthenticationManager, que é criado
 * pela própria configuração de segurança que registra o filtro.
 */
@Service
public class ValidacaoDeTokenService implements ValidarTokenUseCase {
    private final TokenPort tokens;

    public ValidacaoDeTokenService(TokenPort tokens) { this.tokens = tokens; }

    @Override
    public Optional<String> usuarioDoToken(String token) { return tokens.usuarioDoToken(token); }
}
