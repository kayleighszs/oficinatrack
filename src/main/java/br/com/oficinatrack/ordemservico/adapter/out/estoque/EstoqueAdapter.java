package br.com.oficinatrack.ordemservico.adapter.out.estoque;

import br.com.oficinatrack.estoque.application.port.in.BaixarEstoqueUseCase;
import br.com.oficinatrack.estoque.application.port.in.ConsultarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.ItemDeBaixa;
import br.com.oficinatrack.estoque.application.port.in.PecaResult;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.out.ItemOrcavel;
import br.com.oficinatrack.shared.exception.ConflitoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class EstoqueAdapter implements EstoquePort {
    private final ConsultarPecasUseCase consultarPecas;
    private final BaixarEstoqueUseCase baixarEstoque;

    EstoqueAdapter(ConsultarPecasUseCase consultarPecas, BaixarEstoqueUseCase baixarEstoque) {
        this.consultarPecas = consultarPecas;
        this.baixarEstoque = baixarEstoque;
    }

    @Override
    public ItemOrcavel buscarPecaDisponivel(Long pecaId, int quantidade) {
        PecaResult peca = consultarPecas.localizarPorId(pecaId)
                .filter(p -> Boolean.TRUE.equals(p.ativo()))
                .orElseThrow(() -> new RegraDeNegocioException("Peça inexistente ou inativa."));
        if (peca.quantidadeEstoque() < quantidade)
            throw new ConflitoException("Peça indisponível no estoque: " + peca.nome()
                    + ". Disponível: " + peca.quantidadeEstoque() + ", solicitado: " + quantidade + ".");
        return new ItemOrcavel(peca.id(), peca.nome(), peca.valorUnitario());
    }

    @Override
    public void baixar(Long ordemServicoId, Long orcamentoId, List<ConsumoPeca> consumos) {
        baixarEstoque.baixarParaOrdemServico(ordemServicoId, orcamentoId, consumos.stream()
                .map(consumo -> new ItemDeBaixa(consumo.pecaId(), consumo.quantidade()))
                .toList());
    }
}
