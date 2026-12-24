package br.com.oficinatrack.ordemservico.application.port.in;

/** Consultas do cliente sobre a própria ordem. Quem chama já validou a credencial pública. */
public interface ConsultarAtendimentoUseCase {
    StatusAtendimentoResult consultarStatus(String numeroOs);

    OrcamentoPublicoResult consultarOrcamento(String numeroOs, Long orcamentoId);
}
