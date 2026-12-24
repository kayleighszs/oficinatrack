package br.com.oficinatrack.ordemservico.adapter.out.persistence;

import br.com.oficinatrack.ordemservico.domain.ItemPecaOrdem;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity(name = "ItemPecaOrdem")
@Table(name = "itens_peca_ordem", uniqueConstraints =
        @UniqueConstraint(name = "uk_item_peca_ordem", columnNames = {"ordem_servico_id", "peca_id"}))
class ItemPecaOrdemJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false)
    private OrdemServicoJpaEntity ordemServico;

    @Column(name = "peca_id", nullable = false)
    private Long pecaId;

    @Column(nullable = false, length = 150)
    private String descricao;

    @Column(name = "valor_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorUnitario;

    @Column(nullable = false)
    private Integer quantidade;

    protected ItemPecaOrdemJpaEntity() {}

    ItemPecaOrdemJpaEntity(OrdemServicoJpaEntity ordemServico, ItemPecaOrdem item) {
        this.ordemServico = ordemServico;
        this.pecaId = item.getPecaId();
        this.descricao = item.getDescricao();
        this.valorUnitario = item.getValorUnitario();
        this.quantidade = item.getQuantidade();
    }

    Long getId() { return id; }

    ItemPecaOrdem paraDominio() {
        return ItemPecaOrdem.reconstituir(id, pecaId, descricao, valorUnitario, quantidade);
    }
}
