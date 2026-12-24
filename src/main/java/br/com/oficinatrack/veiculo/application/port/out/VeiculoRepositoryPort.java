package br.com.oficinatrack.veiculo.application.port.out;

import br.com.oficinatrack.veiculo.domain.Veiculo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Persistência dos veículos.
 */
public interface VeiculoRepositoryPort {

    Veiculo salvar(Veiculo veiculo);

    Optional<Veiculo> buscarPorId(Long id);

    /**
     * Veículos em ordem de id. Filtros nulos são ignorados.
     */
    List<Veiculo> buscar(Long clienteId, Boolean ativo);

    boolean existeAlgumaPlaca(Collection<String> placas);
}
