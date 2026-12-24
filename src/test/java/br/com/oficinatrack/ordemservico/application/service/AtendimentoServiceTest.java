package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.OrcamentoPublicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.StatusAtendimentoResult;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.domain.ItemPecaOrdem;
import br.com.oficinatrack.ordemservico.domain.ItemServicoOrdem;
import br.com.oficinatrack.ordemservico.domain.Orcamento;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.ordemservico.domain.StatusOrcamento;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtendimentoServiceTest {
    @Mock OrdemServicoRepositoryPort ordens;
    @InjectMocks AtendimentoService service;

    private static Orcamento orcamento(long id, int versao, StatusOrcamento status) {
        return Orcamento.reconstituir(id, versao, new BigDecimal("140.00"), status, LocalDateTime.now(), null, null,
                null);
    }

    private void gravada(List<Orcamento> orcamentos) {
        LocalDateTime agora = LocalDateTime.now();
        when(ordens.buscarPorNumero("OS-1")).thenReturn(Optional.of(OrdemServico.reconstituir(7L, 1L, "OS-1", 1L,
                2L, StatusOrdemServico.AGUARDANDO_APROVACAO, null, null, agora, agora,
                List.of(ItemServicoOrdem.reconstituir(10L, 3L, "Troca", new BigDecimal("100.00"), 1)),
                List.of(ItemPecaOrdem.reconstituir(11L, 4L, "Filtro", new BigDecimal("20.00"), 2)),
                orcamentos, List.of())));
    }

    @Test
    void statusApontaOUltimoOrcamentoQueOClienteRecebeu() {
        gravada(List.of(orcamento(1L, 1, StatusOrcamento.RECUSADO), orcamento(2L, 2, StatusOrcamento.ENVIADO),
                orcamento(3L, 3, StatusOrcamento.CALCULADO)));

        assertEquals(new StatusAtendimentoResult("OS-1", StatusOrdemServico.AGUARDANDO_APROVACAO, 2L),
                service.consultarStatus("OS-1"));
    }

    @Test
    void statusSemOrcamentoEnviadoNaoApontaNenhum() {
        gravada(List.of(orcamento(1L, 1, StatusOrcamento.SUBSTITUIDO), orcamento(2L, 2, StatusOrcamento.CANCELADO)));

        assertNull(service.consultarStatus("OS-1").orcamentoAtualId());
    }

    @Test
    void orcamentoPublicoTrazItensSemIdsInternos() {
        gravada(List.of(orcamento(2L, 1, StatusOrcamento.ENVIADO)));

        OrcamentoPublicoResult resultado = service.consultarOrcamento("OS-1", 2L);

        assertEquals(new OrcamentoPublicoResult(2L, 1, new BigDecimal("140.00"), StatusOrcamento.ENVIADO,
                List.of(new OrcamentoPublicoResult.ItemPublico("Troca", new BigDecimal("100.00"), 1,
                        new BigDecimal("100.00"))),
                List.of(new OrcamentoPublicoResult.ItemPublico("Filtro", new BigDecimal("20.00"), 2,
                        new BigDecimal("40.00")))), resultado);
    }

    @Test
    void orcamentoQueOClienteNaoRecebeuNaoExisteParaEle() {
        gravada(List.of(orcamento(2L, 1, StatusOrcamento.CALCULADO)));

        assertEquals("Orçamento não encontrado.", assertThrows(RecursoNaoEncontradoException.class,
                () -> service.consultarOrcamento("OS-1", 2L)).getMessage());
    }

    @Test
    void numeroInexistenteDevolveAtendimentoNaoEncontrado() {
        when(ordens.buscarPorNumero("OS-9")).thenReturn(Optional.empty());

        assertEquals("Atendimento não encontrado.", assertThrows(RecursoNaoEncontradoException.class,
                () -> service.consultarStatus("OS-9")).getMessage());
    }
}
