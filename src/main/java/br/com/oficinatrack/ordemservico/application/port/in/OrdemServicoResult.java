package br.com.oficinatrack.ordemservico.application.port.in;

import br.com.oficinatrack.ordemservico.domain.HistoricoStatusOrdemServico;
import br.com.oficinatrack.ordemservico.domain.ItemPecaOrdem;
import br.com.oficinatrack.ordemservico.domain.ItemServicoOrdem;
import br.com.oficinatrack.ordemservico.domain.Orcamento;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.ordemservico.domain.StatusOrcamento;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Visão publicada da ordem de serviço. É o corpo HTTP devolvido tanto pela oficina quanto pelo acesso público
 * e pelo webhook; por isso fica na porta de entrada e mantém os nomes de schema do contrato OpenAPI.
 */
@Schema(name = "OrdemServicoResponse")
public record OrdemServicoResult(
        Long id,
        String numeroOs,
        Long clienteId,
        Long veiculoId,
        StatusOrdemServico status,
        List<ItemResult> servicos,
        List<ItemResult> pecas,
        List<OrcamentoResult> orcamentos,
        List<HistoricoResult> historico,
        String motivoCancelamento,
        LocalDateTime canceladoEm,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm) {

    public static OrdemServicoResult de(OrdemServico os) {
        return new OrdemServicoResult(
                os.getId(), os.getNumeroOs(), os.getClienteId(), os.getVeiculoId(), os.getStatus(),
                os.getItensServico().stream().map(ItemResult::de).toList(),
                os.getItensPeca().stream().map(ItemResult::de).toList(),
                os.getOrcamentos().stream().map(OrcamentoResult::de).toList(),
                os.getHistorico().stream().map(HistoricoResult::de).toList(),
                os.getMotivoCancelamento(), os.getCanceladoEm(),
                os.getCriadoEm(), os.getAtualizadoEm());
    }

    @Schema(name = "ItemResponse")
    public record ItemResult(Long id, Long referenciaId, String descricao, BigDecimal valorUnitario,
                             Integer quantidade, BigDecimal subtotal) {
        static ItemResult de(ItemServicoOrdem i) {
            return new ItemResult(i.getId(), i.getServicoId(), i.getDescricao(), i.getValorUnitario(),
                    i.getQuantidade(), i.subtotal());
        }

        static ItemResult de(ItemPecaOrdem i) {
            return new ItemResult(i.getId(), i.getPecaId(), i.getDescricao(), i.getValorUnitario(),
                    i.getQuantidade(), i.subtotal());
        }
    }

    @Schema(name = "OrcamentoResponse")
    public record OrcamentoResult(Long id, Integer versao, BigDecimal total, StatusOrcamento status,
                                  LocalDateTime criadoEm, LocalDateTime enviadoEm,
                                  LocalDateTime decididoEm, String motivoRecusa) {
        static OrcamentoResult de(Orcamento o) {
            return new OrcamentoResult(o.getId(), o.getVersao(), o.getTotal(), o.getStatus(),
                    o.getCriadoEm(), o.getEnviadoEm(), o.getDecididoEm(), o.getMotivoRecusa());
        }
    }

    @Schema(name = "HistoricoResponse")
    public record HistoricoResult(Long id, StatusOrdemServico anterior, StatusOrdemServico novo,
                                  LocalDateTime alteradoEm) {
        static HistoricoResult de(HistoricoStatusOrdemServico h) {
            return new HistoricoResult(h.getId(), h.getStatusAnterior(), h.getStatusNovo(), h.getAlteradoEm());
        }
    }
}
