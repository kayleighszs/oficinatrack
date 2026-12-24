package br.com.oficinatrack.integration;

import br.com.oficinatrack.IntegrationTestBase;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Trava o contrato público da API durante a refatoração do Épico 11.
 *
 * <p>Compara o {@code /v3/api-docs} gerado com o snapshot versionado. Uma mudança intencional de contrato
 * exige regenerar o snapshot com {@code -Dcontrato.atualizar=true} e revisar o diff no pull request.
 */
class ContratoOpenApiIntegrationTest extends IntegrationTestBase {

    private static final Path SNAPSHOT = Path.of("src/test/resources/contrato/openapi.json");

    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);

    @Test
    @DisplayName("mantém o contrato OpenAPI idêntico ao snapshot versionado")
    void contratoInalterado() throws Exception {
        String contratoAtual = normalizar(mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));

        if (Boolean.getBoolean("contrato.atualizar")) {
            Files.createDirectories(SNAPSHOT.getParent());
            Files.writeString(SNAPSHOT, contratoAtual, StandardCharsets.UTF_8);
        }

        assertThat(SNAPSHOT)
                .as("snapshot do contrato ausente: gere com -Dcontrato.atualizar=true")
                .exists();
        JSONAssert.assertEquals(Files.readString(SNAPSHOT, StandardCharsets.UTF_8), contratoAtual,
                JSONCompareMode.NON_EXTENSIBLE);
    }

    private static String normalizar(String json) throws Exception {
        return JSON.writeValueAsString(JSON.readValue(json, Map.class)) + System.lineSeparator();
    }
}
