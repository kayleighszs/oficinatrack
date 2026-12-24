package br.com.oficinatrack.publico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.ConsultarAtendimentoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.DecidirOrcamentoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.DecisaoOrcamento;
import br.com.oficinatrack.ordemservico.application.port.in.OrcamentoPublicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.StatusAtendimentoResult;
import br.com.oficinatrack.publico.application.port.in.ConsultaPublicaUseCase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaPublicaService implements ConsultaPublicaUseCase {
    private final AcessoPublicoService acessoService;
    private final ConsultarAtendimentoUseCase atendimento;
    private final DecidirOrcamentoUseCase decidirOrcamento;

    public ConsultaPublicaService(AcessoPublicoService acessoService, ConsultarAtendimentoUseCase atendimento,
                                  DecidirOrcamentoUseCase decidirOrcamento) {
        this.acessoService = acessoService;
        this.atendimento = atendimento;
        this.decidirOrcamento = decidirOrcamento;
    }

    @Override
    @Transactional(readOnly = true)
    public StatusAtendimentoResult consultarStatus(String authorization, String numeroOs) {
        acessoService.validar(authorization, numeroOs);
        return atendimento.consultarStatus(numeroOs);
    }

    @Override
    @Transactional(readOnly = true)
    public OrcamentoPublicoResult consultarOrcamento(String authorization, String numeroOs, Long orcamentoId) {
        acessoService.validar(authorization, numeroOs);
        return atendimento.consultarOrcamento(numeroOs, orcamentoId);
    }

    @Override
    @Transactional
    public OrdemServicoResult decidir(String authorization, String numeroOs, Long orcamentoId,
                                      DecisaoOrcamento decisao, String motivo) {
        acessoService.validar(authorization, numeroOs);
        return registrarDecisao(numeroOs, orcamentoId, decisao, motivo);
    }

    @Override
    @Transactional
    public OrdemServicoResult registrarDecisao(String numeroOs, Long orcamentoId, DecisaoOrcamento decisao,
                                               String motivo) {
        return decidirOrcamento.decidir(numeroOs, orcamentoId, decisao, motivo);
    }
}
