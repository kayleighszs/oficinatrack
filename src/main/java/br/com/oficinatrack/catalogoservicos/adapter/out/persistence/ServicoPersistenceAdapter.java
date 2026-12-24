package br.com.oficinatrack.catalogoservicos.adapter.out.persistence;

import br.com.oficinatrack.catalogoservicos.application.port.out.ServicoRepositoryPort;
import br.com.oficinatrack.catalogoservicos.domain.Servico;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class ServicoPersistenceAdapter implements ServicoRepositoryPort {

    private final ServicoJpaRepository repository;

    ServicoPersistenceAdapter(ServicoJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Servico salvar(Servico servico) {
        ServicoJpaEntity entidade = servico.getId() == null ? novaEntidade(servico) : entidadeAtualizada(servico);
        return paraDominio(repository.save(entidade));
    }

    @Override
    public Optional<Servico> buscarPorId(Long id) {
        return repository.findById(id).map(ServicoPersistenceAdapter::paraDominio);
    }

    @Override
    public Page<Servico> listarTodos(Pageable paginacao) {
        return repository.findAll(paginacao).map(ServicoPersistenceAdapter::paraDominio);
    }

    @Override
    public Page<Servico> listarPorTrechoDoNome(String nome, Pageable paginacao) {
        return repository.findByNomeContainingIgnoreCase(nome, paginacao).map(ServicoPersistenceAdapter::paraDominio);
    }

    private static ServicoJpaEntity novaEntidade(Servico servico) {
        return new ServicoJpaEntity(servico.getNome(), servico.getValor(), servico.getTempoMedioEstimadoMinutos(),
                servico.isAtivo());
    }

    private ServicoJpaEntity entidadeAtualizada(Servico servico) {
        ServicoJpaEntity entidade = repository.findById(servico.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Serviço não encontrado com o ID: " + servico.getId()));
        entidade.atualizar(servico.getNome(), servico.getValor(), servico.getTempoMedioEstimadoMinutos(),
                servico.isAtivo());
        return entidade;
    }

    private static Servico paraDominio(ServicoJpaEntity entidade) {
        return Servico.reconstituir(entidade.getId(), entidade.getNome(), entidade.getValor(),
                entidade.getTempoMedioEstimadoMinutos(), entidade.isAtivo(), entidade.getCriadoEm(),
                entidade.getAtualizadoEm());
    }
}
