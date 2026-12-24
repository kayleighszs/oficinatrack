package br.com.oficinatrack.auth.application.service;

import br.com.oficinatrack.auth.application.port.in.AutenticarUsuarioUseCase;
import br.com.oficinatrack.auth.application.port.in.TokenEmitido;
import br.com.oficinatrack.auth.application.port.out.TokenPort;
import br.com.oficinatrack.auth.application.port.out.VerificacaoDeCredenciaisPort;
import org.springframework.stereotype.Service;

@Service
public class AutenticacaoService implements AutenticarUsuarioUseCase {
    private final VerificacaoDeCredenciaisPort credenciais;
    private final TokenPort tokens;

    public AutenticacaoService(VerificacaoDeCredenciaisPort credenciais, TokenPort tokens) {
        this.credenciais = credenciais;
        this.tokens = tokens;
    }

    @Override
    public TokenEmitido autenticar(String usuario, String senha) {
        String autenticado = credenciais.verificar(usuario, senha);
        return new TokenEmitido(tokens.emitir(autenticado), tokens.validadeEmMilissegundos());
    }
}
