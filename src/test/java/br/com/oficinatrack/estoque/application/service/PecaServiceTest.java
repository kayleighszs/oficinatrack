package br.com.oficinatrack.estoque.application.service;

import br.com.oficinatrack.estoque.application.port.in.AtualizarPecaCommand;
import br.com.oficinatrack.estoque.application.port.in.CadastrarPecaCommand;
import br.com.oficinatrack.estoque.application.port.in.MovimentarEstoqueCommand;
import br.com.oficinatrack.estoque.application.port.in.PecaResult;
import br.com.oficinatrack.estoque.application.port.out.MovimentacaoEstoqueRepositoryPort;
import br.com.oficinatrack.estoque.application.port.out.PecaRepositoryPort;
import br.com.oficinatrack.estoque.domain.EstoqueInsuficienteException;
import br.com.oficinatrack.estoque.domain.MovimentacaoEstoque;
import br.com.oficinatrack.estoque.domain.Origem;
import br.com.oficinatrack.estoque.domain.Peca;
import br.com.oficinatrack.estoque.domain.PecaNaoEncontradaException;
import br.com.oficinatrack.estoque.domain.TipoMovimentacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PecaService")
class PecaServiceTest {

    @Mock
    private PecaRepositoryPort pecas;

    @Mock
    private MovimentacaoEstoqueRepositoryPort movimentacoes;

    @InjectMocks
    private PecaService pecaService;

    private static Peca persistida(int estoque) {
        return Peca.reconstituir(1L, 0L, "Motor", BigDecimal.TEN, estoque, 5, true, null, null);
    }

