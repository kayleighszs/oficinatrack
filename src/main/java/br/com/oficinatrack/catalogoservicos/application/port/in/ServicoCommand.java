package br.com.oficinatrack.catalogoservicos.application.port.in;

import java.math.BigDecimal;

/**
 * Dados informados para cadastrar ou atualizar um serviço do catálogo.
 */
public record ServicoCommand(String nome, BigDecimal valor, Integer tempoMedioEstimadoMinutos) {
}
