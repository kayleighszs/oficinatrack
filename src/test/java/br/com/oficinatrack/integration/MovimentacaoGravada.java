package br.com.oficinatrack.integration;

import br.com.oficinatrack.estoque.domain.Origem;
import br.com.oficinatrack.estoque.domain.TipoMovimentacao;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

/**
 * Linha da tabela movimentacao_estoque lida direto do banco, independente do mapeamento JPA.
 */
record MovimentacaoGravada(TipoMovimentacao tipo, Integer quantidade, Origem origem, Long ordemServicoId,
                           Long orcamentoId, Long usuarioId) {

    static List<MovimentacaoGravada> daPeca(JdbcTemplate jdbc, long pecaId) {
        return jdbc.query("""
                        select tipo, quantidade, origem, ordem_servico_id, orcamento_id, usuario_id
                        from movimentacao_estoque where peca_id = ? order by id
                        """,
                (linha, numero) -> new MovimentacaoGravada(
                        TipoMovimentacao.valueOf(linha.getString("tipo")),
                        linha.getInt("quantidade"),
                        Origem.valueOf(linha.getString("origem")),
                        linha.getObject("ordem_servico_id", Long.class),
                        linha.getObject("orcamento_id", Long.class),
                        linha.getObject("usuario_id", Long.class)),
                pecaId);
    }
}
