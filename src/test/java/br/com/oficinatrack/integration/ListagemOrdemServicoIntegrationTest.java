package br.com.oficinatrack.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ListagemOrdemServicoIntegrationTest extends OrdemServicoFixture {

    // faixa própria, para não colidir com os cadastros dos outros testes no mesmo banco
    private static final AtomicInteger SEQ = new AtomicInteger(7000);

    private String gestor;
    private long clienteId;
    private long veiculoId;
    private long servicoId;

    @BeforeEach
    void preparar() throws Exception {
        gestor = tokenGestor();
        int n = SEQ.getAndIncrement();
        String cpf = cpfValido(n);
        postJson("/clientes", gestor, """
                {"nome":"Ana","cpfCnpj":"%s"}
                """.formatted(cpf));
        clienteId = lerNumero(get("/clientes").param("cpfCnpj", cpf), gestor, "$[0].id");
        veiculoId = idDe(postJson("/veiculos", gestor, """
                {"clienteId":%d,"placa":"LST%04d","marca":"Fiat","modelo":"Uno","ano":2015}
                """.formatted(clienteId, n)));
        servicoId = idDe(postJson("/servicos", gestor, """
                {"nome":"Balanceamento %d","valor":80.00,"tempoMedioEstimado":30}
                """.formatted(n)));
    }

    private long recebida() throws Exception {
        return idDe(postJson("/ordens-servico", gestor, """
                {"clienteId":%d,"veiculoId":%d}
                """.formatted(clienteId, veiculoId)));
    }

    private String abrirCompleta() throws Exception {
        return postJson("/ordens-servico/abertura-completa", gestor, """
                {"clienteId":%d,"veiculoId":%d,"servicos":[{"referenciaId":%d,"quantidade":1}]}
                """.formatted(clienteId, veiculoId, servicoId));
    }

    private long diagnostico() throws Exception {
        return idDe(abrirCompleta());
    }

    private String enviada() throws Exception {
        String os = abrirCompleta();
        return postJson("/ordens-servico/" + idDe(os) + "/orcamentos/" + orcamentoDe(os) + "/envios", gestor, null);
    }

    private long decidida(String decisao) throws Exception {
        String os = enviada();
        long id = idDe(os);
        String tokenPublico = JsonPath.read(
                postJson("/ordens-servico/" + id + "/acessos-publicos", gestor, null), "$.token");
        postJson("/publico/ordens-servico/" + JsonPath.read(os, "$.numeroOs") + "/orcamentos/" + orcamentoDe(os)
                + "/decisoes", tokenPublico, """
                {"decisao":"%s","motivo":"teste"}
                """.formatted(decisao));
        return id;
    }

    private long finalizada() throws Exception {
        long id = decidida("APROVADO");
        postJson("/ordens-servico/" + id + "/finalizacoes", gestor, null);
        return id;
    }

    private long entregue() throws Exception {
        long id = finalizada();
        postJson("/ordens-servico/" + id + "/entregas", gestor, null);
        return id;
    }

    private long cancelada() throws Exception {
        long id = recebida();
        postJson("/ordens-servico/" + id + "/cancelamentos", gestor, """
                {"motivo":"desistiu"}
                """);
        return id;
    }

    private long orcamentoDe(String os) {
        return ((Number) JsonPath.read(os, "$.orcamentos[0].id")).longValue();
    }

    private String listar(MockHttpServletRequestBuilder req) throws Exception {
        return mockMvc.perform(req.param("clienteId", String.valueOf(clienteId))
                        .header("Authorization", "Bearer " + gestor))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private List<Long> ids(String pagina) {
        List<Number> ids = JsonPath.read(pagina, "$.content[*].id");
        return ids.stream().map(Number::longValue).toList();
    }

    @Test
    @DisplayName("lista por prioridade de status, mais antigas primeiro, sem encerradas e ignorando o sort")
    void ordenaPorPrioridade() throws Exception {
        // criadas na ordem inversa da prioridade
        long recebida1 = recebida();
        long recebida2 = recebida();
        long diagnostico = diagnostico();
        long recusada = decidida("RECUSADO");
        long aguardando = idDe(enviada());
        long execucao1 = decidida("APROVADO");
        long execucao2 = decidida("APROVADO");
        finalizada();
        entregue();
        cancelada();
        List<Long> esperado = List.of(execucao1, execucao2, aguardando, recusada, diagnostico, recebida1, recebida2);

        assertEquals(esperado, ids(listar(get("/ordens-servico"))));
        assertEquals(esperado, ids(listar(get("/ordens-servico").param("sort", "criadoEm,desc"))));

        String pagina2 = listar(get("/ordens-servico").param("size", "3").param("page", "1"));
        assertEquals(esperado.subList(3, 6), ids(pagina2));
    }

    @Test
    @DisplayName("o filtro de status traz as finalizadas, entregues e canceladas")
    void filtroTrazEncerradas() throws Exception {
        recebida();
        long finalizada1 = finalizada();
        long finalizada2 = finalizada();
        long entregue = entregue();
        long cancelada = cancelada();

        assertEquals(List.of(finalizada1, finalizada2),
                ids(listar(get("/ordens-servico").param("status", "FINALIZADA"))));
        assertEquals(List.of(entregue), ids(listar(get("/ordens-servico").param("status", "ENTREGUE"))));
        assertEquals(List.of(cancelada), ids(listar(get("/ordens-servico").param("status", "CANCELADA"))));
    }
}
