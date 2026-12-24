package br.com.oficinatrack.catalogoservicos.application.port.in;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Consultas ao catálogo de serviços.
 */
public interface ConsultarServicosUseCase {

    /**
     * Lista os serviços, ativos e inativos. Com {@code nome} preenchido, filtra por trecho do nome
     * sem diferenciar maiúsculas de minúsculas.
     */
    Page<ServicoResult> listar(String nome, Pageable paginacao);

    ServicoResult buscarPorId(Long id);

    Optional<ServicoResult> buscarAtivo(Long id);
}
