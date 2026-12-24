package br.com.oficinatrack.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Fixa o comportamento HTTP de ordens de serviço, acesso público, webhook e relatório antes da refatoração
 * hexagonal: formato das respostas, mensagens de erro, ids estáveis dos itens, versão do registro e a
 * serialização das decisões simultâneas pelo bloqueio pessimista.
 */
@TestPropertySource(properties = "api.webhook.api-key=chave-caracterizacao")
class OrdemServicoCaracterizacaoIntegrationTest extends OrdemServicoFixture {

    private static final AtomicInteger SEQ = new AtomicInteger(8000);
    private static final List<String> CHAVES_OS = List.of("id", "numeroOs", "clienteId", "veiculoId", "status",
            "servicos", "pecas", "orcamentos", "historico", "motivoCancelamento", "canceladoEm", "criadoEm",
            "atualizadoEm");

    @Autowired
    JdbcTemplate jdbc;

    private String gestor;
    private String atendente;
    private String mecanico;

    @BeforeEach
    void autenticar() throws Exception {
        gestor = tokenGestor();
        atendente = token("atendente", "atendente123");
        mecanico = token("mecanico", "mecanico123");
    }

    private MockHttpServletResponse executar(MockHttpServletRequestBuilder requisicao, String token, String corpo)
            throws Exception {
        if (token != null) requisicao.header("Authorization", "Bearer " + token);
        if (corpo != null) requisicao.contentType(MediaType.APPLICATION_JSON).content(corpo);
        MockHttpServletResponse resposta = mockMvc.perform(requisicao).andReturn().getResponse();
        resposta.setCharacterEncoding("UTF-8");
        return resposta;
    }

    private String ok(MockHttpServletRequestBuilder requisicao, String token, String corpo) throws Exception {
        MockHttpServletResponse resposta = executar(requisicao, token, corpo);
        assertThat(resposta.getStatus()).as(resposta.getContentAsString()).isEqualTo(200);
        return resposta.getContentAsString();
    }

    private void falha(MockHttpServletRequestBuilder requisicao, String token, String corpo, int status,
                       String mensagem) throws Exception {
        MockHttpServletResponse resposta = executar(requisicao, token, corpo);
        assertThat(resposta.getStatus()).as(resposta.getContentAsString()).isEqualTo(status);
        assertThat((String) JsonPath.read(resposta.getContentAsString(), "$.mensagem")).isEqualTo(mensagem);
    }

    private static Object ler(String json, String caminho) {
        return JsonPath.read(json, caminho);
    }

    private static long numero(String json, String caminho) {
        return ((Number) JsonPath.read(json, caminho)).longValue();
    }

    /**
     * A resposta logo após gravar traz a data em memória; a seguinte, relida do banco. O PostgreSQL guarda
     * microssegundos, e no Linux o relógio da JVM tem nanossegundos: o mesmo instante aparece arredondado.
     */
    private static void assertMesmoInstanteGravado(String relido, String gravado) {
        assertThat(LocalDateTime.parse(relido)).isCloseTo(LocalDateTime.parse(gravado), within(1, ChronoUnit.MICROS));
    }

    private static final Pattern DATA_HORA = Pattern.compile("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?");

    /** Arredonda todas as datas do JSON para microssegundos, como o PostgreSQL faz ao gravar. */
    private static String naPrecisaoDoBanco(String json) {
        return DATA_HORA.matcher(json).replaceAll(data -> LocalDateTime.parse(data.group())
                .plusNanos(500).truncatedTo(ChronoUnit.MICROS).toString());
    }

    private record Cadastro(long clienteId, long veiculoId, long servicoA, long servicoB, long pecaId) {}

