package br.com.oficinatrack.publico.adapter.out.persistence;

import br.com.oficinatrack.publico.domain.AcessoPublicoOrdemServico;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** A ordem é referenciada só pelo id: o vínculo com a tabela de ordens continua garantido pela FK no banco. */
@Entity(name = "AcessoPublicoOrdemServico")
@Table(name = "acessos_publicos_ordem_servico")
class AcessoPublicoJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ordem_servico_id", nullable = false)
    private Long ordemServicoId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "expira_em", nullable = false)
    private LocalDateTime expiraEm;

    @Column(name = "revogado_em")
    private LocalDateTime revogadoEm;

    protected AcessoPublicoJpaEntity() {}

    AcessoPublicoJpaEntity(AcessoPublicoOrdemServico acesso) {
        this.ordemServicoId = acesso.getOrdemServicoId();
        this.tokenHash = acesso.getTokenHash();
        this.criadoEm = acesso.getCriadoEm();
        this.expiraEm = acesso.getExpiraEm();
        this.revogadoEm = acesso.getRevogadoEm();
    }

    /** Depois de emitido, só a revogação muda. */
    void atualizar(AcessoPublicoOrdemServico acesso) { this.revogadoEm = acesso.getRevogadoEm(); }

    AcessoPublicoOrdemServico paraDominio() {
        return AcessoPublicoOrdemServico.reconstituir(id, ordemServicoId, tokenHash, criadoEm, expiraEm, revogadoEm);
    }
}