    private void salvarDevolvendoAMesma() {
        when(pecas.salvar(any(Peca.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Nested
    @DisplayName("cadastrar")
    class Cadastrar {

        @Test
        @DisplayName("deve criar a peça ativa com os dados do comando e delegar para a porta de persistência")
        void deveCadastrarPecaEDelegarParaRepositorio() {
            salvarDevolvendoAMesma();

            PecaResult resultado = pecaService.cadastrar(new CadastrarPecaCommand("Motor", BigDecimal.TEN, 10, 5));

            ArgumentCaptor<Peca> captor = ArgumentCaptor.forClass(Peca.class);
            verify(pecas).salvar(captor.capture());
            assertThat(captor.getValue().getNome()).isEqualTo("Motor");
            assertThat(captor.getValue().getAtivo()).isTrue();
            assertThat(resultado.quantidadeEstoque()).isEqualTo(10);
            assertThat(resultado.estoqueBaixo()).isFalse();
        }

        @Test
        @DisplayName("deve propagar a validação do domínio sem persistir")
        void devePropagarExcecaoQuandoValorUnitarioInvalido() {
            assertThatThrownBy(() -> pecaService.cadastrar(new CadastrarPecaCommand("Motor", BigDecimal.ZERO, 10, 5)))
                    .isInstanceOf(IllegalArgumentException.class);
            verify(pecas, never()).salvar(any());
        }
    }

    @Nested
    @DisplayName("buscarPorId e localizarPorId")
    class BuscarPorId {

        @Test
        @DisplayName("deve devolver a peça quando existe")
        void deveRetornarPecaQuandoExiste() {
            when(pecas.buscarPorId(1L)).thenReturn(Optional.of(persistida(10)));

            assertThat(pecaService.buscarPorId(1L).nome()).isEqualTo("Motor");
            assertThat(pecaService.localizarPorId(1L)).isPresent();
        }

        @Test
        @DisplayName("deve lançar PecaNaoEncontradaException ou devolver vazio quando não existe")
        void deveLancarExcecaoQuandoNaoExiste() {
            when(pecas.buscarPorId(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> pecaService.buscarPorId(99L))
                    .isInstanceOf(PecaNaoEncontradaException.class)
                    .hasMessage("Peça não encontrada com o ID: 99");
            assertThat(pecaService.localizarPorId(99L)).isEmpty();
        }
    }

    @Nested
    @DisplayName("listar")
    class Listar {

        @Test
        @DisplayName("deve aparar o nome, delegar os filtros e mapear o resultado")
        void deveDelegarParaBuscarComFiltrosEMapearResultado() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Peca> pagina = new PageImpl<>(List.of(persistida(3)), pageable, 1);
            when(pecas.buscar("motor", true, pageable)).thenReturn(pagina);
            when(pecas.buscar("", null, pageable)).thenReturn(pagina);

            Page<PecaResult> resultado = pecaService.listar("  motor ", true, pageable);
            pecaService.listar(null, null, pageable);

            assertThat(resultado.getContent()).extracting(PecaResult::estoqueBaixo).containsExactly(true);
            verify(pecas).buscar("", null, pageable);
        }
    }

    @Nested
    @DisplayName("atualizar")
    class Atualizar {

        @Test
        @DisplayName("deve atualizar dados cadastrais sem alterar a quantidade em estoque")
        void deveAtualizarDadosCadastraisSemAlterarQuantidadeEstoque() {
            when(pecas.buscarPorId(1L)).thenReturn(Optional.of(persistida(10)));
            salvarDevolvendoAMesma();

            PecaResult resultado = pecaService.atualizar(1L, new AtualizarPecaCommand("Motor V8", BigDecimal.ONE, 2));

            assertThat(resultado.nome()).isEqualTo("Motor V8");
            assertThat(resultado.valorUnitario()).isEqualTo(BigDecimal.ONE);
            assertThat(resultado.estoqueMinimo()).isEqualTo(2);
            assertThat(resultado.quantidadeEstoque()).isEqualTo(10);
        }

        @Test
        @DisplayName("deve lançar PecaNaoEncontradaException quando a peça não existe")
        void deveLancarExcecaoQuandoPecaNaoExisteParaAtualizar() {
            when(pecas.buscarPorId(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> pecaService.atualizar(99L, new AtualizarPecaCommand("X", BigDecimal.ONE, 1)))
                    .isInstanceOf(PecaNaoEncontradaException.class);
            verify(pecas, never()).salvar(any());
        }
    }

    @Nested
    @DisplayName("movimentar")
    class Movimentar {

        @Test
        @DisplayName("deve incrementar o estoque quando o tipo é ENTRADA, usando a busca com bloqueio")
        void deveIncrementarEstoqueQuandoTipoEntrada() {
            when(pecas.buscarParaAtualizacao(1L)).thenReturn(Optional.of(persistida(10)));
            salvarDevolvendoAMesma();

            PecaResult resultado = pecaService.movimentar(1L,
                    new MovimentarEstoqueCommand(TipoMovimentacao.ENTRADA, 5, 7L));

            assertThat(resultado.quantidadeEstoque()).isEqualTo(15);
            verify(pecas, never()).buscarPorId(any());
        }

        @Test
        @DisplayName("deve debitar o estoque quando o tipo é SAIDA")
        void deveDebitarEstoqueQuandoTipoSaida() {
            when(pecas.buscarParaAtualizacao(1L)).thenReturn(Optional.of(persistida(10)));
            salvarDevolvendoAMesma();

            PecaResult resultado = pecaService.movimentar(1L,
                    new MovimentarEstoqueCommand(TipoMovimentacao.SAIDA, 4, 7L));

            assertThat(resultado.quantidadeEstoque()).isEqualTo(6);
        }

        @Test
        @DisplayName("deve registrar a movimentação com origem MANUAL e o usuário")
        void deveRegistrarMovimentacaoComOrigemManual() {
            when(pecas.buscarParaAtualizacao(1L)).thenReturn(Optional.of(persistida(10)));
            salvarDevolvendoAMesma();

            pecaService.movimentar(1L, new MovimentarEstoqueCommand(TipoMovimentacao.SAIDA, 4, 7L));

            ArgumentCaptor<MovimentacaoEstoque> captor = ArgumentCaptor.forClass(MovimentacaoEstoque.class);
            verify(movimentacoes).registrar(captor.capture());
            assertThat(captor.getValue().getPecaId()).isEqualTo(1L);
            assertThat(captor.getValue().getOrigem()).isEqualTo(Origem.MANUAL);
            assertThat(captor.getValue().getTipo()).isEqualTo(TipoMovimentacao.SAIDA);
            assertThat(captor.getValue().getQuantidade()).isEqualTo(4);
            assertThat(captor.getValue().getUsuarioId()).isEqualTo(7L);
        }

        @Test
        @DisplayName("deve lançar EstoqueInsuficienteException sem persistir quando a saída excede o disponível")
        void deveLancarEstoqueInsuficienteQuandoSaidaExcedeDisponivel() {
            when(pecas.buscarParaAtualizacao(1L)).thenReturn(Optional.of(persistida(2)));

            assertThatThrownBy(() -> pecaService.movimentar(1L,
                    new MovimentarEstoqueCommand(TipoMovimentacao.SAIDA, 3, 7L)))
                    .isInstanceOf(EstoqueInsuficienteException.class);
            verify(pecas, never()).salvar(any());
            verify(movimentacoes, never()).registrar(any());
        }

        @Test
        @DisplayName("deve lançar PecaNaoEncontradaException quando a peça não existe")
        void deveLancarPecaNaoEncontradaQuandoPecaNaoExisteParaMovimentar() {
            when(pecas.buscarParaAtualizacao(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> pecaService.movimentar(99L,
                    new MovimentarEstoqueCommand(TipoMovimentacao.ENTRADA, 1, 7L)))
                    .isInstanceOf(PecaNaoEncontradaException.class);
        }
    }
}
