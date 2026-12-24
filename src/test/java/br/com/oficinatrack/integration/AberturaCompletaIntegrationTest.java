package br.com.oficinatrack.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AberturaCompletaIntegrationTest extends OrdemServicoFixture {

    private static final AtomicInteger SEQ = new AtomicInteger(5000);

    private String gestor;
    private long clienteId;
    private long veiculoId;
    private long servicoId;
    private long pecaId;

    @BeforeEach
    void preparar() throws Exception {
        gestor = tokenGestor();
        clienteId = novoCliente();
        int n = SEQ.getAndIncrement();
        veiculoId = idDe(postJson("/veiculos", gestor, """
                {"clienteId":%d,"placa":"XYZ%04d","marca":"Fiat","modelo":"Uno","ano":2015}
                """.formatted(clienteId, n)));
        servicoId = idDe(postJson("/servicos", gestor, """
                {"nome":"Alinhamento %d","valor":100.00,"tempoMedioEstimado":30}
                """.formatted(n)));
        pecaId = idDe(postJson("/pecas", gestor, """
                {"nome":"Filtro %d","valorUnitario":20.00,"quantidadeEstoque":5,"estoqueMinimo":1}
                """.formatted(n)));
    }

    private long novoCliente() throws Exception {
        String cpf = cpfValido(SEQ.getAndIncrement());
        postJson("/clientes", gestor, """
                {"nome":"Maria","cpfCnpj":"%s"}
                """.formatted(cpf));
        return lerNumero(get("/clientes").param("cpfCnpj", cpf), gestor, "$[0].id");
    }

    private String corpo(long cliente, int quantidadePeca) {
        return """
                {"clienteId":%d,"veiculoId":%d,
                 "servicos":[{"referenciaId":%d,"quantidade":1}],
                 "pecas":[{"referenciaId":%d,"quantidade":%d}]}
                """.formatted(cliente, veiculoId, servicoId, pecaId, quantidadePeca);
    }

    private ResultActions abrir(String token, String corpo) throws Exception {
        return mockMvc.perform(post("/ordens-servico/abertura-completa")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private void assertNenhumaOrdemDoCliente(long cliente) throws Exception {
        mockMvc.perform(get("/ordens-servico").param("clienteId", String.valueOf(cliente))
                        .header("Authorization", "Bearer " + gestor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    @DisplayName("ATENDENTE abre a OS com itens e orçamento calculado, sem baixar o estoque")
    void abreComItens() throws Exception {
        String resposta = abrir(token("atendente", "atendente123"), corpo(clienteId, 2))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/ordens-servico/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.numeroOs").isNotEmpty())
                .andExpect(jsonPath("$.status").value("DIAGNOSTICO"))
                .andExpect(jsonPath("$.orcamentos[0].id").isNumber())
                .andExpect(jsonPath("$.orcamentos[0].status").value("CALCULADO"))
                .andExpect(jsonPath("$.orcamentos[0].total").value(140.00))
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/ordens-servico/{id}", idDe(resposta)).header("Authorization", "Bearer " + gestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicos", hasSize(1)))
                .andExpect(jsonPath("$.pecas", hasSize(1)))
                .andExpect(jsonPath("$.historico[0].novo").value("RECEBIDA"))
                .andExpect(jsonPath("$.historico[1].novo").value("DIAGNOSTICO"));
        mockMvc.perform(get("/pecas/{id}", pecaId).header("Authorization", "Bearer " + gestor))
                .andExpect(jsonPath("$.quantidadeEstoque").value(5));
    }

    @Test
    @DisplayName("peça sem saldo devolve 409 e não grava a OS")
    void semEstoqueNaoGrava() throws Exception {
        abrir(gestor, corpo(clienteId, 6)).andExpect(status().isConflict());
        assertNenhumaOrdemDoCliente(clienteId);
    }

    @Test
    @DisplayName("veículo de outro cliente devolve 400 e não grava a OS")
    void veiculoDeOutroCliente() throws Exception {
        long outro = novoCliente();
        abrir(gestor, corpo(outro, 1)).andExpect(status().isBadRequest());
        assertNenhumaOrdemDoCliente(outro);
    }

    @Test
    @DisplayName("quantidade inválida, cliente ausente ou abertura sem itens devolvem 400")
    void dadosInvalidos() throws Exception {
        abrir(gestor, corpo(clienteId, 0)).andExpect(status().isBadRequest());
        abrir(gestor, """
                {"veiculoId":%d,"servicos":[{"referenciaId":%d,"quantidade":1}]}
                """.formatted(veiculoId, servicoId)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("clienteId"));
        abrir(gestor, """
                {"clienteId":%d,"veiculoId":%d}
                """.formatted(clienteId, veiculoId)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("MECANICO não pode abrir OS")
    void mecanicoNaoPodeAbrir() throws Exception {
        abrir(token("mecanico", "mecanico123"), corpo(clienteId, 1)).andExpect(status().isForbidden());
    }
}
