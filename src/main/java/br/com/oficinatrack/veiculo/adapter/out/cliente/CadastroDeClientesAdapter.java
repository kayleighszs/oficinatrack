package br.com.oficinatrack.veiculo.adapter.out.cliente;

import br.com.oficinatrack.cliente.application.port.in.ConsultarClientesUseCase;
import br.com.oficinatrack.veiculo.application.port.out.CadastroDeClientesPort;
import org.springframework.stereotype.Component;

/**
 * Consulta o módulo de clientes pela porta de entrada dele.
 */
@Component
class CadastroDeClientesAdapter implements CadastroDeClientesPort {

    private final ConsultarClientesUseCase consultarClientes;

    CadastroDeClientesAdapter(ConsultarClientesUseCase consultarClientes) {
        this.consultarClientes = consultarClientes;
    }

    @Override
    public boolean existeCliente(Long clienteId) {
        return consultarClientes.localizarPorId(clienteId).isPresent();
    }
}
