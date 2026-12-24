package br.com.oficinatrack.ordemservico.domain;

import java.time.LocalDateTime;

public class HistoricoStatusOrdemServico {
    private final Long id;
    private final StatusOrdemServico statusAnterior;
    private final StatusOrdemServico statusNovo;
    private final LocalDateTime alteradoEm;

    private HistoricoStatusOrdemServico(Long id, StatusOrdemServico statusAnterior, StatusOrdemServico statusNovo,
                                        LocalDateTime alteradoEm) {
        this.id = id;
        this.statusAnterior = statusAnterior;
        this.statusNovo = statusNovo;
        this.alteradoEm = alteradoEm;
    }

    static HistoricoStatusOrdemServico registrar(StatusOrdemServico anterior, StatusOrdemServico novo) {
        return new HistoricoStatusOrdemServico(null, anterior, novo, LocalDateTime.now());
    }

    /** Recria uma entrada já gravada. */
    public static HistoricoStatusOrdemServico reconstituir(Long id, StatusOrdemServico statusAnterior,
                                                           StatusOrdemServico statusNovo, LocalDateTime alteradoEm) {
        return new HistoricoStatusOrdemServico(id, statusAnterior, statusNovo, alteradoEm);
    }

    public Long getId() { return id; }
    public StatusOrdemServico getStatusAnterior() { return statusAnterior; }
    public StatusOrdemServico getStatusNovo() { return statusNovo; }
    public LocalDateTime getAlteradoEm() { return alteradoEm; }
}
