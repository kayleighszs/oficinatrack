package br.com.oficinatrack.publico.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface AcessoPublicoJpaRepository extends JpaRepository<AcessoPublicoJpaEntity, Long> {
    Optional<AcessoPublicoJpaEntity> findByTokenHash(String tokenHash);

    List<AcessoPublicoJpaEntity> findAllByOrdemServicoIdAndRevogadoEmIsNull(Long ordemServicoId);

    Optional<AcessoPublicoJpaEntity> findByIdAndOrdemServicoId(Long id, Long ordemServicoId);
}
