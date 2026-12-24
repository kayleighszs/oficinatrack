package br.com.oficinatrack.ordemservico.application.port.in;

/**
 * Registra a decisão do cliente sobre um orçamento enviado. Repetir a mesma decisão devolve a ordem sem mudar
 * nada; aprovar baixa o estoque das peças. Quem chama já autenticou (token do cliente ou chave do webhook).
 */
public interface DecidirOrcamentoUseCase {
    OrdemServicoResult decidir(String numeroOs, Long orcamentoId, DecisaoOrcamento decisao, String motivo);
}
