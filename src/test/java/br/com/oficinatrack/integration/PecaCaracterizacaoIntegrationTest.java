package br.com.oficinatrack.integration;

import br.com.oficinatrack.IntegrationTestBase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Completa a caracterização de /pecas antes da refatoração hexagonal: atualização, formato das respostas,
 * controle de versão no banco e serialização das saídas concorrentes pelo lock pessimista.
 */
class PecaCaracterizacaoIntegrationTest extends IntegrationTestBase {

    @Autowired
    JdbcTemplate jdbc;

    private String token;
    private String nomeUnico;

    @BeforeEach
    void preparar() throws Exception {
        token = tokenGestor();
        nomeUnico = "Peca " + System.nanoTime();
    }

    @Test
    @DisplayName("cadastra com 201 e devolve a peça ativa com o indicador de estoque baixo")
    void cadastra() throws Exception {
        String resposta = mockMvc.perform(post("/pecas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(nomeUnico, "35.90", 3, 3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value(nomeUnico))
                .andExpect(jsonPath("$.valorUnitario").value(35.90))
                .andExpect(jsonPath("$.quantidadeEstoque").value(3))
                .andExpect(jsonPath("$.estoqueMinimo").value(3))
                .andExpect(jsonPath("$.estoqueBaixo").value(true))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn().getResponse().getContentAsString();

        Map<String, Object> peca = JsonPath.read(resposta, "$");
        assertThat(peca).containsOnlyKeys(
                "id", "nome", "valorUnitario", "quantidadeEstoque", "estoqueMinimo", "estoqueBaixo", "ativo");
        assertThat(versao(((Number) peca.get("id")).longValue())).isZero();
    }

    @Test
    @DisplayName("atualiza dados cadastrais, preserva o saldo e incrementa a versão do registro")
    void atualiza() throws Exception {
        long id = cadastrar(nomeUnico, 10, 2);

        mockMvc.perform(put("/pecas/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"%s revisada\",\"valorUnitario\":50.00,\"estoqueMinimo\":12}".formatted(nomeUnico)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value(nomeUnico + " revisada"))
                .andExpect(jsonPath("$.valorUnitario").value(50.00))
                .andExpect(jsonPath("$.quantidadeEstoque").value(10))
                .andExpect(jsonPath("$.estoqueMinimo").value(12))
                .andExpect(jsonPath("$.estoqueBaixo").value(true));

        assertThat(versao(id)).isEqualTo(1L);

        mockMvc.perform(put("/pecas/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"valorUnitario\":50.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Quantidade Estoque minima insuficiente"));

        mockMvc.perform(put("/pecas/{id}", 987654321L)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\",\"valorUnitario\":50.00,\"estoqueMinimo\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Peça não encontrada com o ID: 987654321"));
    }

    @Test
    @DisplayName("movimentação incrementa a versão e responde 404 para peça inexistente")
    void movimenta() throws Exception {
        long id = cadastrar(nomeUnico, 5, 1);

        mockMvc.perform(patch("/pecas/{id}/estoque", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"quantidade\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeEstoque").value(7));
        assertThat(versao(id)).isEqualTo(1L);

        mockMvc.perform(patch("/pecas/{id}/estoque", 987654321L)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"quantidade\":2}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Peça não encontrada com o ID: 987654321"));
    }

    @Test
    @DisplayName("saída maior que o saldo devolve 409 com a mensagem do domínio")
    void saidaInsuficiente() throws Exception {
        long id = cadastrar(nomeUnico, 1, 0);

        mockMvc.perform(patch("/pecas/{id}/estoque", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SAIDA\",\"quantidade\":2}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value(
                        "Estoque insuficiente para peça " + id + ". Disponível: 1, solicitado: 2"));
    }

    @Test
    @DisplayName("listagem devolve a página do Spring Data serializada diretamente")
    void formatoDaPagina() throws Exception {
        cadastrar(nomeUnico, 1, 0);

        String resposta = mockMvc.perform(get("/pecas")
                        .header("Authorization", "Bearer " + token)
                        .param("nome", nomeUnico.toLowerCase())
                        .param("estoqueBaixo", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value(nomeUnico))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andReturn().getResponse().getContentAsString();

        Map<String, Object> pagina = JsonPath.read(resposta, "$");
        assertThat(pagina).containsOnlyKeys("content", "empty", "first", "last", "number", "numberOfElements",
                "pageable", "size", "sort", "totalElements", "totalPages");
    }

    @Test
    @DisplayName("saídas concorrentes são serializadas: uma baixa a última unidade e a outra recebe 409")
    void saidasConcorrentes() throws Exception {
        long id = cadastrar(nomeUnico, 1, 0);
        CountDownLatch largada = new CountDownLatch(1);
        Callable<Integer> saida = () -> {
            largada.await();
            return mockMvc.perform(patch("/pecas/{id}/estoque", id)
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tipo\":\"SAIDA\",\"quantidade\":1}"))
                    .andReturn().getResponse().getStatus();
        };

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> respostas = new ArrayList<>(List.of(executor.submit(saida), executor.submit(saida)));
            largada.countDown();
            List<Integer> status = new ArrayList<>();
            for (Future<Integer> resposta : respostas) {
                status.add(resposta.get());
            }
            assertThat(status).containsExactlyInAnyOrder(200, 409);
        } finally {
            executor.shutdownNow();
        }

        assertThat(jdbc.queryForObject("select quantidade_estoque from peca where id = ?", Integer.class, id)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from movimentacao_estoque where peca_id = ?", Integer.class, id))
                .isEqualTo(1);
    }

    private Long versao(long id) {
        return jdbc.queryForObject("select versao_registro from peca where id = ?", Long.class, id);
    }

    private long cadastrar(String nome, int quantidade, int minimo) throws Exception {
        String resposta = mockMvc.perform(post("/pecas")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(nome, "20.00", quantidade, minimo)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String corpo(String nome, String valor, int quantidade, int minimo) {
        return """
                {"nome":"%s","valorUnitario":%s,"quantidadeEstoque":%d,"estoqueMinimo":%d}
                """.formatted(nome, valor, quantidade, minimo);
    }
}
