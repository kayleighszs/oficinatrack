package br.com.oficinatrack.estoque.application.port.in;

import br.com.oficinatrack.estoque.domain.TipoMovimentacao;

/**
 * Movimentação manual de estoque feita pelo usuário autenticado.
 */
public record MovimentarEstoqueCommand(TipoMovimentacao tipo, Integer quantidade, Long usuarioId) {
}
