package br.com.oficinatrack.ordemservico.application.port.in;

import java.util.List;

public record AberturaCompletaCommand(Long clienteId, Long veiculoId, List<ItemSolicitado> servicos,
                                      List<ItemSolicitado> pecas) {
}
