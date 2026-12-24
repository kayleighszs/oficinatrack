package br.com.oficinatrack.ordemservico.adapter.out.persistence;

import br.com.oficinatrack.ordemservico.application.port.in.FiltroOrdensServico;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.application.port.out.ResumoOrdemServico;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
class OrdemServicoPersistenceAdapter implements OrdemServicoRepositoryPort {
    private final OrdemServicoJpaRepository repository;

    OrdemServicoPersistenceAdapter(OrdemServicoJpaRepository repository) { this.repository = repository; }

    /**
     * Ordem nova é inserida; ordem existente é aplicada sobre a entidade gerenciada da transação, nunca por merge
     * de objeto solto. O flush antecipa os ids dos filhos novos e a checagem de versão do registro.
     */
    @Override
    public OrdemServico salvar(OrdemServico ordemServico) {
        OrdemServicoJpaEntity entidade = ordemServico.getId() == null
                ? OrdemServicoJpaEntity.nova(ordemServico) : entidadeGerenciada(ordemServico);
        entidade.atualizar(ordemServico);
        return repository.saveAndFlush(entidade).paraDominio();
    }

    @Override
    public Optional<OrdemServico> buscarPorId(Long id) {
        return repository.findById(id).map(OrdemServicoJpaEntity::paraDominio);
    }

    @Override
    public Optional<OrdemServico> buscarParaAtualizacao(Long id) {
        return repository.findByIdParaAtualizacao(id).map(OrdemServicoJpaEntity::paraDominio);
    }

    @Override
    public Optional<OrdemServico> buscarPorNumeroParaAtualizacao(String numeroOs) {
        return repository.findByNumeroOsParaAtualizacao(numeroOs).map(OrdemServicoJpaEntity::paraDominio);
    }

    @Override
    public Optional<OrdemServico> buscarPorNumero(String numeroOs) {
        return repository.findByNumeroOs(numeroOs).map(OrdemServicoJpaEntity::paraDominio);
    }

    @Override
    public Optional<Long> buscarIdPorNumero(String numeroOs) { return repository.findIdByNumeroOs(numeroOs); }

    @Override
    public Page<ResumoOrdemServico> listar(FiltroOrdensServico filtro, Pageable pageable) {
        return repository.buscar(filtro.status(), filtro.clienteId(), filtro.veiculoId(), filtro.inicio(),
                filtro.fim(), pageable).map(OrdemServicoJpaEntity::paraResumo);
    }

    private OrdemServicoJpaEntity entidadeGerenciada(OrdemServico ordemServico) {
        OrdemServicoJpaEntity entidade = repository.findById(ordemServico.getId())
                .orElseThrow(() -> new ObjectOptimisticLockingFailureException(OrdemServicoJpaEntity.class,
                        ordemServico.getId()));
        if (!Objects.equals(entidade.getVersaoRegistro(), ordemServico.getVersao()))
            throw new ObjectOptimisticLockingFailureException(OrdemServicoJpaEntity.class, ordemServico.getId());
        return entidade;
    }
}
