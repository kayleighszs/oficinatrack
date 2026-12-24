package br.com.oficinatrack.ordemservico.application.port.in;

import br.com.oficinatrack.ordemservico.domain.StatusOrcamento;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/** Orçamento como o cliente o vê pelo acesso público, sem ids internos dos itens. */
@Schema(name = "OrcamentoPublico")
public record OrcamentoPublicoResult(Long id, Integer versao, BigDecimal total, StatusOrcamento status,
                                     List<ItemPublico> servicos, List<ItemPublico> pecas) {

    @Schema(name = "Item")
    public record ItemPublico(String descricao, BigDecimal valorUnitario, Integer quantidade, BigDecimal subtotal) {}
}