    private Cadastro cadastrar() throws Exception {
        int n = SEQ.getAndIncrement();
        String cpf = cpfValido(n);
        postJson("/clientes", gestor, """
                {"nome":"Cliente %d","cpfCnpj":"%s","email":"car%d@teste.com"}
                """.formatted(n, cpf, n));
        long clienteId = lerNumero(get("/clientes").param("cpfCnpj", cpf), gestor, "$[0].id");
        long veiculoId = idDe(postJson("/veiculos", gestor, """
                {"clienteId":%d,"placa":"CRT%04d","marca":"Fiat","modelo":"Uno","ano":2015}
                """.formatted(clienteId, n)));
        long servicoA = idDe(postJson("/servicos", gestor, """
                {"nome":"Alinhamento %d","valor":120.00,"tempoMedioEstimado":30}
                """.formatted(n)));
        long servicoB = idDe(postJson("/servicos", gestor, """
                {"nome":"Revisão %d","valor":80.00,"tempoMedioEstimado":60}
                """.formatted(n)));
        long pecaId = idDe(postJson("/pecas", gestor, """
                {"nome":"Filtro %d","valorUnitario":35.90,"quantidadeEstoque":10,"estoqueMinimo":1}
                """.formatted(n)));
        return new Cadastro(clienteId, veiculoId, servicoA, servicoB, pecaId);
    }

    private String item(long referenciaId, int quantidade) {
        return """
                {"referenciaId":%d,"quantidade":%d}
                """.formatted(referenciaId, quantidade);
    }

    private String decisao(String decisao, String motivo) {
        return motivo == null ? "{\"decisao\":\"%s\"}".formatted(decisao)
                : "{\"decisao\":\"%s\",\"motivo\":\"%s\"}".formatted(decisao, motivo);
    }

    private int estoque(long pecaId) throws Exception {
        return (int) lerNumero(get("/pecas/{id}", pecaId), gestor, "$.quantidadeEstoque");
    }

    private long versaoRegistro(long osId) {
        return jdbc.queryForObject("select versao_registro from ordens_servico where id = ?", Long.class, osId);
    }

    private MockHttpServletRequestBuilder decisaoPublica(Cenario c, long orcamentoId) {
        return post("/publico/ordens-servico/{n}/orcamentos/{o}/decisoes", c.numeroOs(), orcamentoId)
                .header("Authorization", cabecalhoPublico(c.tokenPublico()));
    }

