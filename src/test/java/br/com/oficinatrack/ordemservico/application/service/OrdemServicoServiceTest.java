package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.CriarOrdemServicoCommand;
import br.com.oficinatrack.ordemservico.application.port.in.FiltroOrdensServico;
import br.com.oficinatrack.ordemservico.application.port.in.ItemSolicitado;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResumoResult;
import br.com.oficinatrack.ordemservico.application.port.out.CatalogoServicoPort;
import br.com.oficinatrack.ordemservico.application.port.out.ClienteVeiculoPort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.out.ItemOrcavel;
import br.com.oficinatrack.ordemservico.application.port.out.NotificacaoClientePort;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.application.port.out.ResumoOrdemServico;
import br.com.oficinatrack.ordemservico.domain.Orcamento;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import br.com.oficinatrack.shared.exception.ConflitoException;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrdemServicoServiceTest {
    @Mock OrdemServicoRepositoryPort ordens;
    @Mock ClienteVeiculoPort clienteVeiculoPort;
    @Mock CatalogoServicoPort catalogoServicoPort;
    @Mock EstoquePort estoquePort;
    @Mock NotificacaoClientePort notificacao;
    @InjectMocks OrdemServicoService service;

    @Test
    void deveExecutarOperacoesDoFluxoAdministrativo() {
        when(ordens.salvar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(StatusOrdemServico.RECEBIDA, service.criar(new CriarOrdemServicoCommand(1L, 2L)).status());
        verify(clienteVeiculoPort).validarVinculo(1L, 2L);

        OrdemServico os = OrdemServico.abrir(1L, 2L);
        when(ordens.buscarPorId(10L)).thenReturn(Optional.of(os));
        when(clienteVeiculoPort.buscarEmail(1L)).thenReturn("cliente@teste.com");
        service.iniciarDiagnostico(10L);

        when(catalogoServicoPort.buscarServicoAtivo(3L))
                .thenReturn(new ItemOrcavel(3L, "Troca", new BigDecimal("100.00")));
        service.adicionarServico(10L, new ItemSolicitado(3L, 1));

        when(estoquePort.buscarPecaDisponivel(4L, 2))
                .thenReturn(new ItemOrcavel(4L, "Filtro", new BigDecimal("20.00")));
        service.adicionarPeca(10L, new ItemSolicitado(4L, 2));

        var calculada = service.calcularOrcamento(10L);
        assertEquals(new BigDecimal("140.00"), calculada.orcamentos().getFirst().total());
        service.enviarOrcamento(10L, calculada.orcamentos().getFirst().id());
        Orcamento orcamento = os.getOrcamentos().getFirst();
        os.aprovarOrcamento(orcamento);
        service.finalizar(10L);
        service.entregar(10L);

        assertEquals(StatusOrdemServico.ENTREGUE, service.detalhar(10L).status());
        verify(ordens, times(8)).salvar(any());
        verify(notificacao).enviar(eq(StatusOrdemServico.AGUARDANDO_APROVACAO), contains("140.00"),
                eq("cliente@teste.com"));
        verify(notificacao).enviar(eq(StatusOrdemServico.FINALIZADA), contains(os.getNumeroOs()),
                eq("cliente@teste.com"));
        verifyNoMoreInteractions(notificacao);
    }

    @Test
    void deveListarComFiltrosIgnorandoOSort() {
        LocalDateTime agora = LocalDateTime.now();
        Pageable pageable = PageRequest.of(1, 10);
        Pageable comSort = PageRequest.of(1, 10, Sort.by("numeroOs"));
        FiltroOrdensServico filtro = new FiltroOrdensServico(StatusOrdemServico.RECEBIDA, 1L, 2L, null, null);
        ResumoOrdemServico resumo = new ResumoOrdemServico(5L, "OS-1", 1L, 2L, StatusOrdemServico.RECEBIDA,
                new BigDecimal("10.00"), agora, agora);
        when(ordens.listar(filtro, pageable)).thenReturn(new PageImpl<>(List.of(resumo), pageable, 11));

        var pagina = service.listar(filtro, comSort);

        assertEquals(11, pagina.getTotalElements());
        assertEquals(new OrdemServicoResumoResult(5L, "OS-1", 1L, 2L, StatusOrdemServico.RECEBIDA,
                new BigDecimal("10.00"), agora, agora), pagina.getContent().getFirst());
    }

    @Test
    void deveLocalizarIdPeloNumero() {
        when(ordens.buscarIdPorNumero("OS-1")).thenReturn(Optional.of(5L));

        assertEquals(Optional.of(5L), service.localizarIdPorNumero("OS-1"));
    }

    @Test
    void naoDeveCriarOrdemQuandoVinculoClienteVeiculoForInvalido() {
        doThrow(new RegraDeNegocioException("Veículo não pertence ao cliente informado."))
                .when(clienteVeiculoPort).validarVinculo(1L, 2L);

        assertThrows(RegraDeNegocioException.class, () -> service.criar(new CriarOrdemServicoCommand(1L, 2L)));
        verify(ordens, never()).salvar(any());
    }

    @Test
    void naoDeveIncluirPecaIndisponivelNoEstoque() {
        OrdemServico os = OrdemServico.abrir(1L, 2L);
        os.iniciarDiagnostico();
        when(ordens.buscarPorId(10L)).thenReturn(Optional.of(os));
        when(estoquePort.buscarPecaDisponivel(4L, 5))
                .thenThrow(new ConflitoException("Peça indisponível no estoque."));

        assertThrows(ConflitoException.class, () -> service.adicionarPeca(10L, new ItemSolicitado(4L, 5)));
        assertTrue(os.getItensPeca().isEmpty());
        verify(ordens, never()).salvar(any());
    }

    @Test
    void deveCancelarComLockDaOrdem() {
        OrdemServico os = OrdemServico.abrir(1L, 2L);
        when(ordens.buscarParaAtualizacao(10L)).thenReturn(Optional.of(os));
        when(ordens.salvar(os)).thenReturn(os);

        var response = service.cancelar(10L, "Cliente desistiu");

        assertEquals(StatusOrdemServico.CANCELADA, response.status());
        assertEquals("Cliente desistiu", response.motivoCancelamento());
        verify(ordens, never()).buscarPorId(any());
    }

    @Test
    void deveInformarOrdemInexistente() {
        when(ordens.buscarPorId(99L)).thenReturn(Optional.empty());
        when(ordens.buscarParaAtualizacao(99L)).thenReturn(Optional.empty());

        assertEquals("Ordem de serviço não encontrada.",
                assertThrows(RecursoNaoEncontradoException.class, () -> service.detalhar(99L)).getMessage());
        assertThrows(RecursoNaoEncontradoException.class, () -> service.cancelar(99L, "x"));
    }
}
