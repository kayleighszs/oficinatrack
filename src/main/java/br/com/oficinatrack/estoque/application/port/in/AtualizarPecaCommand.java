package br.com.oficinatrack.estoque.application.port.in;

import java.math.BigDecimal;

/**
 * Dados cadastrais da peça. O saldo só muda por movimentação de estoque.
 */
public record AtualizarPecaCommand(String nome, BigDecimal valorUnitario, Integer estoqueMinimo) {
}
