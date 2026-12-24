package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.AberturaCompletaCommand;
import br.com.oficinatrack.ordemservico.application.port.in.ItemSolicitado;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.application.port.out.CatalogoServicoPort;
import br.com.oficinatrack.ordemservico.application.port.out.ClienteVeiculoPort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.out.ItemOrcavel;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.domain.StatusOrcamento;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import br.com.oficinatrack.shared.exception.ConflitoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AberturaCompletaServiceTest {
    @Mock OrdemServicoRepositoryPort ordens;
    @Mock ClienteVeiculoPort clienteVeiculoPort;
    @Mock CatalogoServicoPort catalogoServicoPort;
    @Mock EstoquePort estoquePort;
    @InjectMocks AberturaCompletaService useCase;

    private AberturaCompletaCommand request(List<ItemSolicitado> servicos, List<ItemSolicitado> pecas) {
        return new AberturaCompletaCommand(1L, 2L, servicos, pecas);
    }

    @Test
    void deveAbrirEmDiagnosticoComItensEOrcamentoCalculado() {
        when(catalogoServicoPort.buscarServicoAtivo(3L))
                .thenReturn(new ItemOrcavel(3L, "Troca", new BigDecimal("100.00")));
        when(estoquePort.buscarPecaDisponivel(4L, 2))
                .thenReturn(new ItemOrcavel(4L, "Filtro", new BigDecimal("20.00")));
        when(ordens.salvar(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = useCase.abrir(request(
                List.of(new ItemSolicitado(3L, 1)), List.of(new ItemSolicitado(4L, 2))));

        verify(clienteVeiculoPort).validarVinculo(1L, 2L);
        assertEquals(1L, response.clienteId());
        assertEquals(2L, response.veiculoId());
        assertEquals(StatusOrdemServico.DIAGNOSTICO, response.status());
        assertEquals(List.of(StatusOrdemServico.RECEBIDA, StatusOrdemServico.DIAGNOSTICO),
                response.historico().stream().map(OrdemServicoResult.HistoricoResult::novo).toList());
        assertEquals(1, response.orcamentos().size());
        assertEquals(StatusOrcamento.CALCULADO, response.orcamentos().getFirst().status());
        assertEquals(new BigDecimal("140.00"), response.orcamentos().getFirst().total());
        verify(estoquePort, never()).baixar(any(), any(), any());
    }

    @Test
    void deveRecusarAberturaSemItens() {
        assertThrows(RegraDeNegocioException.class, () -> useCase.abrir(request(List.of(), List.of())));
        verifyNoInteractions(clienteVeiculoPort, ordens);
    }

    @Test
    void naoDeveSalvarQuandoPecaEstiverIndisponivel() {
        when(estoquePort.buscarPecaDisponivel(4L, 5)).thenThrow(new ConflitoException("Peça indisponível no estoque."));

        assertThrows(ConflitoException.class,
                () -> useCase.abrir(request(List.of(), List.of(new ItemSolicitado(4L, 5)))));
        verify(ordens, never()).salvar(any());
    }

    @Test
    void deveRecusarServicoRepetido() {
        when(catalogoServicoPort.buscarServicoAtivo(3L))
                .thenReturn(new ItemOrcavel(3L, "Troca", new BigDecimal("100.00")));
        var item = new ItemSolicitado(3L, 1);

        assertThrows(ConflitoException.class, () -> useCase.abrir(request(List.of(item, item), List.of())));
        verify(ordens, never()).salvar(any());
    }

    @Test
    void naoDeveSalvarQuandoVinculoForInvalido() {
        doThrow(new RegraDeNegocioException("Veículo não pertence ao cliente informado."))
                .when(clienteVeiculoPort).validarVinculo(1L, 2L);

        assertThrows(RegraDeNegocioException.class,
                () -> useCase.abrir(request(List.of(new ItemSolicitado(3L, 1)), List.of())));
        verify(ordens, never()).salvar(any());
    }
}
