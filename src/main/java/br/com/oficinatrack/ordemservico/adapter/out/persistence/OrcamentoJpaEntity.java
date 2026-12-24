package br.com.oficinatrack.ordemservico.adapter.out.persistence;

import br.com.oficinatrack.ordemservico.domain.Orcamento;
import br.com.oficinatrack.ordemservico.domain.StatusOrcamento;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity(name = "Orcamento")
@Table(name = "orcamentos", uniqueConstraints =
        @UniqueConstraint(name = "uk_orcamento_versao", columnNames = {"ordem_servico_id", "versao"}))
class OrcamentoJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false)
    private OrdemServicoJpaEntity ordemServico;

    @Column(nullable = false)
    private Integer versao;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOrcamento status;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "enviado_em")
    private LocalDateTime enviadoEm;

    @Column(name = "decidido_em")
    private LocalDateTime decididoEm;

    @Column(name = "motivo_recusa", length = 500)
    private String motivoRecusa;

    protected OrcamentoJpaEntity() {}

    OrcamentoJpaEntity(OrdemServicoJpaEntity ordemServico, Orcamento orcamento) {
        this.ordemServico = ordemServico;
        this.versao = orcamento.getVersao();
        this.total = orcamento.getTotal();
        this.criadoEm = orcamento.getCriadoEm();
        atualizar(orcamento);
    }

    /** Copia só o que muda depois de calculado: situação, datas de envio e decisão e o motivo da recusa. */
    void atualizar(Orcamento orcamento) {
        this.status = orcamento.getStatus();
        this.enviadoEm = orcamento.getEnviadoEm();
        this.decididoEm = orcamento.getDecididoEm();
        this.motivoRecusa = orcamento.getMotivoRecusa();
    }

    Long getId() { return id; }

    BigDecimal getTotal() { return total; }

    Orcamento paraDominio() {
        return Orcamento.reconstituir(id, versao, total, status, criadoEm, enviadoEm, decididoEm, motivoRecusa);
    }
}
