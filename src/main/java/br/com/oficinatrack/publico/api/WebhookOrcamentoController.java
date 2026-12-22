package br.com.oficinatrack.publico.api;

import br.com.oficinatrack.ordemservico.api.dto.OrdemServicoResponse;
import br.com.oficinatrack.publico.api.dto.DecisaoOrcamentoRequest;
import br.com.oficinatrack.publico.application.ConsultaPublicaService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Mesma decisão da rota pública, notificada por um sistema externo com a chave de API (header X-Webhook-Key). */
@RestController
@RequestMapping("/webhooks/ordens-servico/{numeroOs}")
public class WebhookOrcamentoController {
    private final ConsultaPublicaService service;

    public WebhookOrcamentoController(ConsultaPublicaService service) { this.service = service; }

    @PostMapping("/orcamentos/{orcamentoId}/decisoes")
    @PreAuthorize("hasRole('WEBHOOK')")
    public OrdemServicoResponse decidir(@PathVariable String numeroOs, @PathVariable Long orcamentoId,
                                        @Valid @RequestBody DecisaoOrcamentoRequest request) {
        return service.registrarDecisao(numeroOs, orcamentoId, request);
    }
}
