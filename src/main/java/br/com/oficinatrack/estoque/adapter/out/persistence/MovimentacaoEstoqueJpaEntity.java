package br.com.oficinatrack.estoque.adapter.out.persistence;

import br.com.oficinatrack.estoque.domain.MovimentacaoEstoque;
import br.com.oficinatrack.estoque.domain.Origem;
import br.com.oficinatrack.estoque.domain.TipoMovimentacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity(name = "MovimentacaoEstoque")
@Table(name = "movimentacao_estoque")
class MovimentacaoEstoqueJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "peca_id", nullable = false)
    private Long pecaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimentacao tipo;

    @Column(nullable = false)
    private Integer quantidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Origem origem;

    @Column(name = "ordem_servico_id")
    private Long ordemServicoId;

    @Column(name = "orcamento_id")
    private Long orcamentoId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected MovimentacaoEstoqueJpaEntity() {
    }

    MovimentacaoEstoqueJpaEntity(MovimentacaoEstoque movimentacao) {
        this.pecaId = movimentacao.getPecaId();
        this.tipo = movimentacao.getTipo();
        this.quantidade = movimentacao.getQuantidade();
        this.origem = movimentacao.getOrigem();
        this.ordemServicoId = movimentacao.getOrdemServicoId();
        this.orcamentoId = movimentacao.getOrcamentoId();
        this.usuarioId = movimentacao.getUsuarioId();
        this.criadoEm = movimentacao.getCriadoEm();
    }
}
