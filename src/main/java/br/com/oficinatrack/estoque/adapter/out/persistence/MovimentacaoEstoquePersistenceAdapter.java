package br.com.oficinatrack.estoque.adapter.out.persistence;

import br.com.oficinatrack.estoque.application.port.out.MovimentacaoEstoqueRepositoryPort;
import br.com.oficinatrack.estoque.domain.MovimentacaoEstoque;
import org.springframework.stereotype.Component;

@Component
class MovimentacaoEstoquePersistenceAdapter implements MovimentacaoEstoqueRepositoryPort {

    private final MovimentacaoEstoqueJpaRepository repository;

    MovimentacaoEstoquePersistenceAdapter(MovimentacaoEstoqueJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void registrar(MovimentacaoEstoque movimentacao) {
        repository.save(new MovimentacaoEstoqueJpaEntity(movimentacao));
    }
}
