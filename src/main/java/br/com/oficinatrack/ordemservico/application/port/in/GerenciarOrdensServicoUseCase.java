package br.com.oficinatrack.ordemservico.application.port.in;

public interface GerenciarOrdensServicoUseCase {
    OrdemServicoResult criar(CriarOrdemServicoCommand command);

    OrdemServicoResult iniciarDiagnostico(Long id);

    OrdemServicoResult adicionarServico(Long id, ItemSolicitado item);

    OrdemServicoResult adicionarPeca(Long id, ItemSolicitado item);

    OrdemServicoResult calcularOrcamento(Long id);

    OrdemServicoResult enviarOrcamento(Long id, Long orcamentoId);

    OrdemServicoResult finalizar(Long id);

    OrdemServicoResult entregar(Long id);

    OrdemServicoResult cancelar(Long id, String motivo);
}
