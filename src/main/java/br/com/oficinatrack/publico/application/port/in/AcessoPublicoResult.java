package br.com.oficinatrack.publico.application.port.in;

import java.time.LocalDateTime;

/** Acesso recém-emitido. O token só existe aqui: o banco guarda apenas o hash. */
public record AcessoPublicoResult(Long acessoId, String token, String numeroOs, LocalDateTime expiraEm) {
}
