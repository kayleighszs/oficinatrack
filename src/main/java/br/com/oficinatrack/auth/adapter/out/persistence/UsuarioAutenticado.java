package br.com.oficinatrack.auth.adapter.out.persistence;

import br.com.oficinatrack.auth.domain.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Principal autenticado. É público porque os controllers leem o id com
 * {@code @AuthenticationPrincipal(expression = "id")}, avaliado por reflexão.
 */
public class UsuarioAutenticado implements UserDetails {
    private final Usuario usuario;

    UsuarioAutenticado(Usuario usuario) { this.usuario = usuario; }

    public Long getId() { return usuario.getId(); }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(usuario.autoridade()));
    }

    @Override
    public String getPassword() { return usuario.getSenha(); }

    @Override
    public String getUsername() { return usuario.getUsername(); }
}
