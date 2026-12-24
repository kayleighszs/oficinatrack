package br.com.oficinatrack.publico.adapter.in.web;

import br.com.oficinatrack.ordemservico.application.port.in.OrcamentoPublicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.StatusAtendimentoResult;
import br.com.oficinatrack.publico.adapter.in.web.dto.DecisaoOrcamentoRequest;
import br.com.oficinatrack.publico.application.port.in.ConsultaPublicaUseCase;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/publico/ordens-servico/{numeroOs}")
@Validated
@SecurityRequirement(name = "publicAccessToken")
public class ConsultaPublicaController {
    private final ConsultaPublicaUseCase service;

    public ConsultaPublicaController(ConsultaPublicaUseCase service) { this.service = service; }

    @GetMapping("/status")
    public ResponseEntity<StatusAtendimentoResult> status(@Parameter(hidden = true)
                                         @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
                                         @PathVariable String numeroOs) {
        return semCache(service.consultarStatus(token, numeroOs));
    }

    @GetMapping("/orcamentos/{orcamentoId}")
    public ResponseEntity<OrcamentoPublicoResult> orcamento(
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable String numeroOs, @PathVariable @Positive Long orcamentoId) {
        return semCache(service.consultarOrcamento(token, numeroOs, orcamentoId));
    }

    @PostMapping("/orcamentos/{orcamentoId}/decisoes")
    public ResponseEntity<OrdemServicoResult> decidir(
            @Parameter(hidden = true)
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String token,
            @PathVariable String numeroOs, @PathVariable @Positive Long orcamentoId,
            @Valid @RequestBody DecisaoOrcamentoRequest request) {
        return semCache(service.decidir(token, numeroOs, orcamentoId, request.paraDecisao(), request.motivo()));
    }

    private <T> ResponseEntity<T> semCache(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
