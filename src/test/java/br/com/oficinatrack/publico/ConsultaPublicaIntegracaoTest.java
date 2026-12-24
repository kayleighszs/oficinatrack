package br.com.oficinatrack.publico;

import br.com.oficinatrack.TestcontainersConfiguration;
import br.com.oficinatrack.cliente.application.port.in.CadastrarClienteCommand;
import br.com.oficinatrack.cliente.application.port.in.ClienteResult;
import br.com.oficinatrack.cliente.application.port.in.GerenciarClientesUseCase;
import br.com.oficinatrack.estoque.application.port.in.CadastrarPecaCommand;
import br.com.oficinatrack.estoque.application.port.in.ConsultarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.GerenciarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.PecaResult;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import br.com.oficinatrack.ordemservico.application.port.in.CriarOrdemServicoCommand;
import br.com.oficinatrack.ordemservico.application.port.in.DecisaoOrcamento;
import br.com.oficinatrack.ordemservico.application.port.in.GerenciarOrdensServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.ItemSolicitado;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import br.com.oficinatrack.publico.application.port.in.AcessoPublicoResult;
import br.com.oficinatrack.publico.application.port.in.ConsultaPublicaUseCase;
import br.com.oficinatrack.publico.application.port.in.GerenciarAcessosPublicosUseCase;
import br.com.oficinatrack.relatorios.application.port.in.ConsultarRelatoriosUseCase;
import br.com.oficinatrack.veiculo.application.port.in.CadastrarVeiculoCommand;
import br.com.oficinatrack.veiculo.application.port.in.GerenciarVeiculosUseCase;
import br.com.oficinatrack.veiculo.application.port.in.VeiculoResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "api.security.token.secret=segredo-de-testes-com-trinta-e-dois-caracteres")
@Transactional
class ConsultaPublicaIntegracaoTest {
    @Autowired GerenciarClientesUseCase gerenciarClientes;
    @Autowired GerenciarVeiculosUseCase gerenciarVeiculos;
    @Autowired GerenciarPecasUseCase gerenciarPecas;
    @Autowired ConsultarPecasUseCase consultarPecas;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired GerenciarOrdensServicoUseCase gerenciarOrdens;
    @Autowired GerenciarAcessosPublicosUseCase acessoService;
    @Autowired ConsultaPublicaUseCase consultaService;
    @Autowired ConsultarRelatoriosUseCase relatorioService;

    @Test
    void deveAprovarOrcamentoEBaixarEstoqueUmaUnicaVez() {
        ClienteResult cliente = gerenciarClientes.cadastrar(
                new CadastrarClienteCommand("Cliente Teste", "52998224725", null, null));

        VeiculoResult veiculo = gerenciarVeiculos.cadastrar(
                new CadastrarVeiculoCommand(cliente.id(), "ABC1D23", "Fiat", "Uno", 2020));

        PecaResult peca = gerenciarPecas.cadastrar(
                new CadastrarPecaCommand("Filtro", new BigDecimal("20.00"), 10, 2));

        long osId = gerenciarOrdens.criar(new CriarOrdemServicoCommand(cliente.id(), veiculo.id())).id();
        gerenciarOrdens.iniciarDiagnostico(osId);
        gerenciarOrdens.adicionarPeca(osId, new ItemSolicitado(peca.id(), 3));
        Long orcamentoId = gerenciarOrdens.calcularOrcamento(osId).orcamentos().getFirst().id();
        String numeroOs = gerenciarOrdens.enviarOrcamento(osId, orcamentoId).numeroOs();

        AcessoPublicoResult acesso = acessoService.emitir(osId);

        consultaService.decidir("Bearer " + acesso.token(), numeroOs, orcamentoId, DecisaoOrcamento.APROVADO, null);
        OrdemServicoResult decidida = consultaService.decidir("Bearer " + acesso.token(), numeroOs, orcamentoId,
                DecisaoOrcamento.APROVADO, null);

        assertEquals(StatusOrdemServico.EXECUCAO, decidida.status());
        assertEquals(7, consultarPecas.buscarPorId(peca.id()).quantidadeEstoque());
        entityManager.flush();
        assertEquals(1, jdbc.queryForObject("select count(*) from movimentacao_estoque", Integer.class));

        gerenciarOrdens.finalizar(osId);
        assertEquals(StatusOrdemServico.ENTREGUE, gerenciarOrdens.entregar(osId).status());
        assertEquals(1L, relatorioService.tempoMedioExecucao().quantidadeOrdens());
        assertNotNull(relatorioService.tempoMedioExecucao().segundosMedios());
    }
}
