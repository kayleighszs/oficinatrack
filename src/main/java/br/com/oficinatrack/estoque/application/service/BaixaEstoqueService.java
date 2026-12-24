package br.com.oficinatrack.estoque.application.service;

import br.com.oficinatrack.estoque.application.port.in.BaixarEstoqueUseCase;
import br.com.oficinatrack.estoque.application.port.in.ItemDeBaixa;
import br.com.oficinatrack.estoque.application.port.out.MovimentacaoEstoqueRepositoryPort;
import br.com.oficinatrack.estoque.application.port.out.PecaRepositoryPort;
import br.com.oficinatrack.estoque.domain.MovimentacaoEstoque;
import br.com.oficinatrack.estoque.domain.Peca;
import br.com.oficinatrack.shared.exception.ConflitoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BaixaEstoqueService implements BaixarEstoqueUseCase {

    private final PecaRepositoryPort pecas;
    private final MovimentacaoEstoqueRepositoryPort movimentacoes;

    public BaixaEstoqueService(PecaRepositoryPort pecas, MovimentacaoEstoqueRepositoryPort movimentacoes) {
        this.pecas = pecas;
        this.movimentacoes = movimentacoes;
    }

    @Override
    @Transactional
    public void baixarParaOrdemServico(Long ordemServicoId, Long orcamentoId, List<ItemDeBaixa> itens) {
        // a ordem de id fixa a sequência dos bloqueios e evita deadlock entre aprovações simultâneas
        List<Long> ids = itens.stream().map(ItemDeBaixa::pecaId).sorted().toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, Peca> bloqueadas = pecas.buscarTodasParaAtualizacao(ids).stream()
                .collect(Collectors.toMap(Peca::getId, Function.identity()));
        if (bloqueadas.size() != ids.size()) {
            throw new ConflitoException("Uma peça do orçamento não existe mais.");
        }
        for (ItemDeBaixa item : itens) {
            debitar(bloqueadas.get(item.pecaId()), item.quantidade(), ordemServicoId, orcamentoId);
        }
    }

    private void debitar(Peca peca, int quantidade, Long ordemServicoId, Long orcamentoId) {
        if (!Boolean.TRUE.equals(peca.getAtivo())) {
            throw new ConflitoException("Peça inativa não pode ser baixada: " + peca.getNome());
        }
        peca.debitarEstoque(quantidade);
        pecas.salvar(peca);
        movimentacoes.registrar(MovimentacaoEstoque.registrarAutomatica(peca, quantidade, ordemServicoId, orcamentoId));
    }
}
