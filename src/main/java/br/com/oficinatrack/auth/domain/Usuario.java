package br.com.oficinatrack.auth.domain;

/** Usuário interno da oficina. A senha guardada é sempre o hash, nunca a senha digitada. */
public class Usuario {
    private final Long id;
    private final String username;
    private final String senha;
    private final Role role;

    private Usuario(Long id, String username, String senha, Role role) {
        this.id = id;
        this.username = username;
        this.senha = senha;
        this.role = role;
    }

    public static Usuario cadastrar(String username, String senhaCodificada, Role role) {
        return new Usuario(null, username, senhaCodificada, role);
    }

    /** Recria um usuário já gravado. */
    public static Usuario reconstituir(Long id, String username, String senha, Role role) {
        return new Usuario(id, username, senha, role);
    }

    /** Nome da autoridade usada nas regras de acesso, como ROLE_GESTOR. */
    public String autoridade() { return "ROLE_" + role.name(); }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getSenha() { return senha; }
    public Role getRole() { return role; }
}
