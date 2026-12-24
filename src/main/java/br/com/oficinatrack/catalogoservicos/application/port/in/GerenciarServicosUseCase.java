package br.com.oficinatrack.catalogoservicos.application.port.in;

/**
 * Mantém o catálogo de serviços: cadastro, atualização e inativação.
 */
public interface GerenciarServicosUseCase {

    ServicoResult cadastrar(ServicoCommand comando);

    void atualizar(Long id, ServicoCommand comando);

    void inativar(Long id);
}
