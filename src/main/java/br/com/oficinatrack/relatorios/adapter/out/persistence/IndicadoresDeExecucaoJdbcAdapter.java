package br.com.oficinatrack.relatorios.adapter.out.persistence;

import br.com.oficinatrack.relatorios.application.port.in.TempoMedioExecucaoResult;
import br.com.oficinatrack.relatorios.application.port.out.IndicadoresDeExecucaoPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Lê direto do histórico de status das ordens: relatório é leitura agregada, sem passar pelo domínio da OS. */
@Component
class IndicadoresDeExecucaoJdbcAdapter implements IndicadoresDeExecucaoPort {
    private final JdbcTemplate jdbcTemplate;

    IndicadoresDeExecucaoJdbcAdapter(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    @Override
    public TempoMedioExecucaoResult tempoMedioExecucao() {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) AS quantidade,
                       CAST(AVG(EXTRACT(EPOCH FROM (finalizada.alterado_em - execucao.alterado_em))) AS BIGINT) AS media
                FROM historico_status_ordem_servico execucao
                JOIN historico_status_ordem_servico finalizada
                  ON finalizada.ordem_servico_id = execucao.ordem_servico_id
                WHERE execucao.status_novo = 'EXECUCAO'
                  AND finalizada.status_novo = 'FINALIZADA'
                """, (rs, rowNum) -> new TempoMedioExecucaoResult(
                rs.getLong("quantidade"), rs.getObject("media", Long.class)));
    }
}
