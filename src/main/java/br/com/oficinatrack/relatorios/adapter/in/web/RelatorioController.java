package br.com.oficinatrack.relatorios.adapter.in.web;

import br.com.oficinatrack.relatorios.application.port.in.ConsultarRelatoriosUseCase;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/relatorios")
public class RelatorioController {
    private final ConsultarRelatoriosUseCase service;

    public RelatorioController(ConsultarRelatoriosUseCase service) { this.service = service; }

    @GetMapping("/tempo-medio-execucao")
    @PreAuthorize("hasRole('GESTOR')")
    public TempoMedioExecucaoResponse tempoMedioExecucao() {
        return TempoMedioExecucaoResponse.de(service.tempoMedioExecucao());
    }
}
