package br.com.oficinatrack.ordemservico.domain;

import java.math.BigDecimal;

public class ItemServicoOrdem {
    private final Long id;
    private final Long servicoId;
    private final String descricao;
    private final BigDecimal valorUnitario;
    private final Integer quantidade;

    private ItemServicoOrdem(Long id, Long servicoId, String descricao, BigDecimal valorUnitario, Integer quantidade) {
        this.id = id;
        this.servicoId = servicoId;
        this.descricao = descricao;
        this.valorUnitario = valorUnitario;
        this.quantidade = quantidade;
    }

    static ItemServicoOrdem novo(Long servicoId, String descricao, BigDecimal valorUnitario, Integer quantidade) {
        return new ItemServicoOrdem(null, servicoId, descricao, valorUnitario, quantidade);
    }

    /** Recria um item já gravado, sem validar de novo. */
    public static ItemServicoOrdem reconstituir(Long id, Long servicoId, String descricao, BigDecimal valorUnitario,
                                                Integer quantidade) {
        return new ItemServicoOrdem(id, servicoId, descricao, valorUnitario, quantidade);
    }

    public BigDecimal subtotal() { return valorUnitario.multiply(BigDecimal.valueOf(quantidade)); }

    public Long getId() { return id; }
    public Long getServicoId() { return servicoId; }
    public String getDescricao() { return descricao; }
    public BigDecimal getValorUnitario() { return valorUnitario; }
    public Integer getQuantidade() { return quantidade; }
}
