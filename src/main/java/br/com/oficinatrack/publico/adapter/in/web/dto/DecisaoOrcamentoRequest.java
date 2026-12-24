package br.com.oficinatrack.publico.adapter.in.web.dto;

import br.com.oficinatrack.ordemservico.application.port.in.DecisaoOrcamento;
import jakarta.validation.constraints.NotNull;

public record DecisaoOrcamentoRequest(@NotNull Decisao decisao, String motivo) {
    public enum Decisao { APROVADO, RECUSADO }

    public DecisaoOrcamento paraDecisao() {
        return decisao == Decisao.APROVADO ? DecisaoOrcamento.APROVADO : DecisaoOrcamento.RECUSADO;
    }
}
