package br.com.oficinatrack.auth.application.service;

import br.com.oficinatrack.auth.application.port.in.TokenEmitido;
import br.com.oficinatrack.auth.application.port.out.TokenPort;
import br.com.oficinatrack.auth.application.port.out.VerificacaoDeCredenciaisPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutenticacaoServiceTest {
    @Mock VerificacaoDeCredenciaisPort credenciais;
    @Mock TokenPort tokens;
    @InjectMocks AutenticacaoService service;

    @Test
    void emiteOTokenParaOUsuarioAutenticado() {
        when(credenciais.verificar("Gestor", "senha")).thenReturn("gestor");
        when(tokens.emitir("gestor")).thenReturn("jwt");
        when(tokens.validadeEmMilissegundos()).thenReturn(1000L);

        assertEquals(new TokenEmitido("jwt", 1000L), service.autenticar("Gestor", "senha"));
    }

    @Test
    void credenciaisRecusadasNaoEmitemToken() {
        when(credenciais.verificar("gestor", "errada")).thenThrow(new IllegalStateException("recusada"));

        assertThrows(IllegalStateException.class, () -> service.autenticar("gestor", "errada"));
        verifyNoInteractions(tokens);
    }

    @Test
    void validacaoDelegaAoToken() {
        when(tokens.usuarioDoToken("jwt")).thenReturn(Optional.of("gestor"));

        assertEquals(Optional.of("gestor"), new ValidacaoDeTokenService(tokens).usuarioDoToken("jwt"));
    }
}
