package br.com.oficinatrack.ordemservico.adapter.in.web;

import br.com.oficinatrack.ordemservico.adapter.in.web.dto.AberturaCompletaRequest;
import br.com.oficinatrack.ordemservico.adapter.in.web.dto.AdicionarItemRequest;
import br.com.oficinatrack.ordemservico.adapter.in.web.dto.CancelarOrdemServicoRequest;
import br.com.oficinatrack.ordemservico.adapter.in.web.dto.CriarOrdemServicoRequest;
import br.com.oficinatrack.ordemservico.adapter.in.web.dto.OrdemServicoResumoResponse;
import br.com.oficinatrack.ordemservico.application.port.in.AbrirOrdemServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.ConsultarOrdensServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.CriarOrdemServicoCommand;
import br.com.oficinatrack.ordemservico.application.port.in.FiltroOrdensServico;
import br.com.oficinatrack.ordemservico.application.port.in.GerenciarOrdensServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/ordens-servico")
@Validated
public class OrdemServicoController {
    private final GerenciarOrdensServicoUseCase gerenciarOrdens;
    private final ConsultarOrdensServicoUseCase consultarOrdens;
    private final AbrirOrdemServicoUseCase abrirOrdemServico;

    public OrdemServicoController(GerenciarOrdensServicoUseCase gerenciarOrdens,
                                  ConsultarOrdensServicoUseCase consultarOrdens,
                                  AbrirOrdemServicoUseCase abrirOrdemServico) {
        this.gerenciarOrdens = gerenciarOrdens;
        this.consultarOrdens = consultarOrdens;
        this.abrirOrdemServico = abrirOrdemServico;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    public ResponseEntity<OrdemServicoResult> criar(@Valid @RequestBody CriarOrdemServicoRequest request) {
        return criada(gerenciarOrdens.criar(new CriarOrdemServicoCommand(request.clienteId(), request.veiculoId())));
    }

    @PostMapping("/abertura-completa")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    public ResponseEntity<OrdemServicoResult> abrirCompleta(@Valid @RequestBody AberturaCompletaRequest request) {
        return criada(abrirOrdemServico.abrir(request.paraCommand()));
    }

    @PostMapping("/{id}/diagnosticos")
    @PreAuthorize("hasAnyRole('GESTOR', 'MECANICO')")
    public OrdemServicoResult diagnosticar(@PathVariable @Positive Long id) {
        return gerenciarOrdens.iniciarDiagnostico(id);
    }

    @PostMapping("/{id}/itens-servico")
    @PreAuthorize("hasAnyRole('GESTOR', 'MECANICO')")
    public OrdemServicoResult adicionarServico(@PathVariable @Positive Long id,
                                               @Valid @RequestBody AdicionarItemRequest request) {
        return gerenciarOrdens.adicionarServico(id, request.paraItem());
    }

    @PostMapping("/{id}/itens-peca")
    @PreAuthorize("hasAnyRole('GESTOR', 'MECANICO')")
    public OrdemServicoResult adicionarPeca(@PathVariable @Positive Long id,
                                            @Valid @RequestBody AdicionarItemRequest request) {
        return gerenciarOrdens.adicionarPeca(id, request.paraItem());
    }

    @PostMapping("/{id}/orcamentos")
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    public OrdemServicoResult calcular(@PathVariable @Positive Long id) { return gerenciarOrdens.calcularOrcamento(id); }

    @PostMapping("/{id}/orcamentos/{orcamentoId}/envios")
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    public OrdemServicoResult enviar(@PathVariable @Positive Long id,
                                     @PathVariable @Positive Long orcamentoId) {
        return gerenciarOrdens.enviarOrcamento(id, orcamentoId);
    }

    @PostMapping("/{id}/finalizacoes")
    @PreAuthorize("hasAnyRole('GESTOR', 'MECANICO')")
    public OrdemServicoResult finalizar(@PathVariable @Positive Long id) { return gerenciarOrdens.finalizar(id); }

    @PostMapping("/{id}/entregas")
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    public OrdemServicoResult entregar(@PathVariable @Positive Long id) { return gerenciarOrdens.entregar(id); }

    @PostMapping("/{id}/cancelamentos")
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    public OrdemServicoResult cancelar(@PathVariable @Positive Long id,
                                       @Valid @RequestBody CancelarOrdemServicoRequest request) {
        return gerenciarOrdens.cancelar(id, request.motivo());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    public OrdemServicoResult detalhar(@PathVariable @Positive Long id) { return consultarOrdens.detalhar(id); }

    @GetMapping
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    public Page<OrdemServicoResumoResponse> listar(
            @RequestParam(required = false) StatusOrdemServico status,
            @RequestParam(required = false) Long clienteId,
            @RequestParam(required = false) Long veiculoId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
            @ParameterObject @PageableDefault Pageable pageable) {
        return consultarOrdens.listar(new FiltroOrdensServico(status, clienteId, veiculoId, inicio, fim), pageable)
                .map(OrdemServicoResumoResponse::de);
    }

    @GetMapping("/{id}/historico-status")
    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    public List<OrdemServicoResult.HistoricoResult> historico(@PathVariable @Positive Long id) {
        return consultarOrdens.detalhar(id).historico();
    }

    private static ResponseEntity<OrdemServicoResult> criada(OrdemServicoResult ordem) {
        return ResponseEntity.created(URI.create("/ordens-servico/" + ordem.id())).body(ordem);
    }
}
