package br.com.oficinatrack.catalogoservicos.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "servico")
class ServicoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "valor", nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Column(name = "tempo_medio_estimado_minutos")
    private Integer tempoMedioEstimadoMinutos;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected ServicoJpaEntity() {
    }

    ServicoJpaEntity(String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos, boolean ativo) {
        atualizar(nome, valor, tempoMedioEstimadoMinutos, ativo);
    }

    @PrePersist
    void aoCriar() {
        LocalDateTime agora = LocalDateTime.now();
        this.criadoEm = agora;
        this.atualizadoEm = agora;
        if (this.ativo == null) {
            this.ativo = true;
        }
    }

    @PreUpdate
    void aoAtualizar() {
        this.atualizadoEm = LocalDateTime.now();
    }

    void atualizar(String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos, boolean ativo) {
        this.nome = nome;
        this.valor = valor;
        this.tempoMedioEstimadoMinutos = tempoMedioEstimadoMinutos;
        this.ativo = ativo;
    }

    Long getId() {
        return id;
    }

    String getNome() {
        return nome;
    }

    BigDecimal getValor() {
        return valor;
    }

    Integer getTempoMedioEstimadoMinutos() {
        return tempoMedioEstimadoMinutos;
    }

    boolean isAtivo() {
        return Boolean.TRUE.equals(ativo);
    }

    LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
