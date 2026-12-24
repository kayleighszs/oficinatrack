package br.com.oficinatrack.catalogoservicos.adapter.in.web;

import br.com.oficinatrack.catalogoservicos.application.port.in.ConsultarServicosUseCase;
import br.com.oficinatrack.catalogoservicos.application.port.in.GerenciarServicosUseCase;
import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoCommand;
import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoResult;
import br.com.oficinatrack.shared.adapter.in.web.GlobalExceptionHandler;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ServicoControllerTest {

    private static final String CORPO_VALIDO = """
            {"nome": "Troca de Óleo", "valor": 150.00, "tempoMedioEstimado": 45}
            """;

    @Mock
    private GerenciarServicosUseCase gerenciarServicos;

    @Mock
    private ConsultarServicosUseCase consultarServicos;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new ServicoController(gerenciarServicos, consultarServicos))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setValidator(validator)
                .build();
    }

    private ServicoResult trocaDeOleo() {
        return new ServicoResult(1L, "Troca de Óleo", new BigDecimal("150.00"), 45, true);
    }

    // ---------- POST /servicos ----------

    @Test
    void cadastrarDeveRetornar200() throws Exception {
        when(gerenciarServicos.cadastrar(any())).thenReturn(trocaDeOleo());

        mockMvc.perform(post("/servicos").contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Troca de Óleo"))
                .andExpect(jsonPath("$.valor").value(150.00))
                .andExpect(jsonPath("$.tempoMedioEstimado").value(45))
                .andExpect(jsonPath("$.ativo").doesNotExist());

        verify(gerenciarServicos).cadastrar(new ServicoCommand("Troca de Óleo", new BigDecimal("150.00"), 45));
    }

    @Test
    void cadastrarSemNomeEValorInvalidoDeveRetornar400() throws Exception {
        mockMvc.perform(post("/servicos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "", "valor": -10.00, "tempoMedioEstimado": 30}
                                """))
                .andExpect(status().isBadRequest());

        verify(gerenciarServicos, never()).cadastrar(any());
    }

    @Test
    void cadastrarComJsonMalformadoDeveRetornar400() throws Exception {
        mockMvc.perform(post("/servicos").contentType(MediaType.APPLICATION_JSON).content("{nome:"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cadastrarServicoComRegraDeNegocioInvalidaDeveRetornar400() throws Exception {
        doThrow(new RegraDeNegocioException("já existe um serviço cadastrado com este nome"))
                .when(gerenciarServicos).cadastrar(any());

        mockMvc.perform(post("/servicos").contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                .andExpect(status().isBadRequest());
    }

    // ---------- GET /servicos ----------

    @Test
    void listarDeveRetornar200ComPaginaDeServicos() throws Exception {
        Page<ServicoResult> pagina = new PageImpl<>(List.of(trocaDeOleo()), PageRequest.of(0, 10), 1);
        when(consultarServicos.listar(eq("Troca"), any())).thenReturn(pagina);

        mockMvc.perform(get("/servicos").param("nome", "Troca"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordens.content[0].id").value(1))
                .andExpect(jsonPath("$.ordens.content[0].nome").value("Troca de Óleo"))
                .andExpect(jsonPath("$.ordens.content[0].valor").value(150.00))
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.totalItens").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listarSemFiltrosDeveRetornarPaginaVazia() throws Exception {
        when(consultarServicos.listar(eq(null), any())).thenReturn(Page.empty(PageRequest.of(0, 10)));

        mockMvc.perform(get("/servicos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordens.content.length()").value(0))
                .andExpect(jsonPath("$.totalItens").value(0));
    }

    // ---------- GET /servicos/{id} ----------

    @Test
    void buscarPorIdDeveRetornar200() throws Exception {
        when(consultarServicos.buscarPorId(1L)).thenReturn(trocaDeOleo());

        mockMvc.perform(get("/servicos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Troca de Óleo"))
                .andExpect(jsonPath("$.valor").value(150.00));
    }

    @Test
    void buscarPorIdInexistenteDeveRetornar404() throws Exception {
        when(consultarServicos.buscarPorId(99L))
                .thenThrow(new RecursoNaoEncontradoException("Serviço não encontrado com o ID: 99"));

        mockMvc.perform(get("/servicos/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void buscarPorIdNaoNumericoDeveRetornar400() throws Exception {
        mockMvc.perform(get("/servicos/abc"))
                .andExpect(status().isBadRequest());
    }

    // ---------- PUT /servicos/{id} ----------

    @Test
    void atualizarDeveRetornar200() throws Exception {
        mockMvc.perform(put("/servicos/1").contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                .andExpect(status().isOk());

        verify(gerenciarServicos).atualizar(1L, new ServicoCommand("Troca de Óleo", new BigDecimal("150.00"), 45));
    }

    @Test
    void atualizarServicoInexistenteDeveRetornar404() throws Exception {
        doThrow(new RecursoNaoEncontradoException("Serviço não encontrado com o ID: 99"))
                .when(gerenciarServicos).atualizar(eq(99L), any());

        mockMvc.perform(put("/servicos/99").contentType(MediaType.APPLICATION_JSON).content(CORPO_VALIDO))
                .andExpect(status().isNotFound());
    }

    // ---------- PATCH /servicos/{id}/inativar ----------

    @Test
    void inativarDeveRetornar200() throws Exception {
        mockMvc.perform(patch("/servicos/1/inativar"))
                .andExpect(status().isOk());

        verify(gerenciarServicos).inativar(1L);
    }

    @Test
    void inativarServicoInexistenteDeveRetornar404() throws Exception {
        doThrow(new RecursoNaoEncontradoException("Serviço não encontrado com o ID: 99"))
                .when(gerenciarServicos).inativar(99L);

        mockMvc.perform(patch("/servicos/99/inativar"))
                .andExpect(status().isNotFound());
    }
}
