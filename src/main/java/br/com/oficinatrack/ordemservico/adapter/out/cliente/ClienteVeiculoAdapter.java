package br.com.oficinatrack.ordemservico.adapter.out.cliente;

import br.com.oficinatrack.cliente.application.port.in.ClienteResult;
import br.com.oficinatrack.cliente.application.port.in.ConsultarClientesUseCase;
import br.com.oficinatrack.ordemservico.application.port.out.ClienteVeiculoPort;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import br.com.oficinatrack.veiculo.application.port.in.ConsultarVeiculosUseCase;
import br.com.oficinatrack.veiculo.application.port.in.VeiculoResult;
import org.springframework.stereotype.Component;

@Component
class ClienteVeiculoAdapter implements ClienteVeiculoPort {
    private final ConsultarClientesUseCase consultarClientes;
    private final ConsultarVeiculosUseCase consultarVeiculos;

    ClienteVeiculoAdapter(ConsultarClientesUseCase consultarClientes, ConsultarVeiculosUseCase consultarVeiculos) {
        this.consultarClientes = consultarClientes;
        this.consultarVeiculos = consultarVeiculos;
    }

    @Override
    public void validarVinculo(Long clienteId, Long veiculoId) {
        ClienteResult cliente = consultarClientes.localizarPorId(clienteId)
                .filter(ClienteResult::ativo)
                .orElseThrow(() -> new RegraDeNegocioException("Cliente inexistente ou inativo."));
        VeiculoResult veiculo = consultarVeiculos.localizarPorId(veiculoId)
                .filter(VeiculoResult::ativo)
                .orElseThrow(() -> new RegraDeNegocioException("Veículo inexistente ou inativo."));
        if (!veiculo.clienteId().equals(cliente.id()))
            throw new RegraDeNegocioException("Veículo não pertence ao cliente informado.");
    }

    @Override
    public String buscarEmail(Long clienteId) {
        return consultarClientes.localizarPorId(clienteId).map(ClienteResult::email).orElse(null);
    }
}
