package br.com.oficinatrack.ordemservico.adapter.in.web.dto;

import br.com.oficinatrack.ordemservico.application.port.in.ItemSolicitado;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AdicionarItemRequest(
        @NotNull @Positive Long referenciaId,
        @NotNull @Positive Integer quantidade) {
    public ItemSolicitado paraItem() { return new ItemSolicitado(referenciaId, quantidade); }
}
