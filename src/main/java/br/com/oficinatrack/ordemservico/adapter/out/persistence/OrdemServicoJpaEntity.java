package br.com.oficinatrack.ordemservico.adapter.out.persistence;

import br.com.oficinatrack.ordemservico.application.port.out.ResumoOrdemServico;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Entity(name = "OrdemServico")
@Table(name = "ordens_servico")
class OrdemServicoJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_os", nullable = false, unique = true, length = 24)
    private String numeroOs;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Column(name = "veiculo_id", nullable = false)
    private Long veiculoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusOrdemServico status;

    @Column(name = "motivo_cancelamento", length = 500)
    private String motivoCancelamento;

    @Column(name = "cancelado_em")
    private LocalDateTime canceladoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @Version
    private Long versaoRegistro;

    @OneToMany(mappedBy = "ordemServico", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemServicoOrdemJpaEntity> itensServico = new ArrayList<>();

    @OneToMany(mappedBy = "ordemServico", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPecaOrdemJpaEntity> itensPeca = new ArrayList<>();

    @OneToMany(mappedBy = "ordemServico", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("versao ASC")
    private List<OrcamentoJpaEntity> orcamentos = new ArrayList<>();

    @OneToMany(mappedBy = "ordemServico", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("alteradoEm ASC, id ASC")
    private List<HistoricoStatusOrdemServicoJpaEntity> historico = new ArrayList<>();

    protected OrdemServicoJpaEntity() {}

    static OrdemServicoJpaEntity nova(OrdemServico os) {
        OrdemServicoJpaEntity entidade = new OrdemServicoJpaEntity();
        entidade.numeroOs = os.getNumeroOs();
        entidade.clienteId = os.getClienteId();
        entidade.veiculoId = os.getVeiculoId();
        return entidade;
    }

    @PrePersist
    void aoCriar() {
        LocalDateTime agora = LocalDateTime.now();
        criadoEm = agora;
        atualizadoEm = agora;
    }

    @PreUpdate
    void aoAtualizar() { atualizadoEm = LocalDateTime.now(); }

    /**
     * Aplica o estado do domínio nesta entidade gerenciada. Os filhos são sincronizados por id, na mesma coleção:
     * os existentes ficam com o mesmo id, os novos entram no fim e só o que mudou vira UPDATE.
     */
    void atualizar(OrdemServico os) {
        status = os.getStatus();
        motivoCancelamento = os.getMotivoCancelamento();
        canceladoEm = os.getCanceladoEm();
        atualizadoEm = os.getAtualizadoEm();
        sincronizar(itensServico, os.getItensServico(), d -> d.getId(), ItemServicoOrdemJpaEntity::getId,
                d -> new ItemServicoOrdemJpaEntity(this, d), (e, d) -> { });
        sincronizar(itensPeca, os.getItensPeca(), d -> d.getId(), ItemPecaOrdemJpaEntity::getId,
                d -> new ItemPecaOrdemJpaEntity(this, d), (e, d) -> { });
        sincronizar(orcamentos, os.getOrcamentos(), d -> d.getId(), OrcamentoJpaEntity::getId,
                d -> new OrcamentoJpaEntity(this, d), OrcamentoJpaEntity::atualizar);
        sincronizar(historico, os.getHistorico(), d -> d.getId(), HistoricoStatusOrdemServicoJpaEntity::getId,
                d -> new HistoricoStatusOrdemServicoJpaEntity(this, d), (e, d) -> { });
    }

    private static <D, E> void sincronizar(List<E> entidades, List<D> dominio, Function<D, Long> idDoDominio,
                                           Function<E, Long> idDaEntidade, Function<D, E> criar,
                                           BiConsumer<E, D> atualizar) {
        Map<Long, D> gravados = dominio.stream().filter(d -> idDoDominio.apply(d) != null)
                .collect(Collectors.toMap(idDoDominio, Function.identity()));
        entidades.removeIf(e -> !gravados.containsKey(idDaEntidade.apply(e)));
        entidades.forEach(e -> atualizar.accept(e, gravados.get(idDaEntidade.apply(e))));
        dominio.stream().filter(d -> idDoDominio.apply(d) == null).map(criar).forEach(entidades::add);
    }

    Long getId() { return id; }

    Long getVersaoRegistro() { return versaoRegistro; }

    OrdemServico paraDominio() {
        return OrdemServico.reconstituir(id, versaoRegistro, numeroOs, clienteId, veiculoId, status,
                motivoCancelamento, canceladoEm, criadoEm, atualizadoEm,
                itensServico.stream().map(ItemServicoOrdemJpaEntity::paraDominio).toList(),
                itensPeca.stream().map(ItemPecaOrdemJpaEntity::paraDominio).toList(),
                orcamentos.stream().map(OrcamentoJpaEntity::paraDominio).toList(),
                historico.stream().map(HistoricoStatusOrdemServicoJpaEntity::paraDominio).toList());
    }

    /** Lê só o orçamento mais recente; itens e histórico não são carregados. */
    ResumoOrdemServico paraResumo() {
        BigDecimal totalAtual = orcamentos.isEmpty() ? null : orcamentos.get(orcamentos.size() - 1).getTotal();
        return new ResumoOrdemServico(id, numeroOs, clienteId, veiculoId, status, totalAtual, criadoEm, atualizadoEm);
    }
}
