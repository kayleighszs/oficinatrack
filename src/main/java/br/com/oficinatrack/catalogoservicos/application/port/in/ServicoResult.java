package br.com.oficinatrack.catalogoservicos.application.port.in;

import br.com.oficinatrack.catalogoservicos.domain.Servico;

import java.math.BigDecimal;

/**
 * Visão de um serviço do catálogo entregue aos adaptadores e aos outros módulos.
 */
public record ServicoResult(Long id, String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos,
                            boolean ativo) {

    public static ServicoResult de(Servico servico) {
        return new ServicoResult(servico.getId(), servico.getNome(), servico.getValor(),
                servico.getTempoMedioEstimadoMinutos(), servico.isAtivo());
    }
}
