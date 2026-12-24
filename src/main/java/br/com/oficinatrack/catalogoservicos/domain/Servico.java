package br.com.oficinatrack.catalogoservicos.domain;

import br.com.oficinatrack.shared.exception.RegraDeNegocioException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Serviço oferecido pela oficina, com o valor e o tempo médio usados no orçamento.
 */
public class Servico {

    private final Long id;
    private String nome;
    private BigDecimal valor;
    private Integer tempoMedioEstimadoMinutos;
    private boolean ativo;
    private final LocalDateTime criadoEm;
    private final LocalDateTime atualizadoEm;

    public Servico(String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos) {
        this(null, nome, valor, tempoMedioEstimadoMinutos, true, null, null);
        validar(nome, valor);
    }

    private Servico(Long id, String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos, boolean ativo,
                    LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
        this.id = id;
        this.nome = nome;
        this.valor = valor;
        this.tempoMedioEstimadoMinutos = tempoMedioEstimadoMinutos;
        this.ativo = ativo;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
    }

    /**
     * Recria um serviço já persistido, sem revalidar os dados gravados.
     */
    public static Servico reconstituir(Long id, String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos,
                                       boolean ativo, LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
        return new Servico(id, nome, valor, tempoMedioEstimadoMinutos, ativo, criadoEm, atualizadoEm);
    }

    public void atualizarDados(String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos) {
        validar(nome, valor);
        this.nome = nome;
        this.valor = valor;
        this.tempoMedioEstimadoMinutos = tempoMedioEstimadoMinutos;
    }

    public void inativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    private static void validar(String nome, BigDecimal valor) {
        if (nome == null || nome.isBlank()) {
            throw new RegraDeNegocioException("O nome do serviço é obrigatório.");
        }
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraDeNegocioException("O valor do serviço deve ser maior que zero.");
        }
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public Integer getTempoMedioEstimadoMinutos() {
        return tempoMedioEstimadoMinutos;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
