package br.com.oficinatrack.publico.adapter.in.web;

import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.publico.adapter.in.web.dto.DecisaoOrcamentoRequest;
import br.com.oficinatrack.publico.application.port.in.ConsultaPublicaUseCase;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Mesma decisão da rota pública, notificada por um sistema externo com a chave de API (header X-Webhook-Key). */
@RestController
@RequestMapping("/webhooks/ordens-servico/{numeroOs}")
public class WebhookOrcamentoController {
    private final ConsultaPublicaUseCase service;

    public WebhookOrcamentoController(ConsultaPublicaUseCase service) { this.service = service; }

    @PostMapping("/orcamentos/{orcamentoId}/decisoes")
    @PreAuthorize("hasRole('WEBHOOK')")
    public OrdemServicoResult decidir(@PathVariable String numeroOs, @PathVariable Long orcamentoId,
                                        @Valid @RequestBody DecisaoOrcamentoRequest request) {
        return service.registrarDecisao(numeroOs, orcamentoId, request.paraDecisao(), request.motivo());
    }
}
