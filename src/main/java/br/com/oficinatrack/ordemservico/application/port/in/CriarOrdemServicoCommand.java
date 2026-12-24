package br.com.oficinatrack.ordemservico.application.port.in;

public record CriarOrdemServicoCommand(Long clienteId, Long veiculoId) {
}
