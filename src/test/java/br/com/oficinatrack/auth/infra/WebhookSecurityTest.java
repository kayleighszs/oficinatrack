package br.com.oficinatrack.auth.infra;

import br.com.oficinatrack.auth.application.JwtService;
import br.com.oficinatrack.auth.application.UserDetailsServiceImpl;
import br.com.oficinatrack.ordemservico.api.dto.OrdemServicoResponse;
import br.com.oficinatrack.ordemservico.domain.OrdemServico;
import br.com.oficinatrack.publico.api.WebhookOrcamentoController;
import br.com.oficinatrack.publico.api.dto.DecisaoOrcamentoRequest;
import br.com.oficinatrack.publico.application.ConsultaPublicaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.*;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Sobe só a camada web com a segurança real, sem banco. */
@WebMvcTest(controllers = WebhookOrcamentoController.class, properties = "api.webhook.api-key=chave-do-teste")
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class WebhookSecurityTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ConsultaPublicaService service;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserDetailsServiceImpl userDetailsService;

    private MockHttpServletRequestBuilder notificar(String corpo) {
        return post("/webhooks/ordens-servico/OS-1/orcamentos/7/decisoes")
                .contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    @Test
    @DisplayName("com a chave certa registra a decisão")
    void chaveCerta() throws Exception {
        when(service.registrarDecisao("OS-1", 7L,
                new DecisaoOrcamentoRequest(DecisaoOrcamentoRequest.Decisao.APROVADO, null)))
                .thenReturn(OrdemServicoResponse.de(OrdemServico.abrir(1L, 2L)));

        mockMvc.perform(notificar("{\"decisao\":\"APROVADO\"}").header("X-Webhook-Key", "chave-do-teste"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.numeroOs").isNotEmpty());
        mockMvc.perform(notificar("{}").header("X-Webhook-Key", "chave-do-teste"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("sem chave, com chave errada ou só com JWT de gestor devolve 401")
    void semChaveValida() throws Exception {
        var gestor = User.withUsername("gestor").password("x").roles("GESTOR").build();
        when(jwtService.extrairUsername("jwt")).thenReturn("gestor");
        when(userDetailsService.loadUserByUsername("gestor")).thenReturn(gestor);
        when(jwtService.tokenValido("jwt", gestor)).thenReturn(true);
        String corpo = "{\"decisao\":\"APROVADO\"}";

        mockMvc.perform(notificar(corpo)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Chave de webhook ausente ou inválida."));
        mockMvc.perform(notificar(corpo).header("X-Webhook-Key", "errada")).andExpect(status().isUnauthorized());
        mockMvc.perform(notificar(corpo).header("Authorization", "Bearer jwt")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("a chave de webhook não abre as outras rotas")
    void chaveNaoValeNasOutrasRotas() throws Exception {
        mockMvc.perform(post("/ordens-servico").header("X-Webhook-Key", "chave-do-teste"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("sem chave configurada no servidor recusa tudo")
    void semChaveConfigurada() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Webhook-Key", "");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        new WebhookApiKeyFilter("").doFilter(request, response, chain);
        assertEquals(401, response.getStatus());
        assertNull(chain.getRequest());
    }
}
