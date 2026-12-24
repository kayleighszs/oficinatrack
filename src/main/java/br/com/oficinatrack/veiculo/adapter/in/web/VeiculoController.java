package br.com.oficinatrack.veiculo.adapter.in.web;

import br.com.oficinatrack.shared.adapter.in.web.ErroResponse;
import br.com.oficinatrack.veiculo.adapter.in.web.dto.VeiculoRequest;
import br.com.oficinatrack.veiculo.adapter.in.web.dto.VeiculoResponse;
import br.com.oficinatrack.veiculo.adapter.in.web.dto.VeiculoUpdateRequest;
import br.com.oficinatrack.veiculo.application.port.in.AtualizarVeiculoCommand;
import br.com.oficinatrack.veiculo.application.port.in.CadastrarVeiculoCommand;
import br.com.oficinatrack.veiculo.application.port.in.ConsultarVeiculosUseCase;
import br.com.oficinatrack.veiculo.application.port.in.GerenciarVeiculosUseCase;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/veiculos")
public class VeiculoController {

    private final GerenciarVeiculosUseCase gerenciarVeiculos;
    private final ConsultarVeiculosUseCase consultarVeiculos;

    public VeiculoController(GerenciarVeiculosUseCase gerenciarVeiculos, ConsultarVeiculosUseCase consultarVeiculos) {
        this.gerenciarVeiculos = gerenciarVeiculos;
        this.consultarVeiculos = consultarVeiculos;
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    @PostMapping
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Veículo cadastrado com sucesso"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos ou placa já cadastrada",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ErroResponse.class)
                    )
            )
    })
    public ResponseEntity<VeiculoResponse> cadastrar(@Valid @RequestBody VeiculoRequest request) {
        VeiculoResponse response = VeiculoResponse.de(gerenciarVeiculos.cadastrar(new CadastrarVeiculoCommand(
                request.getClienteId(), request.getPlaca(), request.getMarca(), request.getModelo(), request.getAno())));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.getId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    @GetMapping
    public List<VeiculoResponse> listar(@RequestParam(required = false) Long clienteId,
                                        @RequestParam(required = false) Boolean ativo) {
        return consultarVeiculos.listar(clienteId, ativo).stream()
                .map(VeiculoResponse::de)
                .toList();
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    @GetMapping("/{id}")
    public VeiculoResponse detalhar(@PathVariable Long id) {
        return VeiculoResponse.de(consultarVeiculos.detalhar(id));
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    @PatchMapping("/{id}")
    public VeiculoResponse atualizar(@PathVariable Long id, @Valid @RequestBody VeiculoUpdateRequest request) {
        return VeiculoResponse.de(gerenciarVeiculos.atualizar(id, new AtualizarVeiculoCommand(
                request.getPlaca(), request.getMarca(), request.getModelo(), request.getAno(), request.getAtivo())));
    }
}
