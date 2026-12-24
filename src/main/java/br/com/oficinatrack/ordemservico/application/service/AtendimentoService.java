package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.ConsultarAtendimentoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.OrcamentoPublicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.OrcamentoPublicoResult.ItemPublico;
import br.com.oficinatrack.ordemservico.application.port.in.StatusAtendimentoResult;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.domain.Orcamento;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AtendimentoService implements ConsultarAtendimentoUseCase {
    private final OrdemServicoRepositoryPort ordens;

    public AtendimentoService(OrdemServicoRepositoryPort ordens) { this.ordens = ordens; }

    @Override
    @Transactional(readOnly = true)
    public StatusAtendimentoResult consultarStatus(String numeroOs) {
        OrdemServico os = buscar(numeroOs);
        Long orcamentoAtual = os.orcamentoAtualDoCliente().map(Orcamento::getId).orElse(null);
        return new StatusAtendimentoResult(os.getNumeroOs(), os.getStatus(), orcamentoAtual);
    }

    @Override
    @Transactional(readOnly = true)
    public OrcamentoPublicoResult consultarOrcamento(String numeroOs, Long orcamentoId) {
        OrdemServico os = buscar(numeroOs);
        Orcamento orcamento = os.localizarOrcamentoApresentado(orcamentoId);
        List<ItemPublico> servicos = os.getItensServico().stream().map(i -> new ItemPublico(i.getDescricao(),
                i.getValorUnitario(), i.getQuantidade(), i.subtotal())).toList();
        List<ItemPublico> pecas = os.getItensPeca().stream().map(i -> new ItemPublico(i.getDescricao(),
                i.getValorUnitario(), i.getQuantidade(), i.subtotal())).toList();
        return new OrcamentoPublicoResult(orcamento.getId(), orcamento.getVersao(), orcamento.getTotal(),
                orcamento.getStatus(), servicos, pecas);
    }

    private OrdemServico buscar(String numeroOs) {
        return ordens.buscarPorNumero(numeroOs)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento não encontrado."));
    }
}
