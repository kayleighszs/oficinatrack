package br.com.oficinatrack.veiculo.application.service;

import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import br.com.oficinatrack.veiculo.application.port.in.AtualizarVeiculoCommand;
import br.com.oficinatrack.veiculo.application.port.in.CadastrarVeiculoCommand;
import br.com.oficinatrack.veiculo.application.port.in.VeiculoResult;
import br.com.oficinatrack.veiculo.application.port.out.CadastroDeClientesPort;
import br.com.oficinatrack.veiculo.application.port.out.VeiculoRepositoryPort;
import br.com.oficinatrack.veiculo.domain.Placa;
import br.com.oficinatrack.veiculo.domain.Veiculo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VeiculoServiceTest {

    @Mock
    private VeiculoRepositoryPort veiculos;
    @Mock
    private CadastroDeClientesPort clientes;
    @InjectMocks
    private VeiculoService veiculoService;

    private CadastrarVeiculoCommand cadastro() {
        return new CadastrarVeiculoCommand(1L, "abc-1d23", "Chevrolet", "Onix", 2020);
    }

    private AtualizarVeiculoCommand atualizacao(String placa, String modelo, Boolean ativo) {
        return new AtualizarVeiculoCommand(placa, null, modelo, null, ativo);
    }

    private Veiculo veiculoExistente() {
        return Veiculo.reconstituir(10L, 1L, new Placa("ABC1D23"), "Chevrolet", "Onix", 2020, true);
    }

    private void salvarDevolvendoOMesmo() {
        when(veiculos.salvar(any(Veiculo.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void cadastraVeiculoVinculadoAoCliente() {
        when(clientes.existeCliente(1L)).thenReturn(true);
        when(veiculos.existeAlgumaPlaca(List.of("ABC1D23", "ABC1323"))).thenReturn(false);
        when(veiculos.salvar(any(Veiculo.class))).thenAnswer(inv -> {
            Veiculo v = inv.getArgument(0);
            return Veiculo.reconstituir(10L, v.getClienteId(), v.getPlaca(), v.getMarca(), v.getModelo(), v.getAno(),
                    v.isAtivo());
        });

        VeiculoResult resultado = veiculoService.cadastrar(cadastro());

        assertEquals(10L, resultado.id());
        assertEquals("ABC1D23", resultado.placa());
        assertEquals(1L, resultado.clienteId());
        assertTrue(resultado.ativo());
    }

    @Test
    void naoCadastraSeClienteNaoExiste() {
        when(clientes.existeCliente(1L)).thenReturn(false);

        RecursoNaoEncontradoException erro = assertThrows(RecursoNaoEncontradoException.class,
                () -> veiculoService.cadastrar(cadastro()));
        assertEquals("Cliente não encontrado: 1", erro.getMessage());
        verify(veiculos, never()).salvar(any());
    }

    @Test
    void naoCadastraPlacaDuplicada() {
        when(clientes.existeCliente(1L)).thenReturn(true);
        when(veiculos.existeAlgumaPlaca(List.of("ABC1D23", "ABC1323"))).thenReturn(true);

        assertThrows(RegraDeNegocioException.class, () -> veiculoService.cadastrar(cadastro()));
        verify(veiculos, never()).salvar(any());
    }

    @Test
    void listaComFiltros() {
        when(veiculos.buscar(1L, true)).thenReturn(List.of(veiculoExistente()));

        List<VeiculoResult> lista = veiculoService.listar(1L, true);

        assertEquals(1, lista.size());
        assertEquals(10L, lista.getFirst().id());
    }

    @Test
    void detalharInexistenteLanca404() {
        when(veiculos.buscarPorId(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> veiculoService.detalhar(99L));
    }

    @Test
    void localizarPorIdDevolveVazioQuandoNaoExiste() {
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculoExistente()));
        when(veiculos.buscarPorId(99L)).thenReturn(Optional.empty());

        assertTrue(veiculoService.localizarPorId(10L).isPresent());
        assertTrue(veiculoService.localizarPorId(99L).isEmpty());
    }

    @Test
    void atualizaSomenteCamposEnviadosEPersiste() {
        Veiculo veiculo = veiculoExistente();
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculo));
        salvarDevolvendoOMesmo();

        VeiculoResult resultado = veiculoService.atualizar(10L, atualizacao(null, "Onix Plus", null));

        assertEquals("Onix Plus", resultado.modelo());
        assertEquals("Chevrolet", resultado.marca());
        assertEquals("ABC1D23", resultado.placa());
        verify(veiculos).salvar(veiculo);
    }

    @Test
    void atualizaMarcaEAno() {
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculoExistente()));
        salvarDevolvendoOMesmo();

        VeiculoResult resultado = veiculoService.atualizar(10L, new AtualizarVeiculoCommand(null, "VW", null, 2022, null));

        assertEquals("VW", resultado.marca());
        assertEquals(2022, resultado.ano());
    }

    @Test
    void naoAceitaModeloVazio() {
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculoExistente()));

        assertThrows(RegraDeNegocioException.class, () -> veiculoService.atualizar(10L, atualizacao(null, " ", null)));
        verify(veiculos, never()).salvar(any());
    }

    @Test
    void inativaSemExcluir() {
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculoExistente()));
        salvarDevolvendoOMesmo();

        VeiculoResult resultado = veiculoService.atualizar(10L, atualizacao(null, null, false));

        assertFalse(resultado.ativo());
    }

    @Test
    void naoTrocaParaPlacaDeOutroVeiculo() {
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculoExistente()));
        when(veiculos.existeAlgumaPlaca(List.of("XYZ9876", "XYZ9I76"))).thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> veiculoService.atualizar(10L, atualizacao("XYZ9876", null, null)));
        verify(veiculos, never()).salvar(any());
    }

    @Test
    void naoCadastraPlacaMercosulSeAPlacaAntigaEquivalenteJaExiste() {
        when(clientes.existeCliente(1L)).thenReturn(true);
        when(veiculos.existeAlgumaPlaca(List.of("ABC1D23", "ABC1323"))).thenReturn(true);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> veiculoService.cadastrar(cadastro()));
        assertTrue(erro.getMessage().contains("ABC1323"));
        verify(veiculos, never()).salvar(any());
    }

    @Test
    void converteAPropriaPlacaParaOutroPadraoSemChecarDuplicidade() {
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculoExistente()));
        salvarDevolvendoOMesmo();

        VeiculoResult resultado = veiculoService.atualizar(10L, atualizacao("ABC-1323", null, null));

        assertEquals("ABC1323", resultado.placa());
        verify(veiculos, never()).existeAlgumaPlaca(any());
    }

    @Test
    void mesmaPlacaNaoChecaDuplicidade() {
        when(veiculos.buscarPorId(10L)).thenReturn(Optional.of(veiculoExistente()));
        salvarDevolvendoOMesmo();

        veiculoService.atualizar(10L, atualizacao("abc1d23", null, null));

        verify(veiculos, never()).existeAlgumaPlaca(any());
    }

    @Test
    void placaReconstituidaNaoRevalidaFormato() {
        assertEquals("LEGADO", Placa.reconstituir("LEGADO").getValue());
    }
}
