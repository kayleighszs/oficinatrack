package br.com.oficinatrack.estoque.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity(name = "Peca")
@Table(name = "peca")
class PecaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "versao_registro")
    private Long versaoRegistro;

    private String nome;

    @Column(name = "valor_unitario")
    private BigDecimal valorUnitario;

    @Column(name = "quantidade_estoque")
    private Integer quantidadeEstoque;

    @Column(name = "estoque_minimo")
    private Integer estoqueMinimo;

    private Boolean ativo;

    @Column(name = "criado_em")
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    protected PecaJpaEntity() {
    }

    PecaJpaEntity(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    void atualizar(String nome, BigDecimal valorUnitario, Integer quantidadeEstoque, Integer estoqueMinimo,
                   Boolean ativo, LocalDateTime atualizadoEm) {
        this.nome = nome;
        this.valorUnitario = valorUnitario;
        this.quantidadeEstoque = quantidadeEstoque;
        this.estoqueMinimo = estoqueMinimo;
        this.ativo = ativo;
        this.atualizadoEm = atualizadoEm;
    }

    Long getId() {
        return id;
    }

    Long getVersaoRegistro() {
        return versaoRegistro;
    }

    String getNome() {
        return nome;
    }

    BigDecimal getValorUnitario() {
        return valorUnitario;
    }

    Integer getQuantidadeEstoque() {
        return quantidadeEstoque;
    }

    Integer getEstoqueMinimo() {
        return estoqueMinimo;
    }

    Boolean getAtivo() {
        return ativo;
    }

    LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
