package br.com.oficinatrack.veiculo.application.port.out;

/**
 * O que o módulo de veículos precisa saber sobre clientes.
 */
public interface CadastroDeClientesPort {

    boolean existeCliente(Long clienteId);
}
