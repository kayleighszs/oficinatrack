package br.com.oficinatrack.publico.application.port.in;

public interface GerenciarAcessosPublicosUseCase {
    /** Emite um token novo para a ordem e revoga os que ainda estavam ativos. */
    AcessoPublicoResult emitir(Long ordemServicoId);

    /** Revogar de novo um acesso já revogado não muda nada. */
    void revogar(Long ordemServicoId, Long acessoId);
}
