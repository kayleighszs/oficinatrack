package br.com.oficinatrack.veiculo.application.port.in;

/**
 * Atualização parcial: somente os campos não nulos são alterados. {@code ativo = false} inativa o veículo.
 */
public record AtualizarVeiculoCommand(String placa, String marca, String modelo, Integer ano, Boolean ativo) {
}
