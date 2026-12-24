package br.com.oficinatrack.estoque.application.service;

import br.com.oficinatrack.estoque.application.port.in.ItemDeBaixa;
import br.com.oficinatrack.estoque.application.port.out.MovimentacaoEstoqueRepositoryPort;
import br.com.oficinatrack.estoque.application.port.out.PecaRepositoryPort;
import br.com.oficinatrack.estoque.domain.EstoqueInsuficienteException;
import br.com.oficinatrack.estoque.domain.MovimentacaoEstoque;
import br.com.oficinatrack.estoque.domain.Origem;
import br.com.oficinatrack.estoque.domain.Peca;
import br.com.oficinatrack.shared.exception.ConflitoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BaixaEstoqueServiceTest {

    @Mock
    PecaRepositoryPort pecas;

    @Mock
    MovimentacaoEstoqueRepositoryPort movimentacoes;

    @InjectMocks
    BaixaEstoqueService service;

    private static Peca peca(long id, int estoque, boolean ativa) {
        return Peca.reconstituir(id, 0L, "Peça " + id, BigDecimal.TEN, estoque, 1, ativa, null, null);
    }

    @Test
    void naoFazNadaSemItens() {
        service.baixarParaOrdemServico(7L, 9L, List.of());

        verifyNoInteractions(pecas, movimentacoes);
    }

    @Test
    void bloqueiaEmOrdemDeIdDebitaERegistraCadaItem() {
        Peca filtro = peca(3L, 10, true);
        Peca oleo = peca(5L, 4, true);
        when(pecas.buscarTodasParaAtualizacao(List.of(3L, 5L))).thenReturn(List.of(filtro, oleo));

        service.baixarParaOrdemServico(7L, 9L, List.of(new ItemDeBaixa(5L, 4), new ItemDeBaixa(3L, 2)));

        assertThat(filtro.getQuantidadeEstoque()).isEqualTo(8);
        assertThat(oleo.getQuantidadeEstoque()).isZero();
        verify(pecas).salvar(filtro);
        verify(pecas).salvar(oleo);
        ArgumentCaptor<MovimentacaoEstoque> captor = ArgumentCaptor.forClass(MovimentacaoEstoque.class);
        verify(movimentacoes, times(2)).registrar(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(m -> {
            assertThat(m.getOrigem()).isEqualTo(Origem.BAIXA_OS);
            assertThat(m.getOrdemServicoId()).isEqualTo(7L);
            assertThat(m.getOrcamentoId()).isEqualTo(9L);
        });
        assertThat(captor.getAllValues()).extracting(MovimentacaoEstoque::getPecaId).containsExactly(5L, 3L);
    }

    @Test
    void recusaQuandoUmaPecaNaoExisteMais() {
        when(pecas.buscarTodasParaAtualizacao(List.of(3L, 5L))).thenReturn(List.of(peca(3L, 10, true)));

        assertThatThrownBy(() -> service.baixarParaOrdemServico(7L, 9L,
                List.of(new ItemDeBaixa(3L, 1), new ItemDeBaixa(5L, 1))))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Uma peça do orçamento não existe mais.");
        verify(movimentacoes, never()).registrar(any());
    }

    @Test
    void recusaPecaInativa() {
        when(pecas.buscarTodasParaAtualizacao(List.of(3L))).thenReturn(List.of(peca(3L, 10, false)));

        assertThatThrownBy(() -> service.baixarParaOrdemServico(7L, 9L, List.of(new ItemDeBaixa(3L, 1))))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Peça inativa não pode ser baixada: Peça 3");
    }

    @Test
    void recusaSaldoInsuficiente() {
        when(pecas.buscarTodasParaAtualizacao(List.of(3L))).thenReturn(List.of(peca(3L, 1, true)));

        assertThatThrownBy(() -> service.baixarParaOrdemServico(7L, 9L, List.of(new ItemDeBaixa(3L, 2))))
                .isInstanceOf(EstoqueInsuficienteException.class);
        verify(pecas, never()).salvar(any());
    }
}
