package br.com.oficinatrack.publico.application.port.out;

import br.com.oficinatrack.publico.domain.AcessoPublicoOrdemServico;

import java.util.List;
import java.util.Optional;

public interface AcessoPublicoRepositoryPort {
    AcessoPublicoOrdemServico salvar(AcessoPublicoOrdemServico acesso);

    Optional<AcessoPublicoOrdemServico> buscarPorTokenHash(String tokenHash);

    List<AcessoPublicoOrdemServico> buscarAtivosDaOrdem(Long ordemServicoId);

    Optional<AcessoPublicoOrdemServico> buscarDaOrdem(Long acessoId, Long ordemServicoId);
}
