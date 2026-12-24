package br.com.oficinatrack.ordemservico.adapter.out.persistence;

import br.com.oficinatrack.ordemservico.domain.HistoricoStatusOrdemServico;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity(name = "HistoricoStatusOrdemServico")
@Table(name = "historico_status_ordem_servico")
class HistoricoStatusOrdemServicoJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false)
    private OrdemServicoJpaEntity ordemServico;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_anterior", length = 30)
    private StatusOrdemServico statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_novo", nullable = false, length = 30)
    private StatusOrdemServico statusNovo;

    @Column(name = "alterado_em", nullable = false)
    private LocalDateTime alteradoEm;

    protected HistoricoStatusOrdemServicoJpaEntity() {}

    HistoricoStatusOrdemServicoJpaEntity(OrdemServicoJpaEntity ordemServico, HistoricoStatusOrdemServico entrada) {
        this.ordemServico = ordemServico;
        this.statusAnterior = entrada.getStatusAnterior();
        this.statusNovo = entrada.getStatusNovo();
        this.alteradoEm = entrada.getAlteradoEm();
    }

    Long getId() { return id; }

    HistoricoStatusOrdemServico paraDominio() {
        return HistoricoStatusOrdemServico.reconstituir(id, statusAnterior, statusNovo, alteradoEm);
    }
}
