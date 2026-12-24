package br.com.oficinatrack.publico.adapter.in.web.dto;

import br.com.oficinatrack.publico.application.port.in.AcessoPublicoResult;

import java.time.LocalDateTime;

public record AcessoPublicoResponse(Long acessoId, String token, String numeroOs, LocalDateTime expiraEm) {
    public static AcessoPublicoResponse de(AcessoPublicoResult acesso) {
        return new AcessoPublicoResponse(acesso.acessoId(), acesso.token(), acesso.numeroOs(), acesso.expiraEm());
    }
}
