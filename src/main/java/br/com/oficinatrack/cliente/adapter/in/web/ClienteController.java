package br.com.oficinatrack.cliente.adapter.in.web;

import br.com.oficinatrack.cliente.adapter.in.web.dto.AtualizarClienteRequest;
import br.com.oficinatrack.cliente.adapter.in.web.dto.CadastrarClienteRequest;
import br.com.oficinatrack.cliente.adapter.in.web.dto.ClienteResponse;
import br.com.oficinatrack.cliente.application.port.in.ConsultarClientesUseCase;
import br.com.oficinatrack.cliente.application.port.in.GerenciarClientesUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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

import java.util.List;

@RestController
@RequestMapping("/clientes")
@Validated
public class ClienteController implements SwaggerCliente {

    private final GerenciarClientesUseCase gerenciarClientes;
    private final ConsultarClientesUseCase consultarClientes;
    private final ClienteWebMapper mapper;

    ClienteController(GerenciarClientesUseCase gerenciarClientes, ConsultarClientesUseCase consultarClientes,
                      ClienteWebMapper mapper) {
        this.gerenciarClientes = gerenciarClientes;
        this.consultarClientes = consultarClientes;
        this.mapper = mapper;
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    @PostMapping
    public ResponseEntity<Void> cadastrar(@Valid @RequestBody CadastrarClienteRequest request) {
        gerenciarClientes.cadastrar(mapper.paraComando(request));
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    @GetMapping
    public ResponseEntity<List<ClienteResponse>> listar(@RequestParam(value = "cpfCnpj", required = false) String cpfCnpj,
                                                        @RequestParam(value = "nome", required = false) String nome) {
        return ResponseEntity.ok(mapper.paraRespostas(consultarClientes.listar(cpfCnpj, nome)));
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE', 'MECANICO')")
    @GetMapping("{id}")
    public ResponseEntity<ClienteResponse> buscarPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(mapper.paraResposta(consultarClientes.buscarPorId(id)));
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    @PutMapping("{id}")
    public ResponseEntity<ClienteResponse> atualizar(@PathVariable("id") Long id,
                                                     @RequestBody AtualizarClienteRequest request) {
        return ResponseEntity.ok(mapper.paraResposta(gerenciarClientes.atualizar(id, mapper.paraComando(request))));
    }

    @PreAuthorize("hasAnyRole('GESTOR', 'ATENDENTE')")
    @PatchMapping("{id}/inativar")
    public ResponseEntity<ClienteResponse> inativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(mapper.paraResposta(gerenciarClientes.inativar(id)));
    }
}
