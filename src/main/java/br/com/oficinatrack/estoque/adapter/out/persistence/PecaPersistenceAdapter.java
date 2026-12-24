package br.com.oficinatrack.estoque.adapter.out.persistence;

import br.com.oficinatrack.estoque.application.port.out.PecaRepositoryPort;
import br.com.oficinatrack.estoque.domain.Peca;
import br.com.oficinatrack.estoque.domain.PecaNaoEncontradaException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Mantém a peça gerenciada pelo JPA: a alteração é aplicada na entidade carregada na transação,
 * preservando o bloqueio pessimista e o controle de versão do registro.
 */
@Component
class PecaPersistenceAdapter implements PecaRepositoryPort {

    private final PecaJpaRepository repository;

    PecaPersistenceAdapter(PecaJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Peca salvar(Peca peca) {
        PecaJpaEntity entidade = peca.getId() == null ? new PecaJpaEntity(peca.getCriadoEm()) : entidadeGerenciada(peca);
        entidade.atualizar(peca.getNome(), peca.getValorUnitario(), peca.getQuantidadeEstoque(),
                peca.getEstoqueMinimo(), peca.getAtivo(), peca.getAtualizadoEm());
        return paraDominio(repository.save(entidade));
    }

    @Override
    public Optional<Peca> buscarPorId(Long id) {
        return repository.findById(id).map(PecaPersistenceAdapter::paraDominio);
    }

    @Override
    public Optional<Peca> buscarParaAtualizacao(Long id) {
        return repository.buscarPorIdParaAtualizacao(id).map(PecaPersistenceAdapter::paraDominio);
    }

    @Override
    public List<Peca> buscarTodasParaAtualizacao(Collection<Long> ids) {
        return repository.buscarTodasParaAtualizacao(ids).stream()
                .map(PecaPersistenceAdapter::paraDominio)
                .toList();
    }

    @Override
    public Page<Peca> buscar(String trechoDoNome, Boolean estoqueBaixo, Pageable paginacao) {
        return repository.buscarComFiltros(trechoDoNome, estoqueBaixo, paginacao)
                .map(PecaPersistenceAdapter::paraDominio);
    }

    private PecaJpaEntity entidadeGerenciada(Peca peca) {
        PecaJpaEntity entidade = repository.findById(peca.getId())
                .orElseThrow(() -> new PecaNaoEncontradaException("Peça não encontrada com o ID: " + peca.getId()));
        if (!Objects.equals(entidade.getVersaoRegistro(), peca.getVersao())) {
            throw new ObjectOptimisticLockingFailureException(PecaJpaEntity.class, peca.getId());
        }
        return entidade;
    }

    private static Peca paraDominio(PecaJpaEntity entidade) {
        return Peca.reconstituir(entidade.getId(), entidade.getVersaoRegistro(), entidade.getNome(),
                entidade.getValorUnitario(), entidade.getQuantidadeEstoque(), entidade.getEstoqueMinimo(),
                entidade.getAtivo(), entidade.getCriadoEm(), entidade.getAtualizadoEm());
    }
}
