package br.com.oficinatrack.veiculo.adapter.out.persistence;

import br.com.oficinatrack.veiculo.application.port.out.VeiculoRepositoryPort;
import br.com.oficinatrack.veiculo.domain.Placa;
import br.com.oficinatrack.veiculo.domain.Veiculo;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
class VeiculoPersistenceAdapter implements VeiculoRepositoryPort {

    private final VeiculoJpaRepository repository;

    VeiculoPersistenceAdapter(VeiculoJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Veiculo salvar(Veiculo veiculo) {
        VeiculoJpaEntity entidade = veiculo.getId() == null
                ? new VeiculoJpaEntity(veiculo.getClienteId())
                : entidadeExistente(veiculo.getId());
        entidade.atualizar(veiculo.getPlaca().getValue(), veiculo.getMarca(), veiculo.getModelo(), veiculo.getAno(),
                veiculo.isAtivo());
        return paraDominio(repository.save(entidade));
    }

    @Override
    public Optional<Veiculo> buscarPorId(Long id) {
        return repository.findById(id).map(VeiculoPersistenceAdapter::paraDominio);
    }

    @Override
    public List<Veiculo> buscar(Long clienteId, Boolean ativo) {
        return repository.buscar(clienteId, ativo).stream()
                .map(VeiculoPersistenceAdapter::paraDominio)
                .toList();
    }

    @Override
    public boolean existeAlgumaPlaca(Collection<String> placas) {
        return repository.existsByPlacaIn(placas);
    }

    private VeiculoJpaEntity entidadeExistente(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo não encontrado: " + id));
    }

    private static Veiculo paraDominio(VeiculoJpaEntity entidade) {
        return Veiculo.reconstituir(entidade.getId(), entidade.getClienteId(), Placa.reconstituir(entidade.getPlaca()),
                entidade.getMarca(), entidade.getModelo(), entidade.getAno(), entidade.isAtivo());
    }
}
