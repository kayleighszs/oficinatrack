package br.com.oficinatrack.ordemservico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.ConsultarOrdensServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.CriarOrdemServicoCommand;
import br.com.oficinatrack.ordemservico.application.port.in.FiltroOrdensServico;
import br.com.oficinatrack.ordemservico.application.port.in.GerenciarOrdensServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.ItemSolicitado;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResult;
import br.com.oficinatrack.ordemservico.application.port.in.OrdemServicoResumoResult;
import br.com.oficinatrack.ordemservico.application.port.out.CatalogoServicoPort;
import br.com.oficinatrack.ordemservico.application.port.out.ClienteVeiculoPort;
import br.com.oficinatrack.ordemservico.application.port.out.EstoquePort;
import br.com.oficinatrack.ordemservico.application.port.out.ItemOrcavel;
import br.com.oficinatrack.ordemservico.application.port.out.NotificacaoClientePort;
import br.com.oficinatrack.ordemservico.application.port.out.OrdemServicoRepositoryPort;
import br.com.oficinatrack.ordemservico.application.port.out.ResumoOrdemServico;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Consumer;

@Service
public class OrdemServicoService implements GerenciarOrdensServicoUseCase, ConsultarOrdensServicoUseCase {
    private static final String NAO_ENCONTRADA = "Ordem de serviço não encontrada.";

    private final OrdemServicoRepositoryPort ordens;
    private final ClienteVeiculoPort clienteVeiculoPort;
    private final CatalogoServicoPort catalogoServicoPort;
    private final EstoquePort estoquePort;
    private final NotificacaoClientePort notificacao;

    public OrdemServicoService(OrdemServicoRepositoryPort ordens, ClienteVeiculoPort clienteVeiculoPort,
                               CatalogoServicoPort catalogoServicoPort, EstoquePort estoquePort,
                               NotificacaoClientePort notificacao) {
        this.ordens = ordens;
        this.clienteVeiculoPort = clienteVeiculoPort;
        this.catalogoServicoPort = catalogoServicoPort;
        this.estoquePort = estoquePort;
        this.notificacao = notificacao;
    }

    @Override
    @Transactional
    public OrdemServicoResult criar(CriarOrdemServicoCommand command) {
        clienteVeiculoPort.validarVinculo(command.clienteId(), command.veiculoId());
        return OrdemServicoResult.de(ordens.salvar(OrdemServico.abrir(command.clienteId(), command.veiculoId())));
    }

    @Override
    @Transactional
    public OrdemServicoResult iniciarDiagnostico(Long id) {
        return alterar(buscar(id), OrdemServico::iniciarDiagnostico);
    }

    @Override
    @Transactional
    public OrdemServicoResult adicionarServico(Long id, ItemSolicitado item) {
        OrdemServico os = buscar(id);
        ItemOrcavel servico = catalogoServicoPort.buscarServicoAtivo(item.referenciaId());
        return alterar(os, ordem -> ordem.adicionarServico(servico.referenciaId(), servico.descricao(),
                servico.valorUnitario(), item.quantidade()));
    }

    @Override
    @Transactional
    public OrdemServicoResult adicionarPeca(Long id, ItemSolicitado item) {
        OrdemServico os = buscar(id);
        ItemOrcavel peca = estoquePort.buscarPecaDisponivel(item.referenciaId(), item.quantidade());
        return alterar(os, ordem -> ordem.adicionarPeca(peca.referenciaId(), peca.descricao(),
                peca.valorUnitario(), item.quantidade()));
    }

    @Override
    @Transactional
    public OrdemServicoResult calcularOrcamento(Long id) {
        return alterar(buscar(id), OrdemServico::calcularOrcamento);
    }

    @Override
    @Transactional
    public OrdemServicoResult enviarOrcamento(Long id, Long orcamentoId) {
        OrdemServico os = buscar(id);
        os.enviarOrcamento(orcamentoId);
        notificacao.enviar(os.getStatus(), "O orçamento da OS " + os.getNumeroOs() + " está pronto. Total: R$ "
                        + os.localizarOrcamento(orcamentoId).getTotal() + ". Aguardamos a sua aprovação.",
                clienteVeiculoPort.buscarEmail(os.getClienteId()));
        return gravar(os);
    }

    @Override
    @Transactional
    public OrdemServicoResult finalizar(Long id) {
        OrdemServico os = buscar(id);
        os.finalizarExecucao();
        notificacao.enviar(os.getStatus(), "O serviço da OS " + os.getNumeroOs()
                        + " foi finalizado. O veículo está pronto para retirada.",
                clienteVeiculoPort.buscarEmail(os.getClienteId()));
        return gravar(os);
    }

    @Override
    @Transactional
    public OrdemServicoResult entregar(Long id) {
        return alterar(buscar(id), OrdemServico::confirmarEntrega);
    }

    @Override
    @Transactional
    public OrdemServicoResult cancelar(Long id, String motivo) {
        OrdemServico os = ordens.buscarParaAtualizacao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(NAO_ENCONTRADA));
        return alterar(os, ordem -> ordem.cancelar(motivo));
    }

    @Override
    @Transactional(readOnly = true)
    public OrdemServicoResult detalhar(Long id) { return OrdemServicoResult.de(buscar(id)); }

    @Override
    @Transactional(readOnly = true)
    public Page<OrdemServicoResumoResult> listar(FiltroOrdensServico filtro, Pageable pageable) {
        Pageable semSort = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return ordens.listar(filtro, semSort).map(OrdemServicoService::resumo);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> localizarIdPorNumero(String numeroOs) { return ordens.buscarIdPorNumero(numeroOs); }

    private OrdemServico buscar(Long id) {
        return ordens.buscarPorId(id).orElseThrow(() -> new RecursoNaoEncontradoException(NAO_ENCONTRADA));
    }

    private OrdemServicoResult alterar(OrdemServico os, Consumer<OrdemServico> operacao) {
        operacao.accept(os);
        return gravar(os);
    }

    // grava antes de montar a resposta, para itens, orçamentos e histórico novos já virem com id
    private OrdemServicoResult gravar(OrdemServico os) {
        return OrdemServicoResult.de(ordens.salvar(os));
    }

    private static OrdemServicoResumoResult resumo(ResumoOrdemServico r) {
        return new OrdemServicoResumoResult(r.id(), r.numeroOs(), r.clienteId(), r.veiculoId(), r.status(),
                r.totalAtual(), r.criadoEm(), r.atualizadoEm());
    }
}
