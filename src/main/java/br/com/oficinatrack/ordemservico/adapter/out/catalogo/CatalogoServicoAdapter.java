package br.com.oficinatrack.ordemservico.adapter.out.catalogo;

import br.com.oficinatrack.catalogoservicos.application.port.in.ConsultarServicosUseCase;
import br.com.oficinatrack.ordemservico.application.port.out.CatalogoServicoPort;
import br.com.oficinatrack.ordemservico.application.port.out.ItemOrcavel;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.springframework.stereotype.Component;

@Component
class CatalogoServicoAdapter implements CatalogoServicoPort {
    private final ConsultarServicosUseCase consultarServicos;

    CatalogoServicoAdapter(ConsultarServicosUseCase consultarServicos) { this.consultarServicos = consultarServicos; }

    @Override
    public ItemOrcavel buscarServicoAtivo(Long servicoId) {
        return consultarServicos.buscarAtivo(servicoId)
                .map(s -> new ItemOrcavel(s.id(), s.nome(), s.valor()))
                .orElseThrow(() -> new RegraDeNegocioException("Serviço inexistente ou inativo."));
    }
}
