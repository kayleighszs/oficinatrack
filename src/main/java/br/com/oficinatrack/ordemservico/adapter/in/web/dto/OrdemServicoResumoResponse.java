package br.com.oficinatrack.ordemservico.adapter.in.web.dto;

import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResumoResult;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrdemServicoResumoResponse(Long id, String numeroOs, Long clienteId, Long veiculoId,
                                         StatusOrdemServico status, BigDecimal totalAtual,
                                         LocalDateTime criadoEm, LocalDateTime atualizadoEm) {
    public static OrdemServicoResumoResponse de(OrdemServicoResumoResult r) {
        return new OrdemServicoResumoResponse(r.id(), r.numeroOs(), r.clienteId(), r.veiculoId(), r.status(),
                r.totalAtual(), r.criadoEm(), r.atualizadoEm());
    }
}
