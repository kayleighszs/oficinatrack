package br.com.oficinatrack.estoque.domain;

import java.time.LocalDateTime;

/**
 * Registro imutável de uma entrada ou saída de estoque, manual ou pela baixa de uma ordem de serviço.
 */
public class MovimentacaoEstoque {

    private final Long pecaId;
    private final TipoMovimentacao tipo;
    private final Integer quantidade;
    private final Origem origem;
    private final Long ordemServicoId; // preenchido só quando origem = BAIXA_OS
    private final Long orcamentoId;
    private final Long usuarioId; // preenchido só quando origem = MANUAL
    private final LocalDateTime criadoEm;

    public MovimentacaoEstoque(Long pecaId, TipoMovimentacao tipo, Integer quantidade, Origem origem,
                               Long ordemServicoId, Long orcamentoId, Long usuarioId, LocalDateTime criadoEm) {
        this.pecaId = pecaId;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.origem = origem;
        this.ordemServicoId = ordemServicoId;
        this.orcamentoId = orcamentoId;
        this.usuarioId = usuarioId;
        this.criadoEm = criadoEm;
    }

    public static MovimentacaoEstoque registrarManual(Peca peca, TipoMovimentacao tipo, Integer quantidade,
                                                      Long usuarioId) {
        return new MovimentacaoEstoque(peca.getId(), tipo, quantidade, Origem.MANUAL, null, null, usuarioId,
                LocalDateTime.now());
    }

    public static MovimentacaoEstoque registrarAutomatica(Peca peca, Integer quantidade, Long ordemServicoId,
                                                          Long orcamentoId) {
        return new MovimentacaoEstoque(peca.getId(), TipoMovimentacao.SAIDA, quantidade, Origem.BAIXA_OS,
                ordemServicoId, orcamentoId, null, LocalDateTime.now());
    }

    public Long getPecaId() {
        return pecaId;
    }

    public TipoMovimentacao getTipo() {
        return tipo;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public Origem getOrigem() {
        return origem;
    }

    public Long getOrdemServicoId() {
        return ordemServicoId;
    }

    public Long getOrcamentoId() {
        return orcamentoId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }
}
