package br.com.oficinatrack.publico.adapter.in.web;

import br.com.oficinatrack.publico.adapter.in.web.dto.AcessoPublicoResponse;
import br.com.oficinatrack.publico.application.port.in.GerenciarAcessosPublicosUseCase;
import jakarta.validation.constraints.Positive;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController
@RequestMapping("/ordens-servico/{ordemId}/acessos-publicos")
@Validated
@PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
public class AcessoPublicoController {
    private final GerenciarAcessosPublicosUseCase service;

    public AcessoPublicoController(GerenciarAcessosPublicosUseCase service) { this.service = service; }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public ResponseEntity<AcessoPublicoResponse> emitir(@PathVariable @Positive Long ordemId) {
        AcessoPublicoResponse response = AcessoPublicoResponse.de(service.emitir(ordemId));
        return ResponseEntity.created(URI.create("/ordens-servico/" + ordemId + "/acessos-publicos/"
                + response.acessoId())).body(response);
    }

    @DeleteMapping("/{acessoId}")
    public ResponseEntity<Void> revogar(@PathVariable @Positive Long ordemId,
                                        @PathVariable @Positive Long acessoId) {
        service.revogar(ordemId, acessoId);
        return ResponseEntity.noContent().build();
    }
}
