package br.com.oficinatrack.ordemservico.application;

import br.com.oficinatrack.ordemservico.api.dto.*;
import br.com.oficinatrack.ordemservico.application.port.*;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.ordemservico.infra.OrdemServicoRepository;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Abre a OS numa chamada só: vínculo cliente-veículo, itens e orçamento calculado, na mesma transação. */
@Service
public class AbrirOrdemServicoUseCase {
    private final OrdemServicoRepository ordemRepository;
    private final ClienteVeiculoPort clienteVeiculoPort;
    private final CatalogoServicoPort catalogoServicoPort;
    private final EstoquePort estoquePort;

    public AbrirOrdemServicoUseCase(OrdemServicoRepository ordemRepository, ClienteVeiculoPort clienteVeiculoPort,
                                    CatalogoServicoPort catalogoServicoPort, EstoquePort estoquePort) {
        this.ordemRepository = ordemRepository;
        this.clienteVeiculoPort = clienteVeiculoPort;
        this.catalogoServicoPort = catalogoServicoPort;
        this.estoquePort = estoquePort;
    }

    @Transactional
    public OrdemServicoResponse executar(AberturaCompletaRequest request) {
        if (request.servicos().isEmpty() && request.pecas().isEmpty())
            throw new RegraDeNegocioException("Informe ao menos um serviço ou uma peça.");

        clienteVeiculoPort.validarVinculo(request.clienteId(), request.veiculoId());
        OrdemServico os = OrdemServico.abrir(request.clienteId(), request.veiculoId());
        os.iniciarDiagnostico();
        for (AdicionarItemRequest item : request.servicos()) {
            ItemOrcavel servico = catalogoServicoPort.buscarServicoAtivo(item.referenciaId());
            os.adicionarServico(servico.referenciaId(), servico.descricao(), servico.valorUnitario(), item.quantidade());
        }
        for (AdicionarItemRequest item : request.pecas()) {
            ItemOrcavel peca = estoquePort.buscarPecaDisponivel(item.referenciaId(), item.quantidade());
            os.adicionarPeca(peca.referenciaId(), peca.descricao(), peca.valorUnitario(), item.quantidade());
        }
        os.calcularOrcamento();

        return OrdemServicoResponse.de(ordemRepository.saveAndFlush(os));
    }
}
