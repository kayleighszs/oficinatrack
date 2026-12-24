package br.com.oficinatrack.cliente.application.port.in;

/**
 * Cadastro, atualização e inativação de clientes.
 */
public interface GerenciarClientesUseCase {

    ClienteResult cadastrar(CadastrarClienteCommand comando);

    ClienteResult atualizar(Long id, AtualizarClienteCommand comando);

    ClienteResult inativar(Long id);
}
