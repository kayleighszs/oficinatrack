package br.com.oficinatrack.integration;

import br.com.oficinatrack.IntegrationTestBase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Caracteriza o comportamento HTTP de /veiculos antes da refatoração hexagonal.
 */
class VeiculoIntegrationTest extends IntegrationTestBase {

    private String token;
    private long clienteId;

    @BeforeEach
    void preparar() throws Exception {
        token = tokenGestor();
        clienteId = cadastrarCliente();
    }

    @Test
    @DisplayName("cadastra com 201, Location e placa normalizada")
    void cadastra() throws Exception {
        String placa = DadosDeTeste.placaAntiga();
        String digitada = placa.substring(0, 3).toLowerCase() + "-" + placa.substring(3);

        String resposta = mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(clienteId, digitada, "Fiat", "Uno", 2020)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.placa").value(placa))
                .andExpect(jsonPath("$.marca").value("Fiat"))
                .andExpect(jsonPath("$.modelo").value("Uno"))
                .andExpect(jsonPath("$.ano").value(2020))
                .andExpect(jsonPath("$.clienteId").value(clienteId))
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn().getResponse().getContentAsString();

        long id = ((Number) JsonPath.read(resposta, "$.id")).longValue();
        Map<String, Object> veiculo = JsonPath.read(resposta, "$");
        assertThat(veiculo).containsOnlyKeys("id", "placa", "marca", "modelo", "ano", "clienteId", "ativo");

        mockMvc.perform(get("/veiculos/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value(placa));
    }

    @Test
    @DisplayName("Location aponta para o recurso criado")
    void location() throws Exception {
        mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(clienteId, DadosDeTeste.placaAntiga(), "Fiat", "Uno", 2020)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("http://localhost/veiculos/\\d+")));
    }

    @Test
    @DisplayName("rejeita cliente inexistente, placa inválida e placa equivalente já cadastrada")
    void rejeitaCadastroInvalido() throws Exception {
        mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(987654321L, DadosDeTeste.placaAntiga(), "Fiat", "Uno", 2020)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Cliente não encontrado: 987654321"));

        mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(clienteId, "12AB345", "Fiat", "Uno", 2020)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(
                        "Placa inválida: 12AB345. Formatos aceitos: AAA9999 (antigo) ou AAA9A99 (Mercosul)"));

        String antiga = DadosDeTeste.placaAntiga();
        String mercosul = mercosul(antiga);
        cadastrarVeiculo(clienteId, antiga);

        mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(clienteId, mercosul, "Fiat", "Uno", 2020)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(
                        "Já existe veículo com a placa " + mercosul + " ou sua equivalente " + antiga));

        mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(clienteId, " ", " ", " ", -1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
    }

    @Test
    @DisplayName("cliente inativo ainda pode receber veículo")
    void clienteInativo() throws Exception {
        mockMvc.perform(patch("/clientes/{id}/inativar", clienteId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(clienteId, DadosDeTeste.placaAntiga(), "Fiat", "Uno", 2020)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("lista por cliente em ordem de id e filtra por situação")
    void lista() throws Exception {
        long primeiro = cadastrarVeiculo(clienteId, DadosDeTeste.placaAntiga());
        long segundo = cadastrarVeiculo(clienteId, DadosDeTeste.placaAntiga());
        mockMvc.perform(patch("/veiculos/{id}", segundo)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ativo\":false}"))
                .andExpect(status().isOk());

        assertThat(ids(get("/veiculos").param("clienteId", String.valueOf(clienteId))))
                .containsExactly((int) primeiro, (int) segundo);
        assertThat(ids(get("/veiculos").param("clienteId", String.valueOf(clienteId)).param("ativo", "true")))
                .containsExactly((int) primeiro);
        assertThat(ids(get("/veiculos").param("clienteId", String.valueOf(clienteId)).param("ativo", "false")))
                .containsExactly((int) segundo);
        assertThat(ids(get("/veiculos"))).contains((int) primeiro, (int) segundo);
    }

    @Test
    @DisplayName("atualiza parcialmente e persiste as mudanças")
    void atualizaParcialmente() throws Exception {
        String antiga = DadosDeTeste.placaAntiga();
        long id = cadastrarVeiculo(clienteId, antiga);

        mockMvc.perform(patch("/veiculos/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"%s\",\"modelo\":\"Mobi\",\"ativo\":false}".formatted(mercosul(antiga))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placa").value(mercosul(antiga)))
                .andExpect(jsonPath("$.marca").value("Fiat"))
                .andExpect(jsonPath("$.modelo").value("Mobi"))
                .andExpect(jsonPath("$.ano").value(2020))
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get("/veiculos/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.placa").value(mercosul(antiga)))
                .andExpect(jsonPath("$.modelo").value("Mobi"))
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(patch("/veiculos/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marca\":\"VW\",\"ano\":2022,\"ativo\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marca").value("VW"))
                .andExpect(jsonPath("$.ano").value(2022))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    @DisplayName("atualização rejeita modelo vazio, placa de outro veículo e veículo inexistente")
    void rejeitaAtualizacaoInvalida() throws Exception {
        String placaOcupada = DadosDeTeste.placaAntiga();
        cadastrarVeiculo(clienteId, placaOcupada);
        long id = cadastrarVeiculo(clienteId, DadosDeTeste.placaAntiga());

        mockMvc.perform(patch("/veiculos/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modelo\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("modelo não pode ser vazio"));

        mockMvc.perform(patch("/veiculos/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"placa\":\"%s\"}".formatted(placaOcupada)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(
                        "Já existe veículo com a placa " + placaOcupada + " ou sua equivalente " + mercosul(placaOcupada)));

        mockMvc.perform(patch("/veiculos/{id}", 987654321L)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marca\":\"VW\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Veículo não encontrado: 987654321"));
    }

    private List<Integer> ids(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder requisicao)
            throws Exception {
        String resposta = mockMvc.perform(requisicao.header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$[*].id");
    }

    private long cadastrarVeiculo(long cliente, String placa) throws Exception {
        String resposta = mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo(cliente, placa, "Fiat", "Uno", 2020)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private long cadastrarCliente() throws Exception {
        String cpf = DadosDeTeste.cpf();
        mockMvc.perform(post("/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Dono %s\",\"cpfCnpj\":\"%s\"}".formatted(cpf, cpf)))
                .andExpect(status().isCreated());
        String resposta = mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + token)
                        .param("cpfCnpj", cpf))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$[0].id")).longValue();
    }

    private static String mercosul(String antiga) {
        char convertido = (char) ('A' + (antiga.charAt(4) - '0'));
        return antiga.substring(0, 4) + convertido + antiga.substring(5);
    }

    private static String corpo(long cliente, String placa, String marca, String modelo, int ano) {
        return """
                {"clienteId":%d,"placa":"%s","marca":"%s","modelo":"%s","ano":%d}
                """.formatted(cliente, placa, marca, modelo, ano);
    }
}
