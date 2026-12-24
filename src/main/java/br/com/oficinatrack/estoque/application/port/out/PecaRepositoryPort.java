package br.com.oficinatrack.estoque.application.port.out;

import br.com.oficinatrack.estoque.domain.Peca;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistência das peças.
 */
public interface PecaRepositoryPort {

    Peca salvar(Peca peca);

    Optional<Peca> buscarPorId(Long id);

    /**
     * Busca a peça com bloqueio pessimista de escrita até o fim da transação.
     */
    Optional<Peca> buscarParaAtualizacao(Long id);

    /**
     * Busca as peças em ordem de id, com bloqueio pessimista de escrita até o fim da transação.
     */
    List<Peca> buscarTodasParaAtualizacao(Collection<Long> ids);

    Page<Peca> buscar(String trechoDoNome, Boolean estoqueBaixo, Pageable paginacao);
}
