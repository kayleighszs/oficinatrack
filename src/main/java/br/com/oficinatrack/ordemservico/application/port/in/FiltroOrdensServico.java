package br.com.oficinatrack.ordemservico.application.port.in;

import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;

import java.time.LocalDateTime;

/** Filtros opcionais da fila da oficina; nulo significa sem filtro. */
public record FiltroOrdensServico(StatusOrdemServico status, Long clienteId, Long veiculoId,
                                  LocalDateTime inicio, LocalDateTime fim) {
}
