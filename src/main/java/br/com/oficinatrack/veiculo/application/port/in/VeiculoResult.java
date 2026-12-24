package br.com.oficinatrack.veiculo.application.port.in;

import br.com.oficinatrack.veiculo.domain.Veiculo;

/**
 * Visão de um veículo entregue aos adaptadores e aos outros módulos.
 */
public record VeiculoResult(Long id, String placa, String marca, String modelo, Integer ano, Long clienteId,
                            boolean ativo) {

    public static VeiculoResult de(Veiculo veiculo) {
        return new VeiculoResult(veiculo.getId(), veiculo.getPlaca().getValue(), veiculo.getMarca(),
                veiculo.getModelo(), veiculo.getAno(), veiculo.getClienteId(), veiculo.isAtivo());
    }
}
