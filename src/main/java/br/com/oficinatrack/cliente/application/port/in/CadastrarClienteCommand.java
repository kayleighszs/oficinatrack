package br.com.oficinatrack.cliente.application.port.in;

public record CadastrarClienteCommand(String nome, String cpfCnpj, String telefone, String email) {
}
