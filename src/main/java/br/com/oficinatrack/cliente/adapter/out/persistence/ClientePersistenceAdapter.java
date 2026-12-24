package br.com.oficinatrack.cliente.adapter.out.persistence;

import br.com.oficinatrack.cliente.application.port.out.ClienteRepositoryPort;
import br.com.oficinatrack.cliente.domain.Cliente;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class ClientePersistenceAdapter implements ClienteRepositoryPort {

    private final ClienteJpaRepository repository;

    ClientePersistenceAdapter(ClienteJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Cliente salvar(Cliente cliente) {
        ClienteJpaEntity entidade = cliente.getId() == null
                ? new ClienteJpaEntity(cliente.getCpfCnpj(), cliente.getTipoPessoa())
                : entidadeExistente(cliente.getId());
        entidade.atualizar(cliente.getNome(), cliente.getTelefone(), cliente.getEmail(), cliente.isAtivo());
        return paraDominio(repository.save(entidade));
    }

    @Override
    public Optional<Cliente> buscarPorId(Long id) {
        return repository.findById(id).map(ClientePersistenceAdapter::paraDominio);
    }

    @Override
    public boolean existeComDocumento(String cpfCnpj) {
        return repository.existsByCpfCnpj(cpfCnpj);
    }

    @Override
    public List<Cliente> buscarAtivos(String trechoDoNome, String trechoDoDocumento) {
        // string vazia = "sem filtro"; evita enviar null, que o PostgreSQL tipa como bytea
        return repository.buscarClientesComFiltros(vazioSeNulo(trechoDoNome), vazioSeNulo(trechoDoDocumento)).stream()
                .map(ClientePersistenceAdapter::paraDominio)
                .toList();
    }

    private ClienteJpaEntity entidadeExistente(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("cliente não encontrado com o id: " + id));
    }

    private static String vazioSeNulo(String valor) {
        return valor == null ? "" : valor;
    }

    private static Cliente paraDominio(ClienteJpaEntity entidade) {
        return Cliente.reconstituir(entidade.getId(), entidade.getNome(), entidade.getCpfCnpj(),
                entidade.getTipoPessoa(), entidade.getTelefone(), entidade.getEmail(), entidade.isAtivo(),
                entidade.getCriadoEm(), entidade.getAtualizadoEm());
    }
}
