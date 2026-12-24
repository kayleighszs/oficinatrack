package br.com.oficinatrack.estoque.application.port.in;

/**
 * Quantidade de uma peça consumida por uma ordem de serviço.
 */
public record ItemDeBaixa(Long pecaId, int quantidade) {
}
