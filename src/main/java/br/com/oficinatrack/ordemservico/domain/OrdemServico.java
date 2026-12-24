package br.com.oficinatrack.ordemservico.domain;

import br.com.oficinatrack.shared.exception.ConflitoException;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class OrdemServico {
    private static final Set<StatusOrdemServico> CANCELAVEIS = EnumSet.of(StatusOrdemServico.RECEBIDA,
            StatusOrdemServico.DIAGNOSTICO, StatusOrdemServico.AGUARDANDO_APROVACAO,
            StatusOrdemServico.ORCAMENTO_RECUSADO);

    private Long id;
    private Long versao;
    private String numeroOs;
    private Long clienteId;
    private Long veiculoId;
    private StatusOrdemServico status;
    private String motivoCancelamento;
    private LocalDateTime canceladoEm;
    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;
    private final List<ItemServicoOrdem> itensServico = new ArrayList<>();
    private final List<ItemPecaOrdem> itensPeca = new ArrayList<>();
    private final List<Orcamento> orcamentos = new ArrayList<>();
    private final List<HistoricoStatusOrdemServico> historico = new ArrayList<>();

    private OrdemServico() {}

    public static OrdemServico abrir(Long clienteId, Long veiculoId) {
        OrdemServico os = new OrdemServico();
        os.numeroOs = "OS-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        os.clienteId = clienteId;
        os.veiculoId = veiculoId;
        os.status = StatusOrdemServico.RECEBIDA;
        os.registrarHistorico(null, os.status);
        return os;
    }

    /** Recria uma ordem já gravada, com versão e filhos, sem validar de novo. */
    public static OrdemServico reconstituir(Long id, Long versao, String numeroOs, Long clienteId, Long veiculoId,
                                            StatusOrdemServico status, String motivoCancelamento,
                                            LocalDateTime canceladoEm, LocalDateTime criadoEm,
                                            LocalDateTime atualizadoEm, List<ItemServicoOrdem> itensServico,
                                            List<ItemPecaOrdem> itensPeca, List<Orcamento> orcamentos,
                                            List<HistoricoStatusOrdemServico> historico) {
        OrdemServico os = new OrdemServico();
        os.id = id;
        os.versao = versao;
        os.numeroOs = numeroOs;
        os.clienteId = clienteId;
        os.veiculoId = veiculoId;
        os.status = status;
        os.motivoCancelamento = motivoCancelamento;
        os.canceladoEm = canceladoEm;
        os.criadoEm = criadoEm;
        os.atualizadoEm = atualizadoEm;
        os.itensServico.addAll(itensServico);
        os.itensPeca.addAll(itensPeca);
        os.orcamentos.addAll(orcamentos);
        os.historico.addAll(historico);
        return os;
    }

    public void iniciarDiagnostico() { transicionar(StatusOrdemServico.RECEBIDA, StatusOrdemServico.DIAGNOSTICO); }

    public void adicionarServico(Long id, String descricao, BigDecimal valor, Integer quantidade) {
        exigirDiagnostico();
        if (itensServico.stream().anyMatch(item -> item.getServicoId().equals(id)))
            throw new ConflitoException("Serviço já incluído na ordem.");
        validarQuantidade(quantidade);
        invalidarOrcamentoCalculado();
        itensServico.add(ItemServicoOrdem.novo(id, descricao, valor, quantidade));
        marcarAtualizada();
    }

    public void adicionarPeca(Long id, String descricao, BigDecimal valor, Integer quantidade) {
        exigirDiagnostico();
        if (itensPeca.stream().anyMatch(item -> item.getPecaId().equals(id)))
            throw new ConflitoException("Peça já incluída na ordem.");
        validarQuantidade(quantidade);
        invalidarOrcamentoCalculado();
        itensPeca.add(ItemPecaOrdem.novo(id, descricao, valor, quantidade));
        marcarAtualizada();
    }

    public Orcamento calcularOrcamento() {
        exigirDiagnostico();
        if (itensServico.isEmpty() && itensPeca.isEmpty())
            throw new ConflitoException("Inclua ao menos um item antes de calcular o orçamento.");
        invalidarOrcamentoCalculado();
        BigDecimal total = itensServico.stream().map(ItemServicoOrdem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add)
                .add(itensPeca.stream().map(ItemPecaOrdem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add))
                .setScale(2, RoundingMode.HALF_UP);
        Orcamento orcamento = Orcamento.calcular(orcamentos.size() + 1, total);
        orcamentos.add(orcamento);
        marcarAtualizada();
        return orcamento;
    }

    public void enviarOrcamento(Long orcamentoId) {
        exigirDiagnostico();
        Orcamento atual = localizarOrcamento(orcamentoId);
        if (orcamentos.get(orcamentos.size() - 1) != atual)
            throw new ConflitoException("Somente o orçamento atual pode ser enviado.");
        atual.enviar();
        alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
    }

    public void aprovarOrcamento(Orcamento orcamento) {
        exigirStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        orcamento.aprovar();
        alterarStatus(StatusOrdemServico.EXECUCAO);
    }

    public void recusarOrcamento(Orcamento orcamento, String motivo) {
        exigirStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        orcamento.recusar(motivo);
        alterarStatus(StatusOrdemServico.ORCAMENTO_RECUSADO);
    }

    public void finalizarExecucao() { transicionar(StatusOrdemServico.EXECUCAO, StatusOrdemServico.FINALIZADA); }

    public void confirmarEntrega() { transicionar(StatusOrdemServico.FINALIZADA, StatusOrdemServico.ENTREGUE); }

    // só antes da aprovação: depois dela já houve baixa de estoque, que não é estornada
    public void cancelar(String motivo) {
        if (status == StatusOrdemServico.CANCELADA) return;
        if (!CANCELAVEIS.contains(status))
            throw new ConflitoException("Operação incompatível com o status " + status + ".");
        if (motivo == null || motivo.isBlank())
            throw new RegraDeNegocioException("Motivo do cancelamento é obrigatório.");
        orcamentos.forEach(Orcamento::cancelar);
        motivoCancelamento = motivo.trim();
        canceladoEm = LocalDateTime.now();
        alterarStatus(StatusOrdemServico.CANCELADA);
    }

    public Orcamento localizarOrcamento(Long id) {
        return orcamentos.stream().filter(o -> Objects.equals(o.getId(), id)).findFirst()
                .orElseThrow(() -> new ConflitoException("Orçamento não pertence à ordem de serviço."));
    }

    /** Orçamento que o cliente pode ver pelo acesso público; os que ele nunca recebeu não existem para ele. */
    public Orcamento localizarOrcamentoApresentado(Long id) {
        return orcamentos.stream().filter(o -> Objects.equals(o.getId(), id)).findFirst()
                .filter(Orcamento::apresentadoAoCliente)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Orçamento não encontrado."));
    }

    /** Último orçamento enviado ao cliente que segue aguardando ou já foi decidido. */
    public Optional<Orcamento> orcamentoAtualDoCliente() {
        return orcamentos.stream().filter(Orcamento::aguardandoOuDecidido).reduce((anterior, seguinte) -> seguinte);
    }

    private void transicionar(StatusOrdemServico origem, StatusOrdemServico destino) {
        exigirStatus(origem);
        alterarStatus(destino);
    }

    private void alterarStatus(StatusOrdemServico destino) {
        StatusOrdemServico anterior = status;
        status = destino;
        registrarHistorico(anterior, destino);
        marcarAtualizada();
    }

    private void registrarHistorico(StatusOrdemServico anterior, StatusOrdemServico novo) {
        historico.add(HistoricoStatusOrdemServico.registrar(anterior, novo));
    }

    private void marcarAtualizada() { atualizadoEm = LocalDateTime.now(); }

    private void exigirDiagnostico() { exigirStatus(StatusOrdemServico.DIAGNOSTICO); }

    private void exigirStatus(StatusOrdemServico esperado) {
        if (status != esperado) throw new ConflitoException("Operação incompatível com o status " + status + ".");
    }

    private void validarQuantidade(Integer quantidade) {
        if (quantidade == null || quantidade <= 0) throw new IllegalArgumentException("Quantidade deve ser maior que zero.");
    }

    private void invalidarOrcamentoCalculado() {
        orcamentos.stream().filter(o -> o.getStatus() == StatusOrcamento.CALCULADO).forEach(Orcamento::substituir);
    }

    public Long getId() { return id; }
    public Long getVersao() { return versao; }
    public String getNumeroOs() { return numeroOs; }
    public Long getClienteId() { return clienteId; }
    public Long getVeiculoId() { return veiculoId; }
    public StatusOrdemServico getStatus() { return status; }
    public String getMotivoCancelamento() { return motivoCancelamento; }
    public LocalDateTime getCanceladoEm() { return canceladoEm; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
    public List<ItemServicoOrdem> getItensServico() { return List.copyOf(itensServico); }
    public List<ItemPecaOrdem> getItensPeca() { return List.copyOf(itensPeca); }
    public List<Orcamento> getOrcamentos() { return List.copyOf(orcamentos); }
    public List<HistoricoStatusOrdemServico> getHistorico() { return List.copyOf(historico); }
}
