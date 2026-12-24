package br.com.oficinatrack.auth.adapter.out.security;

import br.com.oficinatrack.auth.application.port.out.TokenPort;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;
import java.util.Optional;

@Component
class JwtTokenAdapter implements TokenPort {
    private final String secretKey;
    private final long expirationTime;

    JwtTokenAdapter(@Value("${api.security.token.secret}") String secretKey,
                    @Value("${api.security.token.expiration}") long expirationTime) {
        this.secretKey = secretKey;
        this.expirationTime = expirationTime;
    }

    private Key getSignKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes());
    }

    @Override
    public String emitir(String username) {
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(getSignKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    @Override
    public long validadeEmMilissegundos() {
        return expirationTime;
    }

    /** O parser recusa assinatura errada, token malformado e token expirado; todos viram vazio. */
    @Override
    public Optional<String> usuarioDoToken(String token) {
        try {
            return Optional.ofNullable(extrairTodasClaims(token).getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private Claims extrairTodasClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
