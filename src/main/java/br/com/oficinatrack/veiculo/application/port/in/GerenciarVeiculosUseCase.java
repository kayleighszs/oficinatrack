package br.com.oficinatrack.veiculo.application.port.in;

/**
 * Cadastro e atualização de veículos (2.1 e 2.4).
 */
public interface GerenciarVeiculosUseCase {

    VeiculoResult cadastrar(CadastrarVeiculoCommand comando);

    VeiculoResult atualizar(Long id, AtualizarVeiculoCommand comando);
}
