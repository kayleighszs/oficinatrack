package br.com.oficinatrack.ordemservico.adapter.out.estoque;

import br.com.oficinatrack.estoque.application.port.in.BaixarEstoqueUseCase;
import br.com.oficinatrack.estoque.application.port.in.ConsultarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.ItemDeBaixa;
import br.com.oficinatrack.estoque.application.port.in.PecaResult;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort.ConsumoPeca;
import br.com.oficinatrack.ordemservico.application.port.out.ItemOrcavel;
import br.com.oficinatrack.shared.exception.ConflitoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstoqueAdapterTest {
    @Mock ConsultarPecasUseCase consultarPecas;
    @Mock BaixarEstoqueUseCase baixarEstoque;
    @InjectMocks EstoqueAdapter adapter;

    private PecaResult peca(int estoque, boolean ativa) {
        return new PecaResult(4L, "Filtro", new BigDecimal("20.00"), estoque, 1, estoque <= 1, ativa);
    }

    @Test
    void deveTraduzirPecaDisponivelParaItemDaOrdem() {
        when(consultarPecas.localizarPorId(4L)).thenReturn(Optional.of(peca(5, true)));

        ItemOrcavel item = adapter.buscarPecaDisponivel(4L, 5);

        assertEquals(new ItemOrcavel(4L, "Filtro", new BigDecimal("20.00")), item);
    }

    @Test
    void deveRecusarPecaComEstoqueInsuficiente() {
        when(consultarPecas.localizarPorId(4L)).thenReturn(Optional.of(peca(2, true)));

        ConflitoException erro = assertThrows(ConflitoException.class, () -> adapter.buscarPecaDisponivel(4L, 3));
        assertEquals("Peça indisponível no estoque: Filtro. Disponível: 2, solicitado: 3.", erro.getMessage());
    }

    @Test
    void deveRecusarPecaInativaOuInexistente() {
        when(consultarPecas.localizarPorId(4L)).thenReturn(Optional.of(peca(10, false)));
        when(consultarPecas.localizarPorId(5L)).thenReturn(Optional.empty());

        RegraDeNegocioException inativa = assertThrows(RegraDeNegocioException.class,
                () -> adapter.buscarPecaDisponivel(4L, 1));
        assertThrows(RegraDeNegocioException.class, () -> adapter.buscarPecaDisponivel(5L, 1));
        assertTrue(inativa.getMessage().contains("inexistente ou inativa"));
    }

    @Test
    void deveDelegarABaixaAoModuloDeEstoque() {
        adapter.baixar(7L, 9L, List.of(new ConsumoPeca(4L, 2), new ConsumoPeca(3L, 1)));

        verify(baixarEstoque).baixarParaOrdemServico(7L, 9L, List.of(new ItemDeBaixa(4L, 2), new ItemDeBaixa(3L, 1)));
    }
}
