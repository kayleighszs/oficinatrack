package br.com.oficinatrack.estoque.application.port.in;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Consultas ao estoque de peças.
 */
public interface ConsultarPecasUseCase {

    /**
     * Filtra por trecho do nome e, se informado, por estoque baixo (saldo menor ou igual ao mínimo).
     */
    Page<PecaResult> listar(String nome, Boolean estoqueBaixo, Pageable paginacao);

    PecaResult buscarPorId(Long id);

    Optional<PecaResult> localizarPorId(Long id);
}
