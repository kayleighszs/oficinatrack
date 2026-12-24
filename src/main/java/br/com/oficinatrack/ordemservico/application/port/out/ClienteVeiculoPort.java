package br.com.oficinatrack.ordemservico.application.port.out;

public interface ClienteVeiculoPort {

    void validarVinculo(Long clienteId, Long veiculoId);

    String buscarEmail(Long clienteId);
}
