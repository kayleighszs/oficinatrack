package br.com.oficinatrack.ordemservico.application.port.in;

/** Abre a OS numa chamada só: vínculo cliente-veículo, itens e orçamento calculado, na mesma transação. */
public interface AbrirOrdemServicoUseCase {
    OrdemServicoResult abrir(AberturaCompletaCommand command);
}
