package br.com.oficinatrack.publico.adapter.out.persistence;

import br.com.oficinatrack.publico.application.port.out.AcessoPublicoRepositoryPort;
import br.com.oficinatrack.publico.domain.AcessoPublicoOrdemServico;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class AcessoPublicoPersistenceAdapter implements AcessoPublicoRepositoryPort {
    private final AcessoPublicoJpaRepository repository;

    AcessoPublicoPersistenceAdapter(AcessoPublicoJpaRepository repository) { this.repository = repository; }

    @Override
    public AcessoPublicoOrdemServico salvar(AcessoPublicoOrdemServico acesso) {
        if (acesso.getId() == null) return repository.save(new AcessoPublicoJpaEntity(acesso)).paraDominio();
        AcessoPublicoJpaEntity entidade = repository.findById(acesso.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Acesso público não encontrado."));
        entidade.atualizar(acesso);
        return entidade.paraDominio();
    }

    @Override
    public Optional<AcessoPublicoOrdemServico> buscarPorTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(AcessoPublicoJpaEntity::paraDominio);
    }

    @Override
    public List<AcessoPublicoOrdemServico> buscarAtivosDaOrdem(Long ordemServicoId) {
        return repository.findAllByOrdemServicoIdAndRevogadoEmIsNull(ordemServicoId).stream()
                .map(AcessoPublicoJpaEntity::paraDominio).toList();
    }

    @Override
    public Optional<AcessoPublicoOrdemServico> buscarDaOrdem(Long acessoId, Long ordemServicoId) {
        return repository.findByIdAndOrdemServicoId(acessoId, ordemServicoId).map(AcessoPublicoJpaEntity::paraDominio);
    }
}
