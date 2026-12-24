package br.com.oficinatrack.catalogoservicos.application.port.out;

import br.com.oficinatrack.catalogoservicos.domain.Servico;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Persistência dos serviços do catálogo.
 */
public interface ServicoRepositoryPort {

    Servico salvar(Servico servico);

    Optional<Servico> buscarPorId(Long id);

    Page<Servico> listarTodos(Pageable paginacao);

    Page<Servico> listarPorTrechoDoNome(String nome, Pageable paginacao);
}
