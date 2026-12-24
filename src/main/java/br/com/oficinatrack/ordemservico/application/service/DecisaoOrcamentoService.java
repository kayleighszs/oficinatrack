package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.DecidirOrcamentoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.DecisaoOrcamento;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.application.port.out.ClienteVeiculoPort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort.ConsumoPeca;
import br.com.oficinatrack.ordemservico.application.port.out.NotificacaoClientePort;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.domain.Orcamento;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.ordemservico.domain.StatusOrcamento;
import br.com.oficinatrack.shared.exception.ConflitoException;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DecisaoOrcamentoService implements DecidirOrcamentoUseCase {
    private final OrdemServicoRepositoryPort ordens;
    private final EstoquePort estoquePort;
    private final ClienteVeiculoPort clienteVeiculoPort;
    private final NotificacaoClientePort notificacao;

    public DecisaoOrcamentoService(OrdemServicoRepositoryPort ordens, EstoquePort estoquePort,
                                   ClienteVeiculoPort clienteVeiculoPort, NotificacaoClientePort notificacao) {
        this.ordens = ordens;
        this.estoquePort = estoquePort;
        this.clienteVeiculoPort = clienteVeiculoPort;
        this.notificacao = notificacao;
    }

    /** A ordem fica bloqueada até o fim da transação: decisões simultâneas são serializadas e baixam uma vez só. */
    @Override
    @Transactional
    public OrdemServicoResult decidir(String numeroOs, Long orcamentoId, DecisaoOrcamento decisao, String motivo) {
        OrdemServico os = ordens.buscarPorNumeroParaAtualizacao(numeroOs)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento não encontrado."));
        Orcamento orcamento = os.localizarOrcamentoApresentado(orcamentoId);
        StatusOrcamento resultado = decisao == DecisaoOrcamento.APROVADO
                ? StatusOrcamento.APROVADO : StatusOrcamento.RECUSADO;
        if (orcamento.getStatus() == resultado) return OrdemServicoResult.de(os);
        if (orcamento.getStatus() != StatusOrcamento.ENVIADO)
            throw new ConflitoException("Orçamento já recebeu uma decisão diferente.");
        if (decisao == DecisaoOrcamento.APROVADO) aprovar(os, orcamento);
        else os.recusarOrcamento(orcamento, motivo);
        return OrdemServicoResult.de(ordens.salvar(os));
    }

    private void aprovar(OrdemServico os, Orcamento orcamento) {
        estoquePort.baixar(os.getId(), orcamento.getId(), consumos(os));
        os.aprovarOrcamento(orcamento);
        notificacao.enviar(os.getStatus(), "O orçamento da OS " + os.getNumeroOs()
                        + " foi aprovado. O serviço está em execução.",
                clienteVeiculoPort.buscarEmail(os.getClienteId()));
    }

    private static List<ConsumoPeca> consumos(OrdemServico os) {
        return os.getItensPeca().stream()
                .map(item -> new ConsumoPeca(item.getPecaId(), item.getQuantidade())).toList();
    }
}
