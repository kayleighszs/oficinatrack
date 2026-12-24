package br.com.oficinatrack.veiculo.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

interface VeiculoJpaRepository extends JpaRepository<VeiculoJpaEntity, Long> {

    boolean existsByPlacaIn(Collection<String> placas);

    @Query("""
            select v from Veiculo v
            where (:clienteId is null or v.clienteId = :clienteId)
              and (:ativo is null or v.ativo = :ativo)
            order by v.id
            """)
    List<VeiculoJpaEntity> buscar(@Param("clienteId") Long clienteId, @Param("ativo") Boolean ativo);
}
