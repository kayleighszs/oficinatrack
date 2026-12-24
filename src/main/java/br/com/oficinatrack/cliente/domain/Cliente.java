package br.com.oficinatrack.cliente.domain;

import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import br.com.oficinatrack.shared.validation.DocumentoFiscal;

import java.time.LocalDateTime;

/**
 * Cliente da oficina, identificado por CPF ou CNPJ. Nunca é excluído: apenas inativado.
 */
public class Cliente {

    private final Long id;
    private String nome;
    private final String cpfCnpj;
    private final TipoPessoa tipoPessoa;
    private String telefone;
    private String email;
    private boolean ativo;
    private final LocalDateTime criadoEm;
    private final LocalDateTime atualizadoEm;

    private Cliente(Long id, String nome, String cpfCnpj, TipoPessoa tipoPessoa, String telefone, String email,
                    boolean ativo, LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
        this.id = id;
        this.nome = nome;
        this.cpfCnpj = cpfCnpj;
        this.tipoPessoa = tipoPessoa;
        this.telefone = telefone;
        this.email = email;
        this.ativo = ativo;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
    }

    /**
     * Cria um cliente ativo. O documento é normalizado e define se a pessoa é física (CPF) ou jurídica (CNPJ).
     */
    public static Cliente cadastrar(String nome, String documento, String telefone, String email) {
        String documentoNormalizado = DocumentoFiscal.normalizar(documento);
        TipoPessoa tipo = DocumentoFiscal.isCpf(documentoNormalizado) ? TipoPessoa.FISICA : TipoPessoa.JURIDICA;
        return new Cliente(null, nomeAparado(nome), documentoNormalizado, tipo, telefone, email, true, null, null);
    }

    /**
     * Recria um cliente já persistido, sem revalidar os dados gravados.
     */
    public static Cliente reconstituir(Long id, String nome, String cpfCnpj, TipoPessoa tipoPessoa, String telefone,
                                       String email, boolean ativo, LocalDateTime criadoEm,
                                       LocalDateTime atualizadoEm) {
        return new Cliente(id, nome, cpfCnpj, tipoPessoa, telefone, email, ativo, criadoEm, atualizadoEm);
    }

    /**
     * Substitui nome, telefone e e-mail. Telefone e e-mail ausentes ficam vazios; o documento não muda.
     */
    public void atualizarContato(String nome, String telefone, String email) {
        this.nome = nomeAparado(nome);
        this.telefone = telefone;
        this.email = email;
    }

    public void inativar() {
        this.ativo = false;
    }

    private static String nomeAparado(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new RegraDeNegocioException("Nome do cliente é obrigatório");
        }
        return nome.trim();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpfCnpj() {
        return cpfCnpj;
    }

    public TipoPessoa getTipoPessoa() {
        return tipoPessoa;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEmail() {
        return email;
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
