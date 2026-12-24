package br.com.oficinatrack.auth.adapter.out.security;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenAdapterTest {
    private static final String CHAVE = "minhaChaveSecretaMuitoLongaParaTestesUnitarios123456";

    private final JwtTokenAdapter tokens = new JwtTokenAdapter(CHAVE, 1_800_000L);

    @Test
    void deveEmitirTokenComOUsuarioEAValidadeConfigurada() {
        String token = tokens.emitir("admin_teste");

        assertFalse(token.isBlank());
        assertEquals(Optional.of("admin_teste"), tokens.usuarioDoToken(token));
        assertEquals(1_800_000L, tokens.validadeEmMilissegundos());
    }

    @Test
    void deveRecusarTokenExpiradoMalformadoOuDeOutraChave() {
        String expirado = new JwtTokenAdapter(CHAVE, -60_000L).emitir("admin_teste");
        String deOutraChave = new JwtTokenAdapter("outraChaveSecretaMuitoLongaParaTestesUnitarios1234", 60_000L)
                .emitir("admin_teste");

        assertEquals(Optional.empty(), tokens.usuarioDoToken(expirado));
        assertEquals(Optional.empty(), tokens.usuarioDoToken(deOutraChave));
        assertEquals(Optional.empty(), tokens.usuarioDoToken("abc.def.ghi"));
        assertEquals(Optional.empty(), tokens.usuarioDoToken(""));
    }
}
