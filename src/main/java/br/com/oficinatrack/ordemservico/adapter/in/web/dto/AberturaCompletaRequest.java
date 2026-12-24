package br.com.oficinatrack.ordemservico.adapter.in.web.dto;

import br.com.oficinatrack.ordemservico.application.port.in.AberturaCompletaCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record AberturaCompletaRequest(
        @NotNull @Positive Long clienteId,
        @NotNull @Positive Long veiculoId,
        List<@NotNull @Valid AdicionarItemRequest> servicos,
        List<@NotNull @Valid AdicionarItemRequest> pecas) {

    public AberturaCompletaRequest {
        servicos = servicos == null ? List.of() : servicos;
        pecas = pecas == null ? List.of() : pecas;
    }

    public AberturaCompletaCommand paraCommand() {
        return new AberturaCompletaCommand(clienteId, veiculoId,
                servicos.stream().map(AdicionarItemRequest::paraItem).toList(),
                pecas.stream().map(AdicionarItemRequest::paraItem).toList());
    }
}
