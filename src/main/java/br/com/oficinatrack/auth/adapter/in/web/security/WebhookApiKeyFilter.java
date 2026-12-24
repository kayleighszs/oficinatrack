package br.com.oficinatrack.auth.adapter.in.web.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;

/**
 * Autentica as chamadas de /webhooks/** pelo header X-Webhook-Key.
 */
class WebhookApiKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Webhook-Key";

    private final byte[] chaveEsperada;

    WebhookApiKeyFilter(String chaveEsperada) {
        this.chaveEsperada = chaveEsperada == null || chaveEsperada.isBlank()
                ? null : chaveEsperada.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!chaveValida(request.getHeader(HEADER))) {
            recusar(response);
            return;
        }
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "webhook", null, AuthorityUtils.createAuthorityList("ROLE_WEBHOOK")));
        SecurityContextHolder.setContext(contexto);
        filterChain.doFilter(request, response);
    }

    // sem chave configurada, recusa tudo; MessageDigest.isEqual compara em tempo constante
    private boolean chaveValida(String recebida) {
        return chaveEsperada != null && recebida != null
                && MessageDigest.isEqual(chaveEsperada, recebida.getBytes(StandardCharsets.UTF_8));
    }

    private void recusar(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("""
                {"timestamp":"%s","status":401,"erro":"Unauthorized","mensagem":"Chave de webhook ausente ou inválida."}
                """.formatted(LocalDateTime.now()).trim());
    }
}
