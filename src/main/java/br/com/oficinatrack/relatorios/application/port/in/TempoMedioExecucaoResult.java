package br.com.oficinatrack.relatorios.application.port.in;

/** Quantas ordens passaram de execução a finalizada e a média, em segundos, entre as duas mudanças de status. */
public record TempoMedioExecucaoResult(Long quantidadeOrdens, Long segundosMedios) {
}
