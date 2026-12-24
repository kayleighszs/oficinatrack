package br.com.oficinatrack.estoque.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

interface PecaJpaRepository extends JpaRepository<PecaJpaEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Peca p WHERE p.id IN :ids ORDER BY p.id")
    List<PecaJpaEntity> buscarTodasParaAtualizacao(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Peca p WHERE p.id = :id")
    Optional<PecaJpaEntity> buscarPorIdParaAtualizacao(@Param("id") Long id);

    @Query("""
        SELECT p FROM Peca p
        WHERE (:nome IS NULL OR LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%')))
        AND (
            :estoqueBaixo IS NULL
            OR (:estoqueBaixo = true AND p.quantidadeEstoque <= p.estoqueMinimo)
            OR (:estoqueBaixo = false AND p.quantidadeEstoque > p.estoqueMinimo)
        )
        """)
    Page<PecaJpaEntity> buscarComFiltros(@Param("nome") String nome,
                                         @Param("estoqueBaixo") Boolean estoqueBaixo,
                                         Pageable pageable);
}
