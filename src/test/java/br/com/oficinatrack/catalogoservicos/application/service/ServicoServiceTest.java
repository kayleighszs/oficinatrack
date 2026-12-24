package br.com.oficinatrack.catalogoservicos.application.service;

import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoCommand;
import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoResult;
import br.com.oficinatrack.catalogoservicos.application.port.out.ServicoRepositoryPort;
import br.com.oficinatrack.catalogoservicos.domain.Servico;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicoServiceTest {

    @Mock
    ServicoRepositoryPort servicos;

    @InjectMocks
    ServicoService service;

    private static Servico persistido(long id, boolean ativo) {
        return Servico.reconstituir(id, "Teste", BigDecimal.TEN, 10, ativo, null, null);
    }

    @Test
    void deveCadastrarServicoValido() {
        when(servicos.salvar(any())).thenAnswer(inv -> {
            Servico novo = inv.getArgument(0);
            return Servico.reconstituir(7L, novo.getNome(), novo.getValor(), novo.getTempoMedioEstimadoMinutos(),
                    novo.isAtivo(), null, null);
        });

        ServicoResult resultado = service.cadastrar(new ServicoCommand("Alinhamento", new BigDecimal("80.00"), 30));

        assertEquals(new ServicoResult(7L, "Alinhamento", new BigDecimal("80.00"), 30, true), resultado);
    }

    @Test
    void deveValidarCadastroSemPersistir() {
        assertThrows(RegraDeNegocioException.class, () ->
                service.cadastrar(new ServicoCommand(" ", BigDecimal.ONE, 10)));
        assertThrows(RegraDeNegocioException.class, () ->
                service.cadastrar(new ServicoCommand("Teste", BigDecimal.ZERO, 10)));
        verify(servicos, never()).salvar(any());
    }

    @Test
    void deveListarComESemFiltro() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Servico> pagina = new PageImpl<>(List.of(persistido(1L, true)), pageable, 1);
        when(servicos.listarTodos(pageable)).thenReturn(pagina);
        when(servicos.listarPorTrechoDoNome("tes", pageable)).thenReturn(pagina);

        assertEquals(1, service.listar(null, pageable).getTotalElements());
        assertEquals(1, service.listar(" ", pageable).getTotalElements());
        assertEquals("Teste", service.listar("tes", pageable).getContent().getFirst().nome());
        verify(servicos, times(2)).listarTodos(pageable);
    }

    @Test
    void deveBuscarAtualizarEInativar() {
        Servico servico = persistido(1L, true);
        when(servicos.buscarPorId(1L)).thenReturn(Optional.of(servico));

        assertEquals("Teste", service.buscarPorId(1L).nome());
        service.atualizar(1L, new ServicoCommand("Novo", new BigDecimal("20.00"), 20));
        service.inativar(1L);

        assertEquals("Novo", servico.getNome());
        assertFalse(servico.isAtivo());
        verify(servicos, times(2)).salvar(servico);
    }

    @Test
    void deveInformarServicoInexistente() {
        when(servicos.buscarPorId(9L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarPorId(9L));
        assertThrows(RecursoNaoEncontradoException.class, () -> service.inativar(9L));
        assertThrows(RecursoNaoEncontradoException.class, () ->
                service.atualizar(9L, new ServicoCommand("Novo", BigDecimal.TEN, 10)));
    }

    @Test
    void deveBuscarSomenteServicoAtivo() {
        when(servicos.buscarPorId(1L)).thenReturn(Optional.of(persistido(1L, true)));
        when(servicos.buscarPorId(2L)).thenReturn(Optional.of(persistido(2L, false)));
        when(servicos.buscarPorId(3L)).thenReturn(Optional.empty());

        assertTrue(service.buscarAtivo(1L).isPresent());
        assertTrue(service.buscarAtivo(2L).isEmpty());
        assertTrue(service.buscarAtivo(3L).isEmpty());
    }

    @Test
    void deveValidarDominioDoServico() {
        assertThrows(RegraDeNegocioException.class, () -> new Servico("", BigDecimal.ONE, 10));
        assertThrows(RegraDeNegocioException.class, () -> new Servico("Teste", BigDecimal.ZERO, 10));
        Servico servico = new Servico("Teste", BigDecimal.ONE, 10);
        servico.inativar();
        servico.reativar();
        assertTrue(servico.isAtivo());
    }
}
