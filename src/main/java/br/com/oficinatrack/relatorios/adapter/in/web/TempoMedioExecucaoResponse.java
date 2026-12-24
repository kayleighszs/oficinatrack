package br.com.oficinatrack.relatorios.adapter.in.web;

import br.com.oficinatrack.relatorios.application.port.in.TempoMedioExecucaoResult;

public record TempoMedioExecucaoResponse(Long quantidadeOrdens, Long segundosMedios) {
    static TempoMedioExecucaoResponse de(TempoMedioExecucaoResult resultado) {
        return new TempoMedioExecucaoResponse(resultado.quantidadeOrdens(), resultado.segundosMedios());
    }
}
