package br.com.oficinatrack.auth.adapter.in.web;

import br.com.oficinatrack.auth.adapter.in.web.dto.LoginRequest;
import br.com.oficinatrack.auth.adapter.in.web.dto.TokenResponse;
import br.com.oficinatrack.auth.application.port.in.AutenticarUsuarioUseCase;
import br.com.oficinatrack.auth.application.port.in.TokenEmitido;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AutenticarUsuarioUseCase autenticarUsuario;

    @InjectMocks
    private AuthController authController;

    @Test
    void deveRealizarLoginComSucessoERetornarToken() {
        LoginRequest request = new LoginRequest();
        request.setUsuario("admin");
        request.setSenha("123456");
        when(autenticarUsuario.autenticar("admin", "123456")).thenReturn(new TokenEmitido("meu.token.jwt", 3600000L));

        ResponseEntity<TokenResponse> response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("meu.token.jwt", response.getBody().getToken());
        assertEquals(3600000L, response.getBody().getExpiraEm());
    }
}
