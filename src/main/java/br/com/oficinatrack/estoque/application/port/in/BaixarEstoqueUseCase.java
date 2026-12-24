package br.com.oficinatrack.estoque.application.port.in;

import java.util.List;

/**
 * Baixa atômica das peças de um orçamento aprovado.
 */
public interface BaixarEstoqueUseCase {

    /**
     * Bloqueia as peças em ordem de id, debita cada item e registra a movimentação BAIXA_OS.
     * Qualquer falha desfaz a baixa inteira.
     */
    void baixarParaOrdemServico(Long ordemServicoId, Long orcamentoId, List<ItemDeBaixa> itens);
}
