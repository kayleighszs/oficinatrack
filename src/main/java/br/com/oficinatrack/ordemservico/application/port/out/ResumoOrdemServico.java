package br.com.oficinatrack.ordemservico.application.port.out;

import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Projeção de leitura da fila, sem carregar itens nem histórico. */
public record ResumoOrdemServico(Long id, String numeroOs, Long clienteId, Long veiculoId, StatusOrdemServico status,
                                 BigDecimal totalAtual, LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
}
