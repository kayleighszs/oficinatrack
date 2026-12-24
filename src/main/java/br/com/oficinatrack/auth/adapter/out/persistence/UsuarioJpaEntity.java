package br.com.oficinatrack.auth.adapter.out.persistence;

import br.com.oficinatrack.auth.domain.Role;
import br.com.oficinatrack.auth.domain.Usuario;
import jakarta.persistence.*;

@Entity(name = "Usuario")
@Table(name = "usuarios")
class UsuarioJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String senha;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    protected UsuarioJpaEntity() {}

    UsuarioJpaEntity(Usuario usuario) {
        this.username = usuario.getUsername();
        this.senha = usuario.getSenha();
        this.role = usuario.getRole();
    }

    Usuario paraDominio() { return Usuario.reconstituir(id, username, senha, role); }
}
