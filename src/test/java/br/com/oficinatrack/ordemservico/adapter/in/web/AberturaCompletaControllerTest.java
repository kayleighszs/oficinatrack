package br.com.oficinatrack.ordemservico.adapter.in.web;

import br.com.oficinatrack.ordemservico.application.port.in.AbrirOrdemServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.ConsultarOrdensServicoUseCase;
import br.com.oficinatrack.ordemservico.application.port.in.GerenciarOrdensServicoUseCase;
import br.com.oficinatrack.shared.exception.ConflitoException;
import br.com.oficinatrack.shared.adapter.in.web.GlobalExceptionHandler;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AberturaCompletaControllerTest {

    @Mock
    private GerenciarOrdensServicoUseCase gerenciarOrdens;
    @Mock
    private ConsultarOrdensServicoUseCase consultarOrdens;
    @Mock
    private AbrirOrdemServicoUseCase abrirOrdemServico;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new OrdemServicoController(gerenciarOrdens, consultarOrdens, abrirOrdemServico))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private ResultActions abrirComPeca(String peca) throws Exception {
        return mockMvc.perform(post("/ordens-servico/abertura-completa")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"clienteId\":1,\"veiculoId\":2,\"pecas\":[" + peca + "]}"));
    }

    @ParameterizedTest
    @DisplayName("vírgula sobrando ou no lugar errado na peça devolve 400 e não abre a OS")
    @ValueSource(strings = {
            "{\"referenciaId\":1,}",
            "{\"referenciaId\":1,\"quantidade\":2,}",
            "{\"referenciaId\":1,\"quantidade\":1,5}",
            "{\"referenciaId\":1,5,\"quantidade\":1}",
            "{\"referenciaId\":1,\"quantidade\":\"1,5\"}",
            "{\"referenciaId\":1,\"quantidade\":2},"
    })
    void virgulaInvalida(String peca) throws Exception {
        abrirComPeca(peca).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem")
                        .value("Corpo da requisição ausente ou malformado. Verifique o JSON enviado."));
        verifyNoInteractions(abrirOrdemServico);
    }

    @Test
    @DisplayName("peça sem quantidade devolve 400 apontando o campo")
    void pecaSemQuantidade() throws Exception {
        abrirComPeca("{\"referenciaId\":1}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("pecas[0].quantidade"));
        verifyNoInteractions(abrirOrdemServico);
    }

    @Test
    @DisplayName("peça acima do estoque devolve 409")
    void pecaAcimaDoEstoque() throws Exception {
        when(abrirOrdemServico.abrir(any())).thenThrow(new ConflitoException("Peça indisponível no estoque."));
        abrirComPeca("{\"referenciaId\":1,\"quantidade\":999}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Peça indisponível no estoque."));
    }

    @Test
    @DisplayName("veículo de outro cliente devolve 400")
    void veiculoDeOutroCliente() throws Exception {
        when(abrirOrdemServico.abrir(any()))
                .thenThrow(new RegraDeNegocioException("Veículo não pertence ao cliente informado."));
        abrirComPeca("{\"referenciaId\":1,\"quantidade\":1}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Veículo não pertence ao cliente informado."));
    }
}
