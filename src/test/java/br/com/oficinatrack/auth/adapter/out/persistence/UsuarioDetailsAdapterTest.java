package br.com.oficinatrack.auth.adapter.out.persistence;

import br.com.oficinatrack.auth.domain.Role;
import br.com.oficinatrack.auth.domain.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsAdapterTest {

    @Mock
    private UsuarioJpaRepository usuarioRepository;

    @InjectMocks
    private UsuarioDetailsAdapter userDetailsService;

    @Test
    void deveRetornarUsuarioComIdSenhaEPapelQuandoExiste() {
        UsuarioJpaEntity entidade = new UsuarioJpaEntity(Usuario.cadastrar("admin", "hash", Role.GESTOR));
        ReflectionTestUtils.setField(entidade, "id", 9L);
        when(usuarioRepository.findByUsername("admin")).thenReturn(Optional.of(entidade));

        UserDetails resultado = userDetailsService.loadUserByUsername("admin");

        assertEquals("admin", resultado.getUsername());
        assertEquals("hash", resultado.getPassword());
        assertEquals(9L, ((UsuarioAutenticado) resultado).getId());
        assertEquals("ROLE_GESTOR", resultado.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .findFirst().orElseThrow());
    }

    @Test
    void deveLancarExcecaoQuandoUsuarioNaoExiste() {
        when(usuarioRepository.findByUsername("fantasma")).thenReturn(Optional.empty());

        assertEquals("Usuário não encontrado: fantasma", assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("fantasma")).getMessage());
    }
}
