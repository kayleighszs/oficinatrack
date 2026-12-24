package br.com.oficinatrack.cliente.adapter.out.persistence;

import br.com.oficinatrack.cliente.domain.TipoPessoa;
import br.com.oficinatrack.shared.validation.CpfCnpj;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity(name = "Cliente")
@Table(name = "clientes")
class ClienteJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", length = 150, nullable = false)
    private String nome;

    @CpfCnpj(message = "CPF ou CNPJ inválido ou incorreto")
    @Column(name = "cpf_cnpj", length = 14, nullable = false, unique = true)
    private String cpfCnpj;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pessoa", length = 10, nullable = false)
    private TipoPessoa tipoPessoa;

    @Column(name = "telefone", length = 20)
    private String telefone;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo = true;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected ClienteJpaEntity() {
    }

    ClienteJpaEntity(String cpfCnpj, TipoPessoa tipoPessoa) {
        this.cpfCnpj = cpfCnpj;
        this.tipoPessoa = tipoPessoa;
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

    void atualizar(String nome, String telefone, String email, boolean ativo) {
        this.nome = nome;
        this.telefone = telefone;
        this.email = email;
        this.ativo = ativo;
    }

    Long getId() {
        return id;
    }

    String getNome() {
        return nome;
    }

    String getCpfCnpj() {
        return cpfCnpj;
    }

    TipoPessoa getTipoPessoa() {
        return tipoPessoa;
    }

    String getTelefone() {
        return telefone;
    }

    String getEmail() {
        return email;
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
