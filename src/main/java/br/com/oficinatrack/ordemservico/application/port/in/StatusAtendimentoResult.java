package br.com.oficinatrack.ordemservico.application.port.in;

import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import io.swagger.v3.oas.annotations.media.Schema;

/** O que o cliente vê do andamento da ordem pelo acesso público. */
@Schema(name = "Status")
public record StatusAtendimentoResult(String numeroOs, StatusOrdemServico status, Long orcamentoAtualId) {
}
