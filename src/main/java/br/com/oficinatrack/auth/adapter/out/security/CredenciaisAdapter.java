package br.com.oficinatrack.auth.adapter.out.security;

import br.com.oficinatrack.auth.application.port.out.VerificacaoDeCredenciaisPort;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

/** Usa o AuthenticationManager do Spring Security: senha conferida com BCrypt e usuário lido do banco. */
@Component
class CredenciaisAdapter implements VerificacaoDeCredenciaisPort {
    private final AuthenticationManager authenticationManager;

    CredenciaisAdapter(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    @Override
    public String verificar(String usuario, String senha) {
        return authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(usuario, senha)).getName();
    }
}
