package br.com.oficinatrack.estoque.adapter.in.web;

import br.com.oficinatrack.estoque.adapter.in.web.dto.MovimentacaoEstoqueRequest;
import br.com.oficinatrack.estoque.adapter.in.web.dto.PecaRequest;
import br.com.oficinatrack.estoque.adapter.in.web.dto.PecaResponse;
import br.com.oficinatrack.estoque.adapter.in.web.dto.PecaUpdateRequest;
import br.com.oficinatrack.estoque.application.port.in.AtualizarPecaCommand;
import br.com.oficinatrack.estoque.application.port.in.CadastrarPecaCommand;
import br.com.oficinatrack.estoque.application.port.in.ConsultarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.GerenciarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.MovimentarEstoqueCommand;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pecas")
public class PecaController {

    private final GerenciarPecasUseCase gerenciarPecas;
    private final ConsultarPecasUseCase consultarPecas;

    public PecaController(GerenciarPecasUseCase gerenciarPecas, ConsultarPecasUseCase consultarPecas) {
        this.gerenciarPecas = gerenciarPecas;
        this.consultarPecas = consultarPecas;
    }

    @PreAuthorize("hasRole('GESTOR')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<PecaResponse> cadastrar(@Valid @RequestBody PecaRequest pecaRequest) {
        PecaResponse response = PecaResponse.from(gerenciarPecas.cadastrar(new CadastrarPecaCommand(
                pecaRequest.getNome(), pecaRequest.getValorUnitario(), pecaRequest.getQuantidadeEstoque(),
                pecaRequest.getEstoqueMinimo())));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    @GetMapping
    public ResponseEntity<Page<PecaResponse>> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) Boolean estoqueBaixo,
            @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(consultarPecas.listar(nome, estoqueBaixo, pageable).map(PecaResponse::from));
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    @GetMapping("/{id}")
    public ResponseEntity<PecaResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(PecaResponse.from(consultarPecas.buscarPorId(id)));
    }

    @PreAuthorize("hasRole('GESTOR')")
    @PutMapping("/{id}")
    public ResponseEntity<PecaResponse> atualizar(@PathVariable Long id,
                                                  @Valid @RequestBody PecaUpdateRequest pecaRequest) {
        return ResponseEntity.ok(PecaResponse.from(gerenciarPecas.atualizar(id, new AtualizarPecaCommand(
                pecaRequest.getNome(), pecaRequest.getValorUnitario(), pecaRequest.getEstoqueMinimo()))));
    }

    /**
     * O id do usuário vem do principal autenticado (Usuario), sem acoplar este módulo ao módulo de autenticação.
     */
    @PreAuthorize("hasRole('GESTOR')")
    @PatchMapping("/{id}/estoque")
    public ResponseEntity<PecaResponse> movimentarEstoque(@PathVariable Long id,
                                                          @Valid @RequestBody MovimentacaoEstoqueRequest request,
                                                          @AuthenticationPrincipal(expression = "id") Long usuarioId) {
        return ResponseEntity.ok(PecaResponse.from(gerenciarPecas.movimentar(id, new MovimentarEstoqueCommand(
                request.getTipo(), request.getQuantidade(), usuarioId))));
    }
}
