package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.DecisaoOrcamento;
import br.com.oficinatrack.ordemservico.application.port.out.ClienteVeiculoPort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort.ConsumoPeca;
import br.com.oficinatrack.ordemservico.application.port.out.NotificacaoClientePort;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.domain.ItemPecaOrdem;
import br.com.oficinatrack.ordemservico.domain.Orcamento;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.ordemservico.domain.StatusOrcamento;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import br.com.oficinatrack.shared.exception.ConflitoException;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DecisaoOrcamentoServiceTest {
    @Mock OrdemServicoRepositoryPort ordens;
    @Mock EstoquePort estoquePort;
    @Mock ClienteVeiculoPort clienteVeiculoPort;
    @Mock NotificacaoClientePort notificacao;
    @InjectMocks DecisaoOrcamentoService service;

    /** Ordem gravada aguardando aprovação, com uma peça e o orçamento 20 no status informado. */
    private OrdemServico aguardando(StatusOrcamento statusOrcamento) {
        LocalDateTime agora = LocalDateTime.now();
        OrdemServico os = OrdemServico.reconstituir(7L, 3L, "OS-1", 1L, 2L, StatusOrdemServico.AGUARDANDO_APROVACAO,
                null, null, agora, agora, List.of(),
                List.of(ItemPecaOrdem.reconstituir(30L, 4L, "Filtro",
                        new BigDecimal("20.00"), 2)),
                List.of(Orcamento.reconstituir(20L, 1, new BigDecimal("40.00"), statusOrcamento, agora, agora,
                        null, null)),
                List.of());
        when(ordens.buscarPorNumeroParaAtualizacao("OS-1")).thenReturn(Optional.of(os));
        return os;
    }

    @Test
    void aprovarBaixaEstoqueMudaParaExecucaoEAvisaOCliente() {
        OrdemServico os = aguardando(StatusOrcamento.ENVIADO);
        when(ordens.salvar(os)).thenReturn(os);
        when(clienteVeiculoPort.buscarEmail(1L)).thenReturn("cliente@teste.com");

        var resultado = service.decidir("OS-1", 20L, DecisaoOrcamento.APROVADO, null);

        assertEquals(StatusOrdemServico.EXECUCAO, resultado.status());
        verify(estoquePort).baixar(7L, 20L, List.of(new ConsumoPeca(4L, 2)));
        verify(notificacao).enviar(eq(StatusOrdemServico.EXECUCAO), contains("foi aprovado"), eq("cliente@teste.com"));
    }

    @Test
    void recusarGuardaOMotivoSemBaixarEstoque() {
        OrdemServico os = aguardando(StatusOrcamento.ENVIADO);
        when(ordens.salvar(os)).thenReturn(os);

        var resultado = service.decidir("OS-1", 20L, DecisaoOrcamento.RECUSADO, " caro ");

        assertEquals(StatusOrdemServico.ORCAMENTO_RECUSADO, resultado.status());
        assertEquals("caro", resultado.orcamentos().getFirst().motivoRecusa());
        verifyNoInteractions(estoquePort, notificacao);
    }

    @Test
    void repetirAMesmaDecisaoNaoGravaNemBaixaDeNovo() {
        aguardando(StatusOrcamento.APROVADO);

        assertEquals(StatusOrcamento.APROVADO,
                service.decidir("OS-1", 20L, DecisaoOrcamento.APROVADO, null).orcamentos().getFirst().status());
        verify(ordens, never()).salvar(any());
        verifyNoInteractions(estoquePort, notificacao);
    }

    @Test
    void decisaoDiferenteDaJaRegistradaDevolveConflito() {
        aguardando(StatusOrcamento.RECUSADO);

        ConflitoException erro = assertThrows(ConflitoException.class,
                () -> service.decidir("OS-1", 20L, DecisaoOrcamento.APROVADO, null));
        assertEquals("Orçamento já recebeu uma decisão diferente.", erro.getMessage());
        verify(ordens, never()).salvar(any());
    }

    @Test
    void ordemOuOrcamentoInexistenteDevolveNaoEncontrado() {
        aguardando(StatusOrcamento.ENVIADO);
        when(ordens.buscarPorNumeroParaAtualizacao("OS-2")).thenReturn(Optional.empty());

        assertEquals("Atendimento não encontrado.", assertThrows(RecursoNaoEncontradoException.class,
                () -> service.decidir("OS-2", 20L, DecisaoOrcamento.APROVADO, null)).getMessage());
        assertEquals("Orçamento não encontrado.", assertThrows(RecursoNaoEncontradoException.class,
                () -> service.decidir("OS-1", 99L, DecisaoOrcamento.APROVADO, null)).getMessage());
    }
}
