package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.AberturaCompletaCommand;
import br.com.oficinatrack.ordemservico.application.port.in.AbrirOrdemServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.ItemSolicitado;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.application.port.out.CatalogoServicoPort;
import br.com.oficinatrack.ordemservico.application.port.out.ClienteVeiculoPort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.out.ItemOrcavel;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AberturaCompletaService implements AbrirOrdemServicoUseCase {
    private final OrdemServicoRepositoryPort ordens;
    private final ClienteVeiculoPort clienteVeiculoPort;
    private final CatalogoServicoPort catalogoServicoPort;
    private final EstoquePort estoquePort;

    public AberturaCompletaService(OrdemServicoRepositoryPort ordens, ClienteVeiculoPort clienteVeiculoPort,
                                   CatalogoServicoPort catalogoServicoPort, EstoquePort estoquePort) {
        this.ordens = ordens;
        this.clienteVeiculoPort = clienteVeiculoPort;
        this.catalogoServicoPort = catalogoServicoPort;
        this.estoquePort = estoquePort;
    }

    @Override
    @Transactional
    public OrdemServicoResult abrir(AberturaCompletaCommand command) {
        if (command.servicos().isEmpty() && command.pecas().isEmpty())
            throw new RegraDeNegocioException("Informe ao menos um serviço ou uma peça.");
        clienteVeiculoPort.validarVinculo(command.clienteId(), command.veiculoId());
        OrdemServico os = OrdemServico.abrir(command.clienteId(), command.veiculoId());
        os.iniciarDiagnostico();
        for (ItemSolicitado item : command.servicos()) {
            ItemOrcavel servico = catalogoServicoPort.buscarServicoAtivo(item.referenciaId());
            os.adicionarServico(servico.referenciaId(), servico.descricao(), servico.valorUnitario(), item.quantidade());
        }
        for (ItemSolicitado item : command.pecas()) {
            ItemOrcavel peca = estoquePort.buscarPecaDisponivel(item.referenciaId(), item.quantidade());
            os.adicionarPeca(peca.referenciaId(), peca.descricao(), peca.valorUnitario(), item.quantidade());
        }
        os.calcularOrcamento();
        return OrdemServicoResult.de(ordens.salvar(os));
    }
}
