package br.com.oficinatrack.auth.adapter.in.web;

import br.com.oficinatrack.auth.adapter.in.web.dto.LoginRequest;
import br.com.oficinatrack.auth.adapter.in.web.dto.TokenResponse;
import br.com.oficinatrack.auth.application.port.in.AutenticarUsuarioUseCase;
import br.com.oficinatrack.auth.application.port.in.TokenEmitido;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Autenticação", description = "Endpoints para gestão de login e emissão de tokens JWT")
@RestController
@RequestMapping("/auth")
@SecurityRequirements
public class AuthController {

    private final AutenticarUsuarioUseCase autenticarUsuario;

    public AuthController(AutenticarUsuarioUseCase autenticarUsuario) {
        this.autenticarUsuario = autenticarUsuario;
    }

    @Operation(summary = "Realizar Login", description = "Autentica um utilizador no sistema utilizando credenciais válidas e devolve o token JWT de acesso.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login efetuado com sucesso. Token gerado."),
            @ApiResponse(responseCode = "401", description = "Credenciais inválidas (Utilizador ou senha incorretos)"),
            @ApiResponse(responseCode = "400", description = "Corpo da requisição ausente ou malformado")
    })
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest request) {
        TokenEmitido emitido = autenticarUsuario.autenticar(request.getUsuario(), request.getSenha());
        return ResponseEntity.ok(new TokenResponse(emitido.token(), emitido.expiraEm()));
    }
}
