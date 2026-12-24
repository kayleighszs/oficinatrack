package br.com.oficinatrack.auth.adapter.in.web.security;

import br.com.oficinatrack.auth.application.port.in.ValidarTokenUseCase;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final ValidarTokenUseCase validarToken;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(ValidarTokenUseCase validarToken, UserDetailsService userDetailsService) {
        this.validarToken = validarToken;
        this.userDetailsService = userDetailsService;
    }

    /**
     * Token inválido, expirado ou de usuário que não existe mais não interrompe a requisição: ela segue sem
     * autenticação e as regras de acesso decidem a resposta.
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            autenticar(authHeader.substring(7));
        }
        filterChain.doFilter(request, response);
    }

    private void autenticar(String jwt) {
        try {
            validarToken.usuarioDoToken(jwt).map(userDetailsService::loadUserByUsername).ifPresent(usuario ->
                    SecurityContextHolder.getContext().setAuthentication(autenticacao(usuario)));
        } catch (RuntimeException ignorada) {
            // mesmo efeito de token inválido: segue sem autenticação
        }
    }

    private static UsernamePasswordAuthenticationToken autenticacao(UserDetails usuario) {
        return new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
    }
}
