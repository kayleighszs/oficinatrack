package br.com.oficinatrack.ordemservico.application;

import br.com.oficinatrack.ordemservico.api.dto.*;
import br.com.oficinatrack.ordemservico.application.port.*;
import br.com.oficinatrack.ordemservico.domain.*;
import br.com.oficinatrack.ordemservico.infra.OrdemServicoRepository;
import br.com.oficinatrack.shared.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AbrirOrdemServicoUseCaseTest {
    @Mock OrdemServicoRepository ordemRepository;
    @Mock ClienteVeiculoPort clienteVeiculoPort;
    @Mock CatalogoServicoPort catalogoServicoPort;
    @Mock EstoquePort estoquePort;
    @InjectMocks AbrirOrdemServicoUseCase useCase;

    private AberturaCompletaRequest request(List<AdicionarItemRequest> servicos, List<AdicionarItemRequest> pecas) {
        return new AberturaCompletaRequest(1L, 2L, servicos, pecas);
    }

    @Test
    void deveAbrirEmDiagnosticoComItensEOrcamentoCalculado() {
        when(catalogoServicoPort.buscarServicoAtivo(3L))
                .thenReturn(new ItemOrcavel(3L, "Troca", new BigDecimal("100.00")));
        when(estoquePort.buscarPecaDisponivel(4L, 2))
                .thenReturn(new ItemOrcavel(4L, "Filtro", new BigDecimal("20.00")));
        when(ordemRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = useCase.executar(request(
                List.of(new AdicionarItemRequest(3L, 1)), List.of(new AdicionarItemRequest(4L, 2))));

        verify(clienteVeiculoPort).validarVinculo(1L, 2L);
        assertEquals(1L, response.clienteId());
        assertEquals(2L, response.veiculoId());
        assertEquals(StatusOrdemServico.DIAGNOSTICO, response.status());
        assertEquals(List.of(StatusOrdemServico.RECEBIDA, StatusOrdemServico.DIAGNOSTICO),
                response.historico().stream().map(OrdemServicoResponse.HistoricoResponse::novo).toList());
        assertEquals(1, response.orcamentos().size());
        assertEquals(StatusOrcamento.CALCULADO, response.orcamentos().getFirst().status());
        assertEquals(new BigDecimal("140.00"), response.orcamentos().getFirst().total());
        verify(estoquePort, never()).baixar(any(), any(), any());
    }

    @Test
    void deveRecusarAberturaSemItens() {
        assertThrows(RegraDeNegocioException.class, () -> useCase.executar(request(null, null)));
        verifyNoInteractions(clienteVeiculoPort, ordemRepository);
    }

    @Test
    void naoDeveSalvarQuandoPecaEstiverIndisponivel() {
        when(estoquePort.buscarPecaDisponivel(4L, 5)).thenThrow(new ConflitoException("Peça indisponível no estoque."));

        assertThrows(ConflitoException.class,
                () -> useCase.executar(request(null, List.of(new AdicionarItemRequest(4L, 5)))));
        verify(ordemRepository, never()).saveAndFlush(any());
    }

    @Test
    void deveRecusarServicoRepetido() {
        when(catalogoServicoPort.buscarServicoAtivo(3L))
                .thenReturn(new ItemOrcavel(3L, "Troca", new BigDecimal("100.00")));
        var item = new AdicionarItemRequest(3L, 1);

        assertThrows(ConflitoException.class, () -> useCase.executar(request(List.of(item, item), null)));
        verify(ordemRepository, never()).saveAndFlush(any());
    }

    @Test
    void naoDeveSalvarQuandoVinculoForInvalido() {
        doThrow(new RegraDeNegocioException("Veículo não pertence ao cliente informado."))
                .when(clienteVeiculoPort).validarVinculo(1L, 2L);

        assertThrows(RegraDeNegocioException.class,
                () -> useCase.executar(request(List.of(new AdicionarItemRequest(3L, 1)), null)));
        verify(ordemRepository, never()).saveAndFlush(any());
    }
}
