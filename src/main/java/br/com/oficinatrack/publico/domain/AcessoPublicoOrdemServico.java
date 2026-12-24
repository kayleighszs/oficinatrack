package br.com.oficinatrack.publico.domain;

import java.time.LocalDateTime;

/** Credencial de consulta pública de uma ordem de serviço. Guarda só o hash do token, nunca o token. */
public class AcessoPublicoOrdemServico {
    private final Long id;
    private final Long ordemServicoId;
    private final String tokenHash;
    private final LocalDateTime criadoEm;
    private final LocalDateTime expiraEm;
    private LocalDateTime revogadoEm;

    private AcessoPublicoOrdemServico(Long id, Long ordemServicoId, String tokenHash, LocalDateTime criadoEm,
                                      LocalDateTime expiraEm, LocalDateTime revogadoEm) {
        this.id = id;
        this.ordemServicoId = ordemServicoId;
        this.tokenHash = tokenHash;
        this.criadoEm = criadoEm;
        this.expiraEm = expiraEm;
        this.revogadoEm = revogadoEm;
    }

    public static AcessoPublicoOrdemServico emitir(Long ordemServicoId, String tokenHash, LocalDateTime expiraEm) {
        return new AcessoPublicoOrdemServico(null, ordemServicoId, tokenHash, LocalDateTime.now(), expiraEm, null);
    }

    /** Recria um acesso já gravado. */
    public static AcessoPublicoOrdemServico reconstituir(Long id, Long ordemServicoId, String tokenHash,
                                                         LocalDateTime criadoEm, LocalDateTime expiraEm,
                                                         LocalDateTime revogadoEm) {
        return new AcessoPublicoOrdemServico(id, ordemServicoId, tokenHash, criadoEm, expiraEm, revogadoEm);
    }

    public void revogar() {
        if (revogadoEm == null) revogadoEm = LocalDateTime.now();
    }

    public boolean estaValido() {
        return revogadoEm == null && expiraEm.isAfter(LocalDateTime.now());
    }

    public Long getId() { return id; }
    public Long getOrdemServicoId() { return ordemServicoId; }
    public String getTokenHash() { return tokenHash; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getExpiraEm() { return expiraEm; }
    public LocalDateTime getRevogadoEm() { return revogadoEm; }
}