    @Test
    @DisplayName("ciclo completo: formato das respostas, ids estáveis dos itens, orçamentos e versão do registro")
    void cicloCompleto() throws Exception {
        Cadastro dados = cadastrar();

        MockHttpServletResponse criada = executar(post("/ordens-servico"), atendente, """
                {"clienteId":%d,"veiculoId":%d}
                """.formatted(dados.clienteId(), dados.veiculoId()));
        assertThat(criada.getStatus()).isEqualTo(201);
        String os = criada.getContentAsString();
        long osId = idDe(os);
        assertThat(criada.getHeader("Location")).isEqualTo("/ordens-servico/" + osId);
        assertThat(JsonPath.<Map<String, Object>>read(os, "$").keySet()).containsExactlyElementsOf(CHAVES_OS);
        assertThat((String) ler(os, "$.numeroOs")).matches("OS-[0-9A-F]{8}-[0-9A-F]{3}");
        assertThat((String) ler(os, "$.status")).isEqualTo("RECEBIDA");
        assertThat(JsonPath.<List<?>>read(os, "$.servicos")).isEmpty();
        assertThat(JsonPath.<Map<String, Object>>read(os, "$.historico[0]").keySet())
                .containsExactly("id", "anterior", "novo", "alteradoEm");
        assertThat((Object) ler(os, "$.historico[0].anterior")).isNull();
        assertThat((String) ler(os, "$.historico[0].novo")).isEqualTo("RECEBIDA");
        assertThat((Object) ler(os, "$.motivoCancelamento")).isNull();
        assertThat(versaoRegistro(osId)).isZero();
        String base = "/ordens-servico/" + osId;

        falha(post(base + "/orcamentos"), gestor, null, 409, "Operação incompatível com o status RECEBIDA.");
        os = ok(post(base + "/diagnosticos"), mecanico, null);
        assertThat((String) ler(os, "$.status")).isEqualTo("DIAGNOSTICO");
        falha(post(base + "/orcamentos"), gestor, null, 409,
                "Inclua ao menos um item antes de calcular o orçamento.");

        os = ok(post(base + "/itens-servico"), mecanico, item(dados.servicoA(), 2));
        assertThat(JsonPath.<Map<String, Object>>read(os, "$.servicos[0]").keySet())
                .containsExactly("id", "referenciaId", "descricao", "valorUnitario", "quantidade", "subtotal");
        assertThat(numero(os, "$.servicos[0].referenciaId")).isEqualTo(dados.servicoA());
        assertThat((Double) ler(os, "$.servicos[0].subtotal")).isEqualTo(240.0);
        long itemServicoA = numero(os, "$.servicos[0].id");
        os = ok(post(base + "/itens-peca"), mecanico, item(dados.pecaId(), 3));
        long itemPeca = numero(os, "$.pecas[0].id");
        assertThat((Double) ler(os, "$.pecas[0].subtotal")).isEqualTo(107.7);
        os = ok(post(base + "/itens-servico"), gestor, item(dados.servicoB(), 1));
        assertThat(numero(os, "$.servicos[0].id")).isEqualTo(itemServicoA);
        assertThat(numero(os, "$.servicos[1].id")).isNotEqualTo(itemServicoA);
        falha(post(base + "/itens-servico"), gestor, item(dados.servicoA(), 1), 409, "Serviço já incluído na ordem.");
        falha(post(base + "/itens-peca"), gestor, item(dados.pecaId(), 1), 409, "Peça já incluída na ordem.");
        falha(post(base + "/itens-peca"), gestor, item(dados.pecaId() + 100000, 1), 400,
                "Peça inexistente ou inativa.");

        os = ok(post(base + "/orcamentos"), atendente, null);
        assertThat(JsonPath.<Map<String, Object>>read(os, "$.orcamentos[0]").keySet()).containsExactly("id",
                "versao", "total", "status", "criadoEm", "enviadoEm", "decididoEm", "motivoRecusa");
        long primeiro = numero(os, "$.orcamentos[0].id");
        assertThat((Double) ler(os, "$.orcamentos[0].total")).isEqualTo(427.7);
        assertThat((String) ler(os, "$.orcamentos[0].status")).isEqualTo("CALCULADO");
        os = ok(post(base + "/orcamentos"), atendente, null);
        assertThat(numero(os, "$.orcamentos[0].id")).isEqualTo(primeiro);
        assertThat((String) ler(os, "$.orcamentos[0].status")).isEqualTo("SUBSTITUIDO");
        assertThat(numero(os, "$.orcamentos[1].versao")).isEqualTo(2);
        long atual = numero(os, "$.orcamentos[1].id");

        falha(post(base + "/orcamentos/" + primeiro + "/envios"), gestor, null, 409,
                "Somente o orçamento atual pode ser enviado.");
        falha(post(base + "/orcamentos/999999/envios"), gestor, null, 409,
                "Orçamento não pertence à ordem de serviço.");
        os = ok(post(base + "/orcamentos/" + atual + "/envios"), atendente, null);
        assertThat((String) ler(os, "$.status")).isEqualTo("AGUARDANDO_APROVACAO");
        assertThat((Object) ler(os, "$.orcamentos[1].enviadoEm")).isNotNull();
        falha(post(base + "/finalizacoes"), mecanico, null, 409,
                "Operação incompatível com o status AGUARDANDO_APROVACAO.");

        MockHttpServletResponse acesso = executar(post(base + "/acessos-publicos"), atendente, null);
        assertThat(acesso.getStatus()).isEqualTo(201);
        String corpoAcesso = acesso.getContentAsString();
        assertThat(JsonPath.<Map<String, Object>>read(corpoAcesso, "$").keySet())
                .containsExactly("acessoId", "token", "numeroOs", "expiraEm");
        assertThat(acesso.getHeader("Location"))
                .isEqualTo(base + "/acessos-publicos/" + numero(corpoAcesso, "$.acessoId"));
        Cenario c = new Cenario(osId, (String) ler(os, "$.numeroOs"), atual, dados.pecaId(),
                (String) ler(corpoAcesso, "$.token"));

        MockHttpServletResponse status = executar(get("/publico/ordens-servico/{n}/status", c.numeroOs())
                .header("Authorization", cabecalhoPublico(c.tokenPublico())), null, null);
        assertThat(status.getStatus()).isEqualTo(200);
        assertThat(status.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(JsonPath.<Map<String, Object>>read(status.getContentAsString(), "$"))
                .containsExactly(Map.entry("numeroOs", c.numeroOs()), Map.entry("status", "AGUARDANDO_APROVACAO"),
                        Map.entry("orcamentoAtualId", (int) atual));
        String orcamento = executar(get("/publico/ordens-servico/{n}/orcamentos/{o}", c.numeroOs(), atual)
                .header("Authorization", cabecalhoPublico(c.tokenPublico())), null, null).getContentAsString();
        assertThat(JsonPath.<Map<String, Object>>read(orcamento, "$").keySet())
                .containsExactly("id", "versao", "total", "status", "servicos", "pecas");
        assertThat(JsonPath.<Map<String, Object>>read(orcamento, "$.servicos[1]")).containsExactly(
                Map.entry("descricao", "Revisão " + (SEQ.get() - 1)), Map.entry("valorUnitario", 80.0),
                Map.entry("quantidade", 1), Map.entry("subtotal", 80.0));
        assertThat(JsonPath.<List<?>>read(orcamento, "$.pecas")).hasSize(1);
        falha(get("/publico/ordens-servico/{n}/orcamentos/{o}", c.numeroOs(), primeiro)
                .header("Authorization", cabecalhoPublico(c.tokenPublico())), null, null, 404,
                "Orçamento não encontrado.");
        falha(get("/publico/ordens-servico/{n}/status", "OS-OUTRA")
                .header("Authorization", cabecalhoPublico(c.tokenPublico())), null, null, 404,
                "Atendimento não encontrado.");
        falha(get("/publico/ordens-servico/{n}/status", c.numeroOs()), null, null, 401,
                "Credencial pública ausente ou inválida.");

        os = ok(decisaoPublica(c, atual), null, decisao("APROVADO", null));
        assertThat((String) ler(os, "$.status")).isEqualTo("EXECUCAO");
        assertThat(estoque(dados.pecaId())).isEqualTo(7);
        String atualizadoEm = (String) ler(os, "$.atualizadoEm");
        long versaoAposAprovar = versaoRegistro(osId);
        os = ok(decisaoPublica(c, atual), null, decisao("APROVADO", null));
        assertMesmoInstanteGravado((String) ler(os, "$.atualizadoEm"), atualizadoEm);
        assertThat(versaoRegistro(osId)).isEqualTo(versaoAposAprovar);
        assertThat(estoque(dados.pecaId())).isEqualTo(7);
        falha(decisaoPublica(c, atual), null, decisao("RECUSADO", "caro"), 409,
                "Orçamento já recebeu uma decisão diferente.");
        falha(post(base + "/cancelamentos"), gestor, "{\"motivo\":\"desistiu\"}", 409,
                "Operação incompatível com o status EXECUCAO.");

        ok(post(base + "/finalizacoes"), mecanico, null);
        os = ok(post(base + "/entregas"), atendente, null);
        assertThat((String) ler(os, "$.status")).isEqualTo("ENTREGUE");
        assertThat(numero(os, "$.servicos[0].id")).isEqualTo(itemServicoA);
        assertThat(numero(os, "$.pecas[0].id")).isEqualTo(itemPeca);
        assertThat(versaoRegistro(osId)).isEqualTo(10);

        String historico = ok(get(base + "/historico-status"), mecanico, null);
        assertThat(JsonPath.<List<String>>read(historico, "$[*].novo")).containsExactly("RECEBIDA", "DIAGNOSTICO",
                "AGUARDANDO_APROVACAO", "EXECUCAO", "FINALIZADA", "ENTREGUE");
        assertThat(JsonPath.<List<String>>read(historico, "$[*].anterior")).containsExactly(null, "RECEBIDA",
                "DIAGNOSTICO", "AGUARDANDO_APROVACAO", "EXECUCAO", "FINALIZADA");
        assertThat(naPrecisaoDoBanco(ok(get(base), atendente, null))).isEqualTo(naPrecisaoDoBanco(os));

        String pagina = ok(get("/ordens-servico").param("clienteId", String.valueOf(dados.clienteId()))
                .param("status", "ENTREGUE"), gestor, null);
        assertThat(JsonPath.<Map<String, Object>>read(pagina, "$.content[0]").keySet()).containsExactly("id",
                "numeroOs", "clienteId", "veiculoId", "status", "totalAtual", "criadoEm", "atualizadoEm");
        assertThat((Double) ler(pagina, "$.content[0].totalAtual")).isEqualTo(427.7);
    }

    @Test
    @DisplayName("recusa exige motivo, é idempotente e o cancelamento posterior preserva o orçamento recusado")
    void recusaECancelamento() throws Exception {
        Cenario c = montarOrcamentoEnviado(gestor, 5, 2);
        String base = "/ordens-servico/" + c.osId();

        falha(decisaoPublica(c, c.orcamentoId()), null, decisao("RECUSADO", null), 400,
                "Motivo da recusa é obrigatório.");
        String os = ok(decisaoPublica(c, c.orcamentoId()), null, decisao("RECUSADO", "  caro demais  "));
        assertThat((String) ler(os, "$.status")).isEqualTo("ORCAMENTO_RECUSADO");
        assertThat((String) ler(os, "$.orcamentos[0].motivoRecusa")).isEqualTo("caro demais");
        assertThat((Object) ler(os, "$.orcamentos[0].decididoEm")).isNotNull();
        ok(decisaoPublica(c, c.orcamentoId()), null, decisao("RECUSADO", "outro"));
        falha(decisaoPublica(c, c.orcamentoId()), null, decisao("APROVADO", null), 409,
                "Orçamento já recebeu uma decisão diferente.");
        assertThat(estoque(c.pecaId())).isEqualTo(5);

        falha(post(base + "/cancelamentos"), gestor, "{\"motivo\":\" \"}", 400,
                "Dados inválidos. Verifique os campos informados.");
        os = ok(post(base + "/cancelamentos"), atendente, "{\"motivo\":\"  cliente desistiu \"}");
        assertThat((String) ler(os, "$.status")).isEqualTo("CANCELADA");
        assertThat((String) ler(os, "$.motivoCancelamento")).isEqualTo("cliente desistiu");
        assertThat((String) ler(os, "$.orcamentos[0].status")).isEqualTo("RECUSADO");
        String canceladoEm = (String) ler(os, "$.canceladoEm");
        assertThat(canceladoEm).isNotNull();
        os = ok(post(base + "/cancelamentos"), gestor, "{\"motivo\":\"de novo\"}");
        assertMesmoInstanteGravado((String) ler(os, "$.canceladoEm"), canceladoEm);
        assertThat((String) ler(os, "$.motivoCancelamento")).isEqualTo("cliente desistiu");
        falha(post(base + "/diagnosticos"), gestor, null, 409, "Operação incompatível com o status CANCELADA.");
    }

    @Test
    @DisplayName("cancelar com orçamento enviado cancela o orçamento e bloqueia a decisão do cliente")
    void cancelarComOrcamentoEnviado() throws Exception {
        Cenario c = montarOrcamentoEnviado(gestor, 5, 2);

        String os = ok(post("/ordens-servico/" + c.osId() + "/cancelamentos"), gestor, "{\"motivo\":\"sem peça\"}");

        assertThat((String) ler(os, "$.orcamentos[0].status")).isEqualTo("CANCELADO");
        falha(decisaoPublica(c, c.orcamentoId()), null, decisao("APROVADO", null), 409,
                "Orçamento já recebeu uma decisão diferente.");
        assertThat(estoque(c.pecaId())).isEqualTo(5);
    }

    @Test
    @DisplayName("emitir acesso revoga o anterior; revogar invalida o token; recursos ausentes devolvem 404")
    void acessoPublico() throws Exception {
        Cenario c = montarOrcamentoEnviado(gestor, 5, 1);
        String base = "/ordens-servico/" + c.osId();

        String novo = postJson(base + "/acessos-publicos", gestor, null);
        falha(get("/publico/ordens-servico/{n}/status", c.numeroOs())
                .header("Authorization", cabecalhoPublico(c.tokenPublico())), null, null, 401,
                "Credencial pública ausente ou inválida.");
        long acessoId = numero(novo, "$.acessoId");
        falha(delete(base + "/acessos-publicos/" + acessoId), mecanico, null, 403,
                "Acesso negado. Não possui permissões suficientes para executar esta operação.");
        falha(delete("/ordens-servico/999999/acessos-publicos/" + acessoId), gestor, null, 404,
                "Acesso público não encontrado.");
        assertThat(executar(delete(base + "/acessos-publicos/" + acessoId), atendente, null).getStatus())
                .isEqualTo(204);
        assertThat(executar(delete(base + "/acessos-publicos/" + acessoId), atendente, null).getStatus())
                .isEqualTo(204);
        falha(get("/publico/ordens-servico/{n}/status", c.numeroOs())
                .header("Authorization", cabecalhoPublico((String) ler(novo, "$.token"))), null, null, 401,
                "Credencial pública ausente ou inválida.");

        falha(post("/ordens-servico/999999/acessos-publicos"), gestor, null, 404, "Ordem de serviço não encontrada.");
        falha(get("/ordens-servico/999999"), gestor, null, 404, "Ordem de serviço não encontrada.");
        falha(post("/ordens-servico/999999/cancelamentos"), gestor, "{\"motivo\":\"x\"}", 404,
                "Ordem de serviço não encontrada.");
        falha(post("/ordens-servico/999999/diagnosticos"), gestor, null, 404, "Ordem de serviço não encontrada.");
    }

    @Test
    @DisplayName("aprovações simultâneas pela rota pública e pelo webhook baixam o estoque uma única vez")
    void aprovacoesSimultaneas() throws Exception {
        Cenario c = montarOrcamentoEnviado(gestor, 5, 5);
        String corpo = decisao("APROVADO", null);
        CountDownLatch largada = new CountDownLatch(1);
        List<Callable<Integer>> chamadas = List.of(
                () -> {
                    largada.await();
                    return executar(decisaoPublica(c, c.orcamentoId()), null, corpo).getStatus();
                },
                () -> {
                    largada.await();
                    return executar(post("/webhooks/ordens-servico/{n}/orcamentos/{o}/decisoes", c.numeroOs(),
                            c.orcamentoId()).header("X-Webhook-Key", "chave-caracterizacao"), null, corpo).getStatus();
                });
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> futuros = new ArrayList<>();
            for (Callable<Integer> chamada : chamadas) futuros.add(executor.submit(chamada));
            largada.countDown();
            List<Integer> status = new ArrayList<>();
            for (Future<Integer> futuro : futuros) status.add(futuro.get());
            assertThat(status).containsExactly(200, 200);
        } finally {
            executor.shutdownNow();
        }

        assertThat(estoque(c.pecaId())).isZero();
        assertThat(MovimentacaoGravada.daPeca(jdbc, c.pecaId())).hasSize(1);
        assertThat((String) ler(ok(get("/ordens-servico/" + c.osId()), gestor, null), "$.status"))
                .isEqualTo("EXECUCAO");
    }

    @Test
    @DisplayName("relatório de tempo médio conta as ordens finalizadas e é exclusivo do gestor")
    void relatorioTempoMedio() throws Exception {
        Cenario c = montarOrcamentoEnviado(gestor, 5, 1);
        ok(decisaoPublica(c, c.orcamentoId()), null, decisao("APROVADO", null));
        ok(post("/ordens-servico/" + c.osId() + "/finalizacoes"), mecanico, null);

        String relatorio = ok(get("/relatorios/tempo-medio-execucao"), gestor, null);

        assertThat(JsonPath.<Map<String, Object>>read(relatorio, "$").keySet())
                .containsExactly("quantidadeOrdens", "segundosMedios");
        assertThat(numero(relatorio, "$.quantidadeOrdens")).isPositive();
        assertThat(numero(relatorio, "$.segundosMedios")).isNotNegative();
        assertThat(executar(get("/relatorios/tempo-medio-execucao"), atendente, null).getStatus()).isEqualTo(403);
    }
}
