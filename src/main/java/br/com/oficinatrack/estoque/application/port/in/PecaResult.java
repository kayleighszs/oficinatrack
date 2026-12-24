package br.com.oficinatrack.estoque.application.port.in;

import br.com.oficinatrack.estoque.domain.Peca;

import java.math.BigDecimal;

/**
 * Visão de uma peça entregue aos adaptadores e aos outros módulos.
 */
public record PecaResult(Long id, String nome, BigDecimal valorUnitario, Integer quantidadeEstoque,
                         Integer estoqueMinimo, Boolean estoqueBaixo, Boolean ativo) {

    public static PecaResult de(Peca peca) {
        return new PecaResult(peca.getId(), peca.getNome(), peca.getValorUnitario(), peca.getQuantidadeEstoque(),
                peca.getEstoqueMinimo(), peca.isEstoqueBaixo(), peca.getAtivo());
    }
}
