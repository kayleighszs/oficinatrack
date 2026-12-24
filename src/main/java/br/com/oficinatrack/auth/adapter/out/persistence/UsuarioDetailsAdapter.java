package br.com.oficinatrack.auth.adapter.out.persistence;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/** Fonte dos usuários para o Spring Security: login e filtro JWT leem o usuário e o papel daqui. */
@Component
class UsuarioDetailsAdapter implements UserDetailsService {
    private final UsuarioJpaRepository usuarioRepository;

    UsuarioDetailsAdapter(UsuarioJpaRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return usuarioRepository.findByUsername(username)
                .map(entidade -> new UsuarioAutenticado(entidade.paraDominio()))
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + username));
    }
}
