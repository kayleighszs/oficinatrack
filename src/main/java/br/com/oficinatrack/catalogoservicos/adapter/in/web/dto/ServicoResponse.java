package br.com.oficinatrack.catalogoservicos.adapter.in.web.dto;

import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

/**
 * Representação HTTP de um serviço. O nome do schema preserva o contrato OpenAPI publicado.
 */
@Schema(name = "ServicoRequestOut")
public record ServicoResponse(Long id,
                                String nome,
                                BigDecimal valor,
                                Integer tempoMedioEstimado) {

    public static ServicoResponse de(ServicoResult servico) {
        return new ServicoResponse(servico.id(), servico.nome(), servico.valor(), servico.tempoMedioEstimadoMinutos());
    }
}
