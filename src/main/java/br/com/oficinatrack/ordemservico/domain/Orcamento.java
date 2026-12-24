package br.com.oficinatrack.ordemservico.domain;

import br.com.oficinatrack.shared.exception.ConflitoException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Orcamento {
    private final Long id;
    private final Integer versao;
    private final BigDecimal total;
    private StatusOrcamento status;
    private final LocalDateTime criadoEm;
    private LocalDateTime enviadoEm;
    private LocalDateTime decididoEm;
    private String motivoRecusa;

    private Orcamento(Long id, Integer versao, BigDecimal total, StatusOrcamento status, LocalDateTime criadoEm,
                      LocalDateTime enviadoEm, LocalDateTime decididoEm, String motivoRecusa) {
        this.id = id;
        this.versao = versao;
        this.total = total;
        this.status = status;
        this.criadoEm = criadoEm;
        this.enviadoEm = enviadoEm;
        this.decididoEm = decididoEm;
        this.motivoRecusa = motivoRecusa;
    }

    static Orcamento calcular(Integer versao, BigDecimal total) {
        return new Orcamento(null, versao, total, StatusOrcamento.CALCULADO, LocalDateTime.now(), null, null, null);
    }

    /** Recria um orçamento já gravado, sem validar de novo. */
    public static Orcamento reconstituir(Long id, Integer versao, BigDecimal total, StatusOrcamento status,
                                         LocalDateTime criadoEm, LocalDateTime enviadoEm, LocalDateTime decididoEm,
                                         String motivoRecusa) {
        return new Orcamento(id, versao, total, status, criadoEm, enviadoEm, decididoEm, motivoRecusa);
    }

    void substituir() {
        if (status == StatusOrcamento.CALCULADO) status = StatusOrcamento.SUBSTITUIDO;
    }

    void cancelar() {
        if (status == StatusOrcamento.CALCULADO || status == StatusOrcamento.ENVIADO) status = StatusOrcamento.CANCELADO;
    }

    void enviar() {
        if (status != StatusOrcamento.CALCULADO) throw new ConflitoException("Orçamento não pode ser enviado.");
        status = StatusOrcamento.ENVIADO;
        enviadoEm = LocalDateTime.now();
    }

    public void aprovar() {
        exigirDecisaoPendente();
        status = StatusOrcamento.APROVADO;
        decididoEm = LocalDateTime.now();
    }

    public void recusar(String motivo) {
        exigirDecisaoPendente();
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Motivo da recusa é obrigatório.");
        status = StatusOrcamento.RECUSADO;
        motivoRecusa = motivo.trim();
        decididoEm = LocalDateTime.now();
    }

    /** Orçamento que o cliente já recebeu: enviado ou decidido. Calculados e substituídos ficam só na oficina. */
    public boolean apresentadoAoCliente() {
        return status != StatusOrcamento.CALCULADO && status != StatusOrcamento.SUBSTITUIDO;
    }

    boolean aguardandoOuDecidido() {
        return status == StatusOrcamento.ENVIADO || status == StatusOrcamento.APROVADO
                || status == StatusOrcamento.RECUSADO;
    }

    private void exigirDecisaoPendente() {
        if (status != StatusOrcamento.ENVIADO) throw new ConflitoException("Orçamento não está disponível para decisão.");
    }

    public Long getId() { return id; }
    public Integer getVersao() { return versao; }
    public BigDecimal getTotal() { return total; }
    public StatusOrcamento getStatus() { return status; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getEnviadoEm() { return enviadoEm; }
    public LocalDateTime getDecididoEm() { return decididoEm; }
    public String getMotivoRecusa() { return motivoRecusa; }
}
