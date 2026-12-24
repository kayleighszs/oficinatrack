package br.com.oficinatrack.veiculo.application.port.in;

import java.util.List;
import java.util.Optional;

/**
 * Consultas a veículos (2.2 e 2.3).
 */
public interface ConsultarVeiculosUseCase {

    /**
     * Lista em ordem de id. Filtros nulos são ignorados.
     */
    List<VeiculoResult> listar(Long clienteId, Boolean ativo);

    VeiculoResult detalhar(Long id);

    Optional<VeiculoResult> localizarPorId(Long id);
}
