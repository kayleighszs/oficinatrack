package br.com.oficinatrack.estoque.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface MovimentacaoEstoqueJpaRepository extends JpaRepository<MovimentacaoEstoqueJpaEntity, Long> {
}
