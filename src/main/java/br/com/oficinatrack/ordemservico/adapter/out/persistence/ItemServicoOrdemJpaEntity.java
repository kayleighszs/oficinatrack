package br.com.oficinatrack.ordemservico.adapter.out.persistence;

import br.com.oficinatrack.ordemservico.domain.ItemServicoOrdem;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity(name = "ItemServicoOrdem")
@Table(name = "itens_servico_ordem", uniqueConstraints =
        @UniqueConstraint(name = "uk_item_servico_ordem", columnNames = {"ordem_servico_id", "servico_id"}))
class ItemServicoOrdemJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false)
    private OrdemServicoJpaEntity ordemServico;

    @Column(name = "servico_id", nullable = false)
    private Long servicoId;

    @Column(nullable = false, length = 150)
    private String descricao;

    @Column(name = "valor_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorUnitario;

    @Column(nullable = false)
    private Integer quantidade;

    protected ItemServicoOrdemJpaEntity() {}

    ItemServicoOrdemJpaEntity(OrdemServicoJpaEntity ordemServico, ItemServicoOrdem item) {
        this.ordemServico = ordemServico;
        this.servicoId = item.getServicoId();
        this.descricao = item.getDescricao();
        this.valorUnitario = item.getValorUnitario();
        this.quantidade = item.getQuantidade();
    }

    Long getId() { return id; }

    ItemServicoOrdem paraDominio() {
        return ItemServicoOrdem.reconstituir(id, servicoId, descricao, valorUnitario, quantidade);
    }
}
