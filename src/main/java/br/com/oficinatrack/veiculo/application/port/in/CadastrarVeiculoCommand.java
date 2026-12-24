package br.com.oficinatrack.veiculo.application.port.in;

public record CadastrarVeiculoCommand(Long clienteId, String placa, String marca, String modelo, Integer ano) {
}
