package br.com.oficinatrack.relatorios.application.service;

import br.com.oficinatrack.relatorios.application.port.in.ConsultarRelatoriosUseCase;
import br.com.oficinatrack.relatorios.application.port.in.TempoMedioExecucaoResult;
import br.com.oficinatrack.relatorios.application.port.out.IndicadoresDeExecucaoPort;
import org.springframework.stereotype.Service;

@Service
public class RelatorioService implements ConsultarRelatoriosUseCase {
    private final IndicadoresDeExecucaoPort indicadores;

    public RelatorioService(IndicadoresDeExecucaoPort indicadores) { this.indicadores = indicadores; }

    @Override
    public TempoMedioExecucaoResult tempoMedioExecucao() { return indicadores.tempoMedioExecucao(); }
}
