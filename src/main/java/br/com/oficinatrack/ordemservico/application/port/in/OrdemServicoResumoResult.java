package br.com.oficinatrack.ordemservico.application.port.in;

import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Linha da fila da oficina: dados da ordem e o total do orçamento mais recente, se houver. */
public record OrdemServicoResumoResult(Long id, String numeroOs, Long clienteId, Long veiculoId,
                                       StatusOrdemServico status, BigDecimal totalAtual,
                                       LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
}
