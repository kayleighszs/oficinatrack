package br.com.oficinatrack.cliente.application.service;

import br.com.oficinatrack.cliente.application.port.in.AtualizarClienteCommand;
import br.com.oficinatrack.cliente.application.port.in.CadastrarClienteCommand;
import br.com.oficinatrack.cliente.application.port.in.ClienteResult;
import br.com.oficinatrack.cliente.application.port.out.ClienteRepositoryPort;
import br.com.oficinatrack.cliente.domain.Cliente;
import br.com.oficinatrack.cliente.domain.TipoPessoa;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    private static final LocalDateTime CRIACAO = LocalDateTime.of(2026, 1, 1, 10, 0);

    @Mock
    private ClienteRepositoryPort clientes;

    private ClienteService clienteService;

    @BeforeEach
    void setUp() {
        clienteService = new ClienteService(clientes);
    }

    private CadastrarClienteCommand cadastro(String nome, String documento) {
        return new CadastrarClienteCommand(nome, documento, "(11) 91234-5678", "cliente@email.com");
    }

    private Cliente clienteExistente() {
        return Cliente.reconstituir(1L, "João", "52998224725", TipoPessoa.FISICA, null, null, true, CRIACAO, CRIACAO);
    }

    private void salvarDevolvendoOMesmo() {
        when(clientes.salvar(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    // ---------- cadastrar ----------

    @Test
    void cadastrarCpfDeveNormalizarDocumentoEDefinirTipoFisica() {
        when(clientes.existeComDocumento("52998224725")).thenReturn(false);
        salvarDevolvendoOMesmo();

        clienteService.cadastrar(cadastro("  João da Silva  ", "529.982.247-25"));

        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(clientes).salvar(captor.capture());
        Cliente salvo = captor.getValue();
        assertEquals("52998224725", salvo.getCpfCnpj());
        assertEquals(TipoPessoa.FISICA, salvo.getTipoPessoa());
        assertEquals("João da Silva", salvo.getNome());
        assertEquals("(11) 91234-5678", salvo.getTelefone());
        assertEquals("cliente@email.com", salvo.getEmail());
        assertTrue(salvo.isAtivo());
    }

    @Test
    void cadastrarCnpjDeveDefinirTipoJuridica() {
        when(clientes.existeComDocumento("11222333000181")).thenReturn(false);
        salvarDevolvendoOMesmo();

        ClienteResult resultado = clienteService.cadastrar(cadastro("Oficina LTDA", "11.222.333/0001-81"));

        assertEquals("11222333000181", resultado.cpfCnpj());
        assertEquals(TipoPessoa.JURIDICA, resultado.tipoPessoa());
    }

    @Test
    void cadastrarCnpjAlfanumericoDeveManterLetrasEDefinirTipoJuridica() {
        when(clientes.existeComDocumento("12ABC34501DE35")).thenReturn(false);
        salvarDevolvendoOMesmo();

        ClienteResult resultado = clienteService.cadastrar(cadastro("Oficina LTDA", "12.abc.345/01de-35"));

        assertEquals("12ABC34501DE35", resultado.cpfCnpj());
        assertEquals(TipoPessoa.JURIDICA, resultado.tipoPessoa());
    }

    @Test
    void cadastrarDeveFalharQuandoDocumentoJaExiste() {
        when(clientes.existeComDocumento("52998224725")).thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> clienteService.cadastrar(cadastro("João", "529.982.247-25")));

        verify(clientes, never()).salvar(any());
    }

    @Test
    void cadastrarSemNomeDeveFalharNoDominio() {
        when(clientes.existeComDocumento("52998224725")).thenReturn(false);

        assertThrows(RegraDeNegocioException.class, () -> clienteService.cadastrar(cadastro(" ", "52998224725")));
        verify(clientes, never()).salvar(any());
    }

    // ---------- atualizar ----------

    @Test
    void atualizarDeveAlterarSomenteNomeTelefoneEEmail() {
        when(clientes.buscarPorId(1L)).thenReturn(Optional.of(clienteExistente()));
        salvarDevolvendoOMesmo();

        ClienteResult resultado = clienteService.atualizar(1L,
                new AtualizarClienteCommand("  João Atualizado ", "11 98888-7777", "novo@email.com"));

        assertEquals("João Atualizado", resultado.nome());
        assertEquals("11 98888-7777", resultado.telefone());
        assertEquals("novo@email.com", resultado.email());
        assertEquals("52998224725", resultado.cpfCnpj());
        assertEquals(TipoPessoa.FISICA, resultado.tipoPessoa());
        assertTrue(resultado.ativo());
        assertEquals(CRIACAO, resultado.criadoEm());
    }

    @Test
    void atualizarSemTelefoneEEmailDeveLimparOsDois() {
        Cliente cliente = Cliente.reconstituir(1L, "João", "52998224725", TipoPessoa.FISICA, "11 9", "a@b.com",
                true, CRIACAO, CRIACAO);
        when(clientes.buscarPorId(1L)).thenReturn(Optional.of(cliente));
        salvarDevolvendoOMesmo();

        ClienteResult resultado = clienteService.atualizar(1L, new AtualizarClienteCommand("João", null, null));

        assertNull(resultado.telefone());
        assertNull(resultado.email());
    }

    @Test
    void atualizarDeveFalharQuandoClienteNaoExiste() {
        when(clientes.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> clienteService.atualizar(99L, new AtualizarClienteCommand("Fulano", null, null)));
        verify(clientes, never()).salvar(any());
    }

    // ---------- inativar ----------

    @Test
    void inativarDeveMarcarClienteComoInativo() {
        Cliente cliente = clienteExistente();
        when(clientes.buscarPorId(1L)).thenReturn(Optional.of(cliente));
        salvarDevolvendoOMesmo();

        ClienteResult resultado = clienteService.inativar(1L);

        assertFalse(resultado.ativo());
        assertFalse(cliente.isAtivo());
    }

    @Test
    void inativarDeveFalharQuandoClienteNaoExiste() {
        when(clientes.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> clienteService.inativar(99L));
        verify(clientes, never()).salvar(any());
    }

    // ---------- buscarPorId e localizarPorId ----------

    @Test
    void buscarPorIdDeveRetornarResultadoCompleto() {
        when(clientes.buscarPorId(1L)).thenReturn(Optional.of(clienteExistente()));

        ClienteResult resultado = clienteService.buscarPorId(1L);

        assertEquals(1L, resultado.id());
        assertEquals("João", resultado.nome());
        assertEquals("52998224725", resultado.cpfCnpj());
        assertEquals(TipoPessoa.FISICA, resultado.tipoPessoa());
        assertTrue(resultado.ativo());
        assertEquals(CRIACAO, resultado.atualizadoEm());
    }

    @Test
    void buscarPorIdDeveFalharQuandoNaoExiste() {
        when(clientes.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> clienteService.buscarPorId(99L));
    }

    @Test
    void localizarPorIdDevolveVazioQuandoNaoExiste() {
        when(clientes.buscarPorId(1L)).thenReturn(Optional.of(clienteExistente()));
        when(clientes.buscarPorId(99L)).thenReturn(Optional.empty());

        assertTrue(clienteService.localizarPorId(1L).isPresent());
        assertTrue(clienteService.localizarPorId(99L).isEmpty());
    }

    // ---------- listar ----------

    @Test
    void listarSemFiltrosDeveEnviarStringsVazias() {
        when(clientes.buscarAtivos("", "")).thenReturn(List.of(clienteExistente()));

        List<ClienteResult> resultado = clienteService.listar(null, null);

        assertEquals(1, resultado.size());
        verify(clientes).buscarAtivos("", "");
    }

    @Test
    void listarDeveAparaNomeENormalizarCpfCnpj() {
        when(clientes.buscarAtivos(anyString(), anyString())).thenReturn(List.of());

        clienteService.listar("529.982.247-25", "  silva ");

        verify(clientes).buscarAtivos("silva", "52998224725");
    }

    @Test
    void listarComFiltrosEmBrancoDeveTratarComoSemFiltro() {
        when(clientes.buscarAtivos("", "")).thenReturn(List.of());

        clienteService.listar("   ", "   ");

        verify(clientes).buscarAtivos("", "");
    }
}
