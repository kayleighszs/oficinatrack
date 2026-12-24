package br.com.oficinatrack.catalogoservicos.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Corpo HTTP de cadastro e atualização de serviço. O nome do schema preserva o contrato OpenAPI publicado.
 */
@Schema(name = "ServicoRequestIn")
public record ServicoRequest(
        @NotBlank(message = "O nome é obrigatório.")
        String nome,

        @NotNull(message = "O valor é obrigatório.")
        @Positive(message = "O valor deve ser maior que zero.")
        BigDecimal valor,

        @NotNull(message = "O tempo médio estimado é obrigatório.")
        @Positive(message = "O tempo médio estimado deve ser maior que zero.")
        Integer tempoMedioEstimado
) {
}
