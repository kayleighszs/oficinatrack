package br.com.oficinatrack.veiculo.application.service;

import br.com.oficinatrack.veiculo.application.port.in.AtualizarVeiculoCommand;
import br.com.oficinatrack.veiculo.application.port.in.CadastrarVeiculoCommand;
import br.com.oficinatrack.veiculo.application.port.in.ConsultarVeiculosUseCase;
import br.com.oficinatrack.veiculo.application.port.in.GerenciarVeiculosUseCase;
import br.com.oficinatrack.veiculo.application.port.in.VeiculoResult;
import br.com.oficinatrack.veiculo.application.port.out.CadastroDeClientesPort;
import br.com.oficinatrack.veiculo.application.port.out.VeiculoRepositoryPort;
import br.com.oficinatrack.veiculo.domain.Placa;
import br.com.oficinatrack.veiculo.domain.Veiculo;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class VeiculoService implements GerenciarVeiculosUseCase, ConsultarVeiculosUseCase {

    private final VeiculoRepositoryPort veiculos;
    private final CadastroDeClientesPort clientes;

    public VeiculoService(VeiculoRepositoryPort veiculos, CadastroDeClientesPort clientes) {
        this.veiculos = veiculos;
        this.clientes = clientes;
    }

    // 2.1 Cadastrar veículo
    @Override
    @Transactional
    public VeiculoResult cadastrar(CadastrarVeiculoCommand comando) {
        if (!clientes.existeCliente(comando.clienteId())) {
            throw new RecursoNaoEncontradoException("Cliente não encontrado: " + comando.clienteId());
        }
        Placa placa = new Placa(comando.placa());
        validarPlacaDisponivel(placa);
        Veiculo novo = Veiculo.cadastrar(comando.clienteId(), placa, comando.marca(), comando.modelo(), comando.ano());
        return VeiculoResult.de(veiculos.salvar(novo));
    }

    // 2.2 Listar veículos (filtros opcionais por cliente e situação)
    @Override
    @Transactional(readOnly = true)
    public List<VeiculoResult> listar(Long clienteId, Boolean ativo) {
        return veiculos.buscar(clienteId, ativo).stream()
                .map(VeiculoResult::de)
                .toList();
    }

    // 2.3 Detalhar veículo
    @Override
    @Transactional(readOnly = true)
    public VeiculoResult detalhar(Long id) {
        return VeiculoResult.de(buscarExistente(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VeiculoResult> localizarPorId(Long id) {
        return veiculos.buscarPorId(id).map(VeiculoResult::de);
    }

    // 2.4 Editar/inativar veículo (sem exclusão física)
    @Override
    @Transactional
    public VeiculoResult atualizar(Long id, AtualizarVeiculoCommand comando) {
        Veiculo veiculo = buscarExistente(id);
        if (comando.placa() != null) {
            atualizarPlaca(veiculo, new Placa(comando.placa()));
        }
        if (comando.marca() != null) {
            veiculo.alterarMarca(comando.marca());
        }
        if (comando.modelo() != null) {
            veiculo.alterarModelo(comando.modelo());
        }
        if (comando.ano() != null) {
            veiculo.alterarAno(comando.ano());
        }
        if (comando.ativo() != null) {
            veiculo.definirAtivo(comando.ativo());
        }
        return VeiculoResult.de(veiculos.salvar(veiculo));
    }

    private void atualizarPlaca(Veiculo veiculo, Placa novaPlaca) {
        if (novaPlaca.equals(veiculo.getPlaca())) {
            return;
        }
        // conversão antigo <-> Mercosul da própria placa não precisa checar duplicidade
        if (!novaPlaca.mesmoVeiculoQue(veiculo.getPlaca())) {
            validarPlacaDisponivel(novaPlaca);
        }
        veiculo.trocarPlaca(novaPlaca);
    }

    private Veiculo buscarExistente(Long id) {
        return veiculos.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Veículo não encontrado: " + id));
    }

    private void validarPlacaDisponivel(Placa placa) {
        // ABC1234 e ABC1C34 são o mesmo veículo (antes e depois da conversão para Mercosul)
        if (veiculos.existeAlgumaPlaca(placa.formasEquivalentes())) {
            throw new RegraDeNegocioException("Já existe veículo com a placa " + placa.getValue()
                    + placa.equivalente().map(e -> " ou sua equivalente " + e.getValue()).orElse(""));
        }
    }
}
