package br.com.oficinatrack.integration;

import br.com.oficinatrack.IntegrationTestBase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Caracteriza o comportamento HTTP de /servicos antes da refatoração hexagonal do catálogo.
 */
class ServicoIntegrationTest extends IntegrationTestBase {

    private String token;
    private String nomeUnico;

    @BeforeEach
    void preparar() throws Exception {
        token = tokenGestor();
        nomeUnico = "Alinhamento " + System.nanoTime();
    }

    @Test
    @DisplayName("cadastra serviço com 200 e devolve os dados persistidos")
    void cadastra() throws Exception {
        mockMvc.perform(post("/servicos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(nomeUnico, "120.50", 40)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value(nomeUnico))
                .andExpect(jsonPath("$.valor").value(120.50))
                .andExpect(jsonPath("$.tempoMedioEstimado").value(40));
    }

    @Test
    @DisplayName("rejeita cadastro inválido com 400 e lista os campos")
    void rejeitaCadastroInvalido() throws Exception {
        mockMvc.perform(post("/servicos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(" ", "0", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."))
                .andExpect(jsonPath("$.campos", hasSize(3)));
    }

    @Test
    @DisplayName("lista com paginação, filtra por nome sem diferenciar maiúsculas e mantém inativos")
    void listaComFiltro() throws Exception {
        long id = cadastrar(nomeUnico);
        mockMvc.perform(patch("/servicos/{id}/inativar", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        String resposta = mockMvc.perform(get("/servicos")
                        .header("Authorization", "Bearer " + token)
                        .param("nome", nomeUnico.toUpperCase())
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.ordens.content", hasSize(1)))
                .andExpect(jsonPath("$.ordens.content[0].id").value(id))
                .andExpect(jsonPath("$.ordens.content[0].nome").value(nomeUnico))
                .andReturn().getResponse().getContentAsString();

        Map<String, Object> raiz = JsonPath.read(resposta, "$");
        Map<String, Object> pagina = JsonPath.read(resposta, "$.ordens");
        Map<String, Object> item = JsonPath.read(resposta, "$.ordens.content[0]");
        assertThat(raiz).containsOnlyKeys("ordens", "currentPage", "totalItens", "totalPages");
        assertThat(pagina).containsOnlyKeys(CHAVES_PAGINA);
        assertThat(item).containsOnlyKeys("id", "nome", "valor", "tempoMedioEstimado");
    }

    @Test
    @DisplayName("lista sem filtro quando o nome está em branco")
    void listaSemFiltro() throws Exception {
        cadastrar(nomeUnico);

        mockMvc.perform(get("/servicos")
                        .header("Authorization", "Bearer " + token)
                        .param("nome", " ")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordens.content", hasSize(1)))
                .andExpect(jsonPath("$.totalItens").isNumber());
    }

    @Test
    @DisplayName("busca por id, inclusive serviço inativo, e devolve 404 quando não existe")
    void buscaPorId() throws Exception {
        long id = cadastrar(nomeUnico);
        mockMvc.perform(patch("/servicos/{id}/inativar", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        mockMvc.perform(get("/servicos/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value(nomeUnico));

        mockMvc.perform(get("/servicos/{id}", 987654321L).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Serviço não encontrado com o ID: 987654321"));
    }

    @Test
    @DisplayName("atualiza com 200 sem corpo e aplica a validação do domínio")
    void atualiza() throws Exception {
        long id = cadastrar(nomeUnico);

        mockMvc.perform(put("/servicos/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(nomeUnico + " revisado", "99.90", 25)))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        mockMvc.perform(get("/servicos/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.nome").value(nomeUnico + " revisado"))
                .andExpect(jsonPath("$.valor").value(99.90))
                .andExpect(jsonPath("$.tempoMedioEstimado").value(25));

        mockMvc.perform(put("/servicos/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(nomeUnico, "0", 25)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O valor do serviço deve ser maior que zero."));

        mockMvc.perform(put("/servicos/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(" ", "10", 25)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O nome do serviço é obrigatório."));

        mockMvc.perform(put("/servicos/{id}", 987654321L)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(nomeUnico, "10", 25)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("inativar serviço inexistente devolve 404")
    void inativaInexistente() throws Exception {
        mockMvc.perform(patch("/servicos/{id}/inativar", 987654321L).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("sem token devolve 403")
    void exigeAutenticacao() throws Exception {
        mockMvc.perform(get("/servicos")).andExpect(status().isForbidden());
    }

    private long cadastrar(String nome) throws Exception {
        String resposta = mockMvc.perform(post("/servicos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(nome, "80.00", 30)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String corpo(String nome, String valor, int tempo) {
        return """
                {"nome":"%s","valor":%s,"tempoMedioEstimado":%d}
                """.formatted(nome, valor, tempo);
    }

    private static final String[] CHAVES_PAGINA = {
            "content", "empty", "first", "last", "number", "numberOfElements",
            "pageable", "size", "sort", "totalElements", "totalPages"};
}
