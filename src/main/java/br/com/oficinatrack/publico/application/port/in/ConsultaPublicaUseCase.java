package br.com.oficinatrack.publico.application.port.in;

import br.com.oficinatrack.ordemservico.application.port.in.DecisaoOrcamento;
import br.com.oficinatrack.ordemservico.application.port.in.OrcamentoPublicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.StatusAtendimentoResult;

/** Consultas e decisão do cliente pelo token público, enviado no header Authorization como "Bearer token". */
public interface ConsultaPublicaUseCase {
    StatusAtendimentoResult consultarStatus(String authorization, String numeroOs);

    OrcamentoPublicoResult consultarOrcamento(String authorization, String numeroOs, Long orcamentoId);

    OrdemServicoResult decidir(String authorization, String numeroOs, Long orcamentoId, DecisaoOrcamento decisao,
                               String motivo);

    /** Não valida credencial: quem chama já autenticou (token do cliente ou chave do webhook). */
    OrdemServicoResult registrarDecisao(String numeroOs, Long orcamentoId, DecisaoOrcamento decisao, String motivo);
}
