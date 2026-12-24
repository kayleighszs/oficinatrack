package br.com.oficinatrack.auth.application.port.in;

/** JWT emitido no login e a validade dele em milissegundos. */
public record TokenEmitido(String token, Long expiraEm) {
}
