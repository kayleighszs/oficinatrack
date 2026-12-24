package br.com.oficinatrack.integration;

import br.com.oficinatrack.IntegrationTestBase;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fixa o comportamento de login e da validação do JWT antes da refatoração hexagonal do módulo de autenticação.
 */
class AutenticacaoCaracterizacaoIntegrationTest extends IntegrationTestBase {

    private static final String CREDENCIAIS_INVALIDAS =
            "Credenciais inválidas. Verifique o utilizador e a senha informados.";

    @Value("${api.security.token.secret}")
    String segredo;

    private ResultActions login(String corpo) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private ResultActions listarPecas(String authorization) throws Exception {
        return mockMvc.perform(get("/pecas").header("Authorization", authorization));
    }

    private String tokenAssinado(String assunto, String chave, long expiraEmMs) {
        return Jwts.builder()
                .setSubject(assunto)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiraEmMs))
                .signWith(Keys.hmacShaKeyFor(chave.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }

    @Test
    @DisplayName("login válido devolve só token e validade em milissegundos")
    void loginValido() throws Exception {
        String resposta = login("{\"usuario\":\"gestor\",\"senha\":\"gestor123\"}")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<Map<String, Object>>read(resposta, "$").keySet()).containsExactly("token", "expiraEm");
        assertThat(((Number) JsonPath.read(resposta, "$.expiraEm")).longValue()).isEqualTo(1800000L);
        listarPecas("Bearer " + JsonPath.read(resposta, "$.token")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("senha errada, usuário inexistente ou corpo vazio devolvem 401 com a mesma mensagem")
    void credenciaisInvalidas() throws Exception {
        for (String corpo : new String[]{"{\"usuario\":\"gestor\",\"senha\":\"errada\"}",
                "{\"usuario\":\"ninguem\",\"senha\":\"gestor123\"}", "{}"}) {
            login(corpo).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensagem").value(CREDENCIAIS_INVALIDAS));
        }
    }

    @Test
    @DisplayName("token malformado, expirado, de outra chave ou de usuário inexistente não autentica")
    void tokensRecusados() throws Exception {
        String outraChave = "outra-chave-com-mais-de-trinta-e-dois-caracteres-0123456789";
        for (String authorization : new String[]{"Bearer abc.def.ghi", "Bearer ",
                "Bearer " + tokenAssinado("gestor", segredo, -60_000),
                "Bearer " + tokenAssinado("gestor", outraChave, 60_000),
                "Bearer " + tokenAssinado("ninguem", segredo, 60_000),
                "Basic Z2VzdG9yOmdlc3RvcjEyMw=="}) {
            listarPecas(authorization).andExpect(status().isForbidden());
        }
        listarPecas("Bearer " + tokenAssinado("gestor", segredo, 60_000)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("o papel do usuário vem do banco e limita as operações")
    void papelLimitaOperacoes() throws Exception {
        String mecanico = token("mecanico", "mecanico123");

        mockMvc.perform(post("/pecas").header("Authorization", "Bearer " + mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"valorUnitario\":1,\"quantidadeEstoque\":1,\"estoqueMinimo\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem")
                        .value("Acesso negado. Não possui permissões suficientes para executar esta operação."));
        listarPecas("Bearer " + mecanico).andExpect(status().isOk());
    }
}
