package br.com.oficinatrack.estoque.application.port.in;

import java.math.BigDecimal;

public record CadastrarPecaCommand(String nome, BigDecimal valorUnitario, Integer quantidadeEstoque,
                                   Integer estoqueMinimo) {
}
