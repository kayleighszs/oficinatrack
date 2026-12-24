package br.com.oficinatrack.ordemservico.domain;

public enum StatusOrdemServico {
    RECEBIDA,
    DIAGNOSTICO,
    AGUARDANDO_APROVACAO,
    EXECUCAO,
    FINALIZADA,
    ENTREGUE,
    ORCAMENTO_RECUSADO,
    CANCELADA
}
