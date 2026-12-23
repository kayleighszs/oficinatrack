package br.com.oficinatrack.publico.application;

import br.com.oficinatrack.ordemservico.api.dto.OrdemServicoResponse;
import br.com.oficinatrack.ordemservico.application.EmailService;
import br.com.oficinatrack.ordemservico.application.port.ClienteVeiculoPort;
import br.com.oficinatrack.ordemservico.application.port.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.EstoquePort.ConsumoPeca;
import br.com.oficinatrack.ordemservico.domain.*;
import br.com.oficinatrack.ordemservico.infra.OrdemServicoRepository;
import br.com.oficinatrack.publico.api.dto.ConsultaPublicaResponse.*;
import br.com.oficinatrack.publico.api.dto.DecisaoOrcamentoRequest;
import br.com.oficinatrack.shared.exception.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class ConsultaPublicaService {
    private final AcessoPublicoService acessoService;
    private final OrdemServicoRepository ordemRepository;
    private final EstoquePort estoquePort;
    private final ClienteVeiculoPort clienteVeiculoPort;
    private final EmailService emailService;

    public ConsultaPublicaService(AcessoPublicoService acessoService, OrdemServicoRepository ordemRepository,
                                  EstoquePort estoquePort, ClienteVeiculoPort clienteVeiculoPort,
                                  EmailService emailService) {
        this.acessoService = acessoService;
        this.ordemRepository = ordemRepository;
        this.estoquePort = estoquePort;
        this.clienteVeiculoPort = clienteVeiculoPort;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public Status consultarStatus(String authorization, String numeroOs) {
        OrdemServico os = acessoService.validar(authorization, numeroOs).getOrdemServico();
        Long orcamentoAtual = os.getOrcamentos().stream()
                .filter(o -> o.getStatus() == StatusOrcamento.ENVIADO || o.getStatus() == StatusOrcamento.APROVADO
                        || o.getStatus() == StatusOrcamento.RECUSADO)
                .reduce((a, b) -> b).map(Orcamento::getId).orElse(null);
        return new Status(os.getNumeroOs(), os.getStatus(), orcamentoAtual);
    }

    @Transactional(readOnly = true)
    public OrcamentoPublico consultarOrcamento(String authorization, String numeroOs, Long orcamentoId) {
        OrdemServico os = acessoService.validar(authorization, numeroOs).getOrdemServico();
        Orcamento orcamento = localizarPublico(os, orcamentoId);
        return respostaOrcamento(os, orcamento);
    }

    @Transactional
    public OrdemServicoResponse decidir(String authorization, String numeroOs, Long orcamentoId,
                                        DecisaoOrcamentoRequest request) {
        acessoService.validar(authorization, numeroOs);
        return registrarDecisao(numeroOs, orcamentoId, request);
    }

    /** Não valida credencial: quem chama já autenticou (token do cliente ou chave do webhook). */
    @Transactional
    public OrdemServicoResponse registrarDecisao(String numeroOs, Long orcamentoId, DecisaoOrcamentoRequest request) {
        OrdemServico os = ordemRepository.findByNumeroOsParaAtualizacao(numeroOs)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento não encontrado."));
        Orcamento orcamento = localizarPublico(os, orcamentoId);

        if (request.decisao() == DecisaoOrcamentoRequest.Decisao.APROVADO) {
            if (orcamento.getStatus() == StatusOrcamento.APROVADO) return OrdemServicoResponse.de(os);
            if (orcamento.getStatus() != StatusOrcamento.ENVIADO)
                throw new ConflitoException("Orçamento já recebeu uma decisão diferente.");
            estoquePort.baixar(os.getId(), orcamento.getId(), os.getItensPeca().stream()
                    .map(item -> new ConsumoPeca(item.getPecaId(), item.getQuantidade())).toList());
            os.aprovarOrcamento(orcamento);
            emailService.enviar(os.getStatus(), "O orçamento da OS " + os.getNumeroOs()
                    + " foi aprovado. O serviço está em execução.",
                    clienteVeiculoPort.buscarEmail(os.getClienteId()));
        } else {
            if (orcamento.getStatus() == StatusOrcamento.RECUSADO) return OrdemServicoResponse.de(os);
            if (orcamento.getStatus() != StatusOrcamento.ENVIADO)
                throw new ConflitoException("Orçamento já recebeu uma decisão diferente.");
            os.recusarOrcamento(orcamento, request.motivo());
        }
        ordemRepository.flush();
        return OrdemServicoResponse.de(os);
    }

    private Orcamento localizarPublico(OrdemServico os, Long id) {
        Orcamento orcamento = os.getOrcamentos().stream().filter(o -> Objects.equals(o.getId(), id)).findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Orçamento não encontrado."));
        if (orcamento.getStatus() == StatusOrcamento.CALCULADO || orcamento.getStatus() == StatusOrcamento.SUBSTITUIDO)
            throw new RecursoNaoEncontradoException("Orçamento não encontrado.");
        return orcamento;
    }

    private OrcamentoPublico respostaOrcamento(OrdemServico os, Orcamento orcamento) {
        List<Item> servicos = os.getItensServico().stream().map(i ->
                new Item(i.getDescricao(), i.getValorUnitario(), i.getQuantidade(), i.subtotal())).toList();
        List<Item> pecas = os.getItensPeca().stream().map(i ->
                new Item(i.getDescricao(), i.getValorUnitario(), i.getQuantidade(), i.subtotal())).toList();
        return new OrcamentoPublico(orcamento.getId(), orcamento.getVersao(), orcamento.getTotal(),
                orcamento.getStatus(), servicos, pecas);
    }
}
