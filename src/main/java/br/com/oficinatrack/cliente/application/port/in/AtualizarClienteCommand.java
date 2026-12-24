package br.com.oficinatrack.cliente.application.port.in;

public record AtualizarClienteCommand(String nome, String telefone, String email) {
}
