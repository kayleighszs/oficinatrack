package br.com.oficinatrack.ordemservico.application.port.out;

import java.math.BigDecimal;

public record ItemOrcavel(Long referenciaId, String descricao, BigDecimal valorUnitario) {
}
