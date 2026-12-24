package br.com.oficinatrack.cliente.application.port.out;

import br.com.oficinatrack.cliente.domain.Cliente;

import java.util.List;
import java.util.Optional;

/**
 * Persistência dos clientes.
 */
public interface ClienteRepositoryPort {

    Cliente salvar(Cliente cliente);

    Optional<Cliente> buscarPorId(Long id);

    boolean existeComDocumento(String cpfCnpj);

    /**
     * Clientes ativos ordenados por nome. Um filtro vazio não restringe a busca.
     */
    List<Cliente> buscarAtivos(String trechoDoNome, String trechoDoDocumento);
}
