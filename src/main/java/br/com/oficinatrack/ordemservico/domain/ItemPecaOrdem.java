package br.com.oficinatrack.ordemservico.domain;

import java.math.BigDecimal;

public class ItemPecaOrdem {
    private final Long id;
    private final Long pecaId;
    private final String descricao;
    private final BigDecimal valorUnitario;
    private final Integer quantidade;

    private ItemPecaOrdem(Long id, Long pecaId, String descricao, BigDecimal valorUnitario, Integer quantidade) {
        this.id = id;
        this.pecaId = pecaId;
        this.descricao = descricao;
        this.valorUnitario = valorUnitario;
        this.quantidade = quantidade;
    }

    static ItemPecaOrdem novo(Long pecaId, String descricao, BigDecimal valorUnitario, Integer quantidade) {
        return new ItemPecaOrdem(null, pecaId, descricao, valorUnitario, quantidade);
    }

    /** Recria um item já gravado, sem validar de novo. */
    public static ItemPecaOrdem reconstituir(Long id, Long pecaId, String descricao, BigDecimal valorUnitario,
                                                Integer quantidade) {
        return new ItemPecaOrdem(id, pecaId, descricao, valorUnitario, quantidade);
    }

    public BigDecimal subtotal() { return valorUnitario.multiply(BigDecimal.valueOf(quantidade)); }

    public Long getId() { return id; }
    public Long getPecaId() { return pecaId; }
    public String getDescricao() { return descricao; }
    public BigDecimal getValorUnitario() { return valorUnitario; }
    public Integer getQuantidade() { return quantidade; }
}
