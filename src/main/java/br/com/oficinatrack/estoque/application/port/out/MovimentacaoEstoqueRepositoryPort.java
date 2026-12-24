package br.com.oficinatrack.estoque.application.port.out;

import br.com.oficinatrack.estoque.domain.MovimentacaoEstoque;

/**
 * Registro das movimentações de estoque.
 */
public interface MovimentacaoEstoqueRepositoryPort {

    void registrar(MovimentacaoEstoque movimentacao);
}
