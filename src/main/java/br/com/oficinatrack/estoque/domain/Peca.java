package br.com.oficinatrack.estoque.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Peça do estoque, com saldo, estoque mínimo e versão para controle de concorrência.
 */
public class Peca {

    private final Long id;
    private final Long versao;
    private String nome;
    private BigDecimal valorUnitario;
    private Integer quantidadeEstoque;
    private Integer estoqueMinimo;
    private final Boolean ativo;
    private final LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;

    private Peca(Long id, Long versao, String nome, BigDecimal valorUnitario, Integer quantidadeEstoque,
                 Integer estoqueMinimo, Boolean ativo, LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
        this.id = id;
        this.versao = versao;
        this.nome = nome;
        this.valorUnitario = valorUnitario;
        this.quantidadeEstoque = quantidadeEstoque;
        this.estoqueMinimo = estoqueMinimo;
        this.ativo = ativo;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
    }

    public static Peca cadastrar(String nome, BigDecimal valorUnitario, Integer quantidadeEstoque, Integer estoqueMinimo) {
        validarValorUnitario(valorUnitario);
        validarEstoqueMinimo(estoqueMinimo);
        validarQuantidadeEstoque(quantidadeEstoque);
        validarNome(nome);
        LocalDateTime horarioAtual = LocalDateTime.now();
        return new Peca(null, null, nome, valorUnitario, quantidadeEstoque, estoqueMinimo, true, horarioAtual,
                horarioAtual);
    }

    /**
     * Recria uma peça já persistida, sem revalidar os dados gravados.
     */
    public static Peca reconstituir(Long id, Long versao, String nome, BigDecimal valorUnitario,
                                    Integer quantidadeEstoque, Integer estoqueMinimo, Boolean ativo,
                                    LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
        return new Peca(id, versao, nome, valorUnitario, quantidadeEstoque, estoqueMinimo, ativo, criadoEm,
                atualizadoEm);
    }

    public void atualizarDadosCadastrais(String nome, BigDecimal valorUnitario, Integer estoqueMinimo) {
        validarValorUnitario(valorUnitario);
        validarEstoqueMinimo(estoqueMinimo);
        validarNome(nome);
        this.nome = nome;
        this.valorUnitario = valorUnitario;
        this.estoqueMinimo = estoqueMinimo;
        this.atualizadoEm = LocalDateTime.now();
    }

    public void debitarEstoque(Integer quantidade) {
        validarQuantidadeMovimentada(quantidade);
        if ((this.quantidadeEstoque - quantidade) < 0) {
            throw new EstoqueInsuficienteException(
                    "Estoque insuficiente para peça " + this.id +
                            ". Disponível: " + this.quantidadeEstoque + ", solicitado: " + quantidade
            );
        }
        this.quantidadeEstoque = this.quantidadeEstoque - quantidade;
    }

    public void incrementarEstoque(Integer quantidade) {
        validarQuantidadeMovimentada(quantidade);
        this.quantidadeEstoque = this.quantidadeEstoque + quantidade;
    }

    public boolean isEstoqueBaixo() {
        return this.quantidadeEstoque <= this.estoqueMinimo;
    }

    private static void validarValorUnitario(BigDecimal valorUnitario) {
        if (valorUnitario == null || valorUnitario.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor Unitário não pode ser menor que ZERO.");
        }
    }

    private static void validarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome não pode ser vazio");
        }
    }

    private static void validarQuantidadeEstoque(Integer quantidadeEstoque) {
        if (quantidadeEstoque == null || quantidadeEstoque < 0) {
            throw new IllegalArgumentException("Quantidade Estoque minima insuficiente");
        }
    }

    private static void validarEstoqueMinimo(Integer estoqueMinimo) {
        if (estoqueMinimo == null || estoqueMinimo < 0) {
            throw new IllegalArgumentException("Quantidade Estoque minima insuficiente");
        }
    }

    private static void validarQuantidadeMovimentada(Integer quantidade) {
        if (quantidade == null || quantidade <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser maior que zero");
        }
    }

    public Long getId() {
        return id;
    }

    public Long getVersao() {
        return versao;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getValorUnitario() {
        return valorUnitario;
    }

    public Integer getQuantidadeEstoque() {
        return quantidadeEstoque;
    }

    public Integer getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
