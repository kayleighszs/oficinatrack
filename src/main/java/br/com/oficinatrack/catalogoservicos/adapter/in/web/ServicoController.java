package br.com.oficinatrack.catalogoservicos.adapter.in.web;

import br.com.oficinatrack.catalogoservicos.adapter.in.web.dto.ServicoRequest;
import br.com.oficinatrack.catalogoservicos.adapter.in.web.dto.ServicoResponse;
import br.com.oficinatrack.catalogoservicos.application.port.in.ConsultarServicosUseCase;
import br.com.oficinatrack.catalogoservicos.application.port.in.GerenciarServicosUseCase;
import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoCommand;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
@RestController
@RequestMapping("/servicos")
@Validated
public class ServicoController {

    private final GerenciarServicosUseCase gerenciarServicos;
    private final ConsultarServicosUseCase consultarServicos;

    public ServicoController(GerenciarServicosUseCase gerenciarServicos, ConsultarServicosUseCase consultarServicos) {
        this.gerenciarServicos = gerenciarServicos;
        this.consultarServicos = consultarServicos;
    }

    @PostMapping
    public ResponseEntity<ServicoResponse> cadastrar(@Valid @RequestBody ServicoRequest request) {
        return ResponseEntity.ok(ServicoResponse.de(gerenciarServicos.cadastrar(paraComando(request))));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listar(
            @RequestParam(required = false) String nome,
            @ParameterObject @PageableDefault(size = 10, page = 0) Pageable pageable) {
        Page<ServicoResponse> pagina = consultarServicos.listar(nome, pageable).map(ServicoResponse::de);
        return ResponseEntity.ok(paginaComTotais(pagina));
    }

    @GetMapping("{id}")
    public ResponseEntity<ServicoResponse> buscarPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ServicoResponse.de(consultarServicos.buscarPorId(id)));
    }

    @PutMapping("{id}")
    public ResponseEntity<Void> atualizar(@PathVariable("id") Long id, @RequestBody ServicoRequest request) {
        gerenciarServicos.atualizar(id, paraComando(request));
        return ResponseEntity.ok().build();
    }

    @PatchMapping("{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable("id") Long id) {
        gerenciarServicos.inativar(id);
        return ResponseEntity.ok().build();
    }

    private static ServicoCommand paraComando(ServicoRequest request) {
        return new ServicoCommand(request.nome(), request.valor(), request.tempoMedioEstimado());
    }

    /**
     * Mantém o formato de listagem publicado: a página fica em "ordens", acompanhada dos totais.
     */
    private static Map<String, Object> paginaComTotais(Page<ServicoResponse> pagina) {
        Map<String, Object> resposta = new HashMap<>();
        resposta.put("ordens", pagina);
        resposta.put("currentPage", pagina.getNumber());
        resposta.put("totalItens", pagina.getTotalElements());
        resposta.put("totalPages", pagina.getTotalPages());
        return resposta;
    }
}
