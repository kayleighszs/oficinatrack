package br.com.oficinatrack.ordemservico.application.port.in;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface ConsultarOrdensServicoUseCase {
    OrdemServicoResult detalhar(Long id);

    /** Fila da oficina por prioridade de status; a ordenação pedida pelo cliente é ignorada. */
    Page<OrdemServicoResumoResult> listar(FiltroOrdensServico filtro, Pageable pageable);

    /** Id da ordem com esse número, sem carregar a ordem. */
    Optional<Long> localizarIdPorNumero(String numeroOs);
}
