package br.com.oficinatrack.ordemservico.adapter.out.persistence;

import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

interface OrdemServicoJpaRepository extends JpaRepository<OrdemServicoJpaEntity, Long> {

    Optional<OrdemServicoJpaEntity> findByNumeroOs(String numeroOs);

    @Query("SELECT o.id FROM OrdemServico o WHERE o.numeroOs = :numeroOs")
    Optional<Long> findIdByNumeroOs(@Param("numeroOs") String numeroOs);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrdemServico o WHERE o.numeroOs = :numeroOs")
    Optional<OrdemServicoJpaEntity> findByNumeroOsParaAtualizacao(@Param("numeroOs") String numeroOs);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrdemServico o WHERE o.id = :id")
    Optional<OrdemServicoJpaEntity> findByIdParaAtualizacao(@Param("id") Long id);

    /** Fila da oficina: por prioridade de status e, dentro dele, a mais antiga primeiro. Sem status, omite as encerradas (finalizadas, entregues e canceladas). */
    @Query("""
            SELECT o FROM OrdemServico o
            WHERE (o.status = :status
                   OR (:status IS NULL AND o.status NOT IN (
                       br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.FINALIZADA,
                       br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.ENTREGUE,
                       br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.CANCELADA)))
              AND (:clienteId IS NULL OR o.clienteId = :clienteId)
              AND (:veiculoId IS NULL OR o.veiculoId = :veiculoId)
              AND o.criadoEm >= COALESCE(:inicio, o.criadoEm)
              AND o.criadoEm <= COALESCE(:fim, o.criadoEm)
            ORDER BY CASE o.status
                WHEN br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.EXECUCAO THEN 1
                WHEN br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.AGUARDANDO_APROVACAO THEN 2
                WHEN br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.ORCAMENTO_RECUSADO THEN 3
                WHEN br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.DIAGNOSTICO THEN 4
                WHEN br.com.oficinatrack.ordemservico.domain.StatusOrdemServico.RECEBIDA THEN 5
                ELSE 6 END, o.criadoEm ASC, o.id ASC
            """)
    Page<OrdemServicoJpaEntity> buscar(@Param("status") StatusOrdemServico status,
                                       @Param("clienteId") Long clienteId,
                                       @Param("veiculoId") Long veiculoId,
                                       @Param("inicio") LocalDateTime inicio,
                                       @Param("fim") LocalDateTime fim,
                                       Pageable pageable);
}
