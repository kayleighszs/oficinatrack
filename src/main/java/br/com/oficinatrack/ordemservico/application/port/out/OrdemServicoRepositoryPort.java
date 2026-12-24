package br.com.oficinatrack.ordemservico.application.port.out;

import br.com.oficinatrack.ordemservico.application.port.in.FiltroOrdensServico;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface OrdemServicoRepositoryPort {
    /** Grava a ordem e devolve o estado gravado, já com ids dos filhos novos e datas definidas pelo banco. */
    OrdemServico salvar(OrdemServico ordemServico);

    Optional<OrdemServico> buscarPorId(Long id);

    /** Busca com bloqueio pessimista da linha até o fim da transação. */
    Optional<OrdemServico> buscarParaAtualizacao(Long id);

    /** Busca pelo número com bloqueio pessimista da linha até o fim da transação. */
    Optional<OrdemServico> buscarPorNumeroParaAtualizacao(String numeroOs);

    Optional<OrdemServico> buscarPorNumero(String numeroOs);

    Optional<Long> buscarIdPorNumero(String numeroOs);

    Page<ResumoOrdemServico> listar(FiltroOrdensServico filtro, Pageable pageable);
}
