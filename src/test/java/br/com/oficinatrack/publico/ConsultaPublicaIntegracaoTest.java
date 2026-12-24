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
import br.com.oficinatrack.ordemservico.domain.*;
import br.com.oficinatrack.ordemservico.infra.OrdemServicoRepository;
import br.com.oficinatrack.publico.api.dto.*;
import br.com.oficinatrack.publico.application.*;
import br.com.oficinatrack.relatorios.application.RelatorioService;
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
    @Autowired OrdemServicoRepository ordemRepository;
    @Autowired AcessoPublicoService acessoService;
    @Autowired ConsultaPublicaService consultaService;
    @Autowired RelatorioService relatorioService;

    @Test
    void deveAprovarOrcamentoEBaixarEstoqueUmaUnicaVez() {
        ClienteResult cliente = gerenciarClientes.cadastrar(
                new CadastrarClienteCommand("Cliente Teste", "52998224725", null, null));

        VeiculoResult veiculo = gerenciarVeiculos.cadastrar(
                new CadastrarVeiculoCommand(cliente.id(), "ABC1D23", "Fiat", "Uno", 2020));

        PecaResult peca = gerenciarPecas.cadastrar(
                new CadastrarPecaCommand("Filtro", new BigDecimal("20.00"), 10, 2));

        OrdemServico os = OrdemServico.abrir(cliente.id(), veiculo.id());
        os.iniciarDiagnostico();
        os.adicionarPeca(peca.id(), peca.nome(), peca.valorUnitario(), 3);
        Orcamento orcamento = os.calcularOrcamento();
        ordemRepository.saveAndFlush(os);
        os.enviarOrcamento(orcamento.getId());
        ordemRepository.saveAndFlush(os);

        AcessoPublicoResponse acesso = acessoService.emitir(os.getId());
        DecisaoOrcamentoRequest decisao = new DecisaoOrcamentoRequest(
                DecisaoOrcamentoRequest.Decisao.APROVADO, null);

        consultaService.decidir("Bearer " + acesso.token(), os.getNumeroOs(), orcamento.getId(), decisao);
        consultaService.decidir("Bearer " + acesso.token(), os.getNumeroOs(), orcamento.getId(), decisao);

        assertEquals(StatusOrdemServico.EXECUCAO, os.getStatus());
        assertEquals(7, consultarPecas.buscarPorId(peca.id()).quantidadeEstoque());
        entityManager.flush();
        assertEquals(1, jdbc.queryForObject("select count(*) from movimentacao_estoque", Integer.class));

        os.finalizarExecucao();
        os.confirmarEntrega();
        ordemRepository.flush();
        assertEquals(StatusOrdemServico.ENTREGUE, os.getStatus());
        assertEquals(1L, relatorioService.tempoMedioExecucao().quantidadeOrdens());
        assertNotNull(relatorioService.tempoMedioExecucao().segundosMedios());
    }
}
