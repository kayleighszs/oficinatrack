package br.com.oficinatrack.ordemservico.application.port.in;

/** Serviço do catálogo ou peça do estoque pedido para a ordem, pela referência e quantidade. */
public record ItemSolicitado(Long referenciaId, Integer quantidade) {
}
