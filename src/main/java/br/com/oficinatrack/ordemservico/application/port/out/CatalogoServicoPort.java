package br.com.oficinatrack.ordemservico.application.port.out;

public interface CatalogoServicoPort {

    ItemOrcavel buscarServicoAtivo(Long servicoId);
}
