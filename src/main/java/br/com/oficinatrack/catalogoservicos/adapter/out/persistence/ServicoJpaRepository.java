package br.com.oficinatrack.catalogoservicos.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface ServicoJpaRepository extends JpaRepository<ServicoJpaEntity, Long> {

    Page<ServicoJpaEntity> findByNomeContainingIgnoreCase(String nome, Pageable pageable);
}
