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
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Caracteriza o comportamento HTTP de /clientes antes da refatoração hexagonal.
 */
class ClienteIntegrationTest extends IntegrationTestBase {

    private String token;
    private String nomeUnico;

    @BeforeEach
    void preparar() throws Exception {
        token = tokenGestor();
        nomeUnico = "Cliente " + System.nanoTime();
    }

    @Test
    @DisplayName("cadastra com 201 sem corpo, normaliza o documento, apara o nome e define pessoa física")
    void cadastraPessoaFisica() throws Exception {
        String cpf = DadosDeTeste.cpf();
        String mascarado = cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);

        mockMvc.perform(post("/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoCadastro("  " + nomeUnico + "  ", mascarado, "(11) 99999-0000", "a@b.com")))
                .andExpect(status().isCreated())
                .andExpect(content().string(""))
                .andExpect(header().doesNotExist("Location"));

        String resposta = mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + token)
                        .param("cpfCnpj", mascarado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nome").value(nomeUnico))
                .andExpect(jsonPath("$[0].cpfCnpj").value(cpf))
                .andExpect(jsonPath("$[0].tipoPessoa").value("FISICA"))
                .andExpect(jsonPath("$[0].telefone").value("(11) 99999-0000"))
                .andExpect(jsonPath("$[0].email").value("a@b.com"))
                .andExpect(jsonPath("$[0].ativo").value(true))
                .andExpect(jsonPath("$[0].criadoEm").isNotEmpty())
                .andExpect(jsonPath("$[0].atualizadoEm").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        Map<String, Object> cliente = JsonPath.read(resposta, "$[0]");
        assertThat(cliente).containsOnlyKeys(
                "id", "nome", "cpfCnpj", "tipoPessoa", "telefone", "email", "ativo", "criadoEm", "atualizadoEm");
    }

    @Test
    @DisplayName("define pessoa jurídica para CNPJ")
    void cadastraPessoaJuridica() throws Exception {
        long id = cadastrar(nomeUnico, DadosDeTeste.cnpj());

        mockMvc.perform(get("/clientes/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoPessoa").value("JURIDICA"));
    }

    @Test
    @DisplayName("rejeita documento duplicado e dados inválidos com 400")
    void rejeitaCadastroInvalido() throws Exception {
        String cpf = DadosDeTeste.cpf();
        cadastrar(nomeUnico, cpf);

        mockMvc.perform(post("/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoCadastro("Outro", cpf, null, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("já existe um cliente cadastrado com o CPF/CNPJ informado"));

        mockMvc.perform(post("/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoCadastro(" ", "11111111111", null, "invalido")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos. Verifique os campos informados."));
    }

    @Test
    @DisplayName("lista só ativos, filtra por trecho do nome sem diferenciar maiúsculas e ordena por nome")
    void listaComFiltros() throws Exception {
        long segundo = cadastrar(nomeUnico + " B", DadosDeTeste.cpf());
        long primeiro = cadastrar(nomeUnico + " A", DadosDeTeste.cpf());
        long inativo = cadastrar(nomeUnico + " C", DadosDeTeste.cpf());
        mockMvc.perform(patch("/clientes/{id}/inativar", inativo).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        String resposta = mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + token)
                        .param("nome", nomeUnico.toLowerCase()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<Integer> ids = JsonPath.read(resposta, "$[*].id");
        assertThat(ids).containsExactly((int) primeiro, (int) segundo);

        mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + token)
                        .param("nome", "inexistente-" + System.nanoTime()))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    @DisplayName("atualiza nome, telefone e e-mail; campo omitido vira nulo e o documento não muda")
    void atualiza() throws Exception {
        String cpf = DadosDeTeste.cpf();
        long id = cadastrar(nomeUnico, cpf);

        mockMvc.perform(put("/clientes/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"  %s Novo  ","email":"novo@b.com","cpfCnpj":"99999999999"}
                                """.formatted(nomeUnico)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value(nomeUnico + " Novo"))
                .andExpect(jsonPath("$.telefone").value(nullValue()))
                .andExpect(jsonPath("$.email").value("novo@b.com"))
                .andExpect(jsonPath("$.cpfCnpj").value(cpf))
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(get("/clientes/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.nome").value(nomeUnico + " Novo"))
                .andExpect(jsonPath("$.telefone").value(nullValue()));

        mockMvc.perform(put("/clientes/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\" \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/clientes/{id}", 987654321L)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"X\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("cliente não encontrado com o id: 987654321"));
    }

    @Test
    @DisplayName("inativa devolvendo o cliente e mantém a busca por id")
    void inativa() throws Exception {
        long id = cadastrar(nomeUnico, DadosDeTeste.cpf());

        mockMvc.perform(patch("/clientes/{id}/inativar", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get("/clientes/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(patch("/clientes/{id}/inativar", 987654321L).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("id não positivo devolve 400 e inexistente devolve 404")
    void buscaPorIdInvalido() throws Exception {
        mockMvc.perform(get("/clientes/{id}", 0).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/clientes/{id}", 987654321L).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("cliente não encontrado com o id: 987654321"));
    }

    @Test
    @DisplayName("mecânico consulta, mas não cadastra")
    void perfis() throws Exception {
        String mecanico = token("mecanico", "mecanico123");

        mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + mecanico))
                .andExpect(status().isOk());
        mockMvc.perform(post("/clientes")
                        .header("Authorization", "Bearer " + mecanico)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoCadastro(nomeUnico, DadosDeTeste.cpf(), null, null)))
                .andExpect(status().isForbidden());
    }

    private long cadastrar(String nome, String documento) throws Exception {
        mockMvc.perform(post("/clientes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoCadastro(nome, documento, null, null)))
                .andExpect(status().isCreated());
        String resposta = mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + token)
                        .param("cpfCnpj", documento))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$[0].id")).longValue();
    }

    private static String corpoCadastro(String nome, String documento, String telefone, String email) {
        return """
                {"nome":"%s","cpfCnpj":"%s","telefone":%s,"email":%s}
                """.formatted(nome, documento, json(telefone), json(email));
    }

    private static String json(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }
}
