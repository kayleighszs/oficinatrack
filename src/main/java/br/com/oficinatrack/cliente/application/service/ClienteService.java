package br.com.oficinatrack.cliente.application.service;

import br.com.oficinatrack.cliente.application.port.in.AtualizarClienteCommand;
import br.com.oficinatrack.cliente.application.port.in.CadastrarClienteCommand;
import br.com.oficinatrack.cliente.application.port.in.ClienteResult;
import br.com.oficinatrack.cliente.application.port.in.ConsultarClientesUseCase;
import br.com.oficinatrack.cliente.application.port.in.GerenciarClientesUseCase;
import br.com.oficinatrack.cliente.application.port.out.ClienteRepositoryPort;
import br.com.oficinatrack.cliente.domain.Cliente;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import br.com.oficinatrack.shared.exception.RegraDeNegocioException;
import br.com.oficinatrack.shared.validation.DocumentoFiscal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ClienteService implements GerenciarClientesUseCase, ConsultarClientesUseCase {

    private final ClienteRepositoryPort clientes;

    public ClienteService(ClienteRepositoryPort clientes) {
        this.clientes = clientes;
    }

    @Override
    @Transactional
    public ClienteResult cadastrar(CadastrarClienteCommand comando) {
        String documento = DocumentoFiscal.normalizar(comando.cpfCnpj());
        if (clientes.existeComDocumento(documento)) {
            throw new RegraDeNegocioException("já existe um cliente cadastrado com o CPF/CNPJ informado");
        }
        Cliente novo = Cliente.cadastrar(comando.nome(), documento, comando.telefone(), comando.email());
        return ClienteResult.de(clientes.salvar(novo));
    }

    @Override
    @Transactional
    public ClienteResult atualizar(Long id, AtualizarClienteCommand comando) {
        Cliente cliente = buscarExistente(id);
        cliente.atualizarContato(comando.nome(), comando.telefone(), comando.email());
        return ClienteResult.de(clientes.salvar(cliente));
    }

    @Override
    @Transactional
    public ClienteResult inativar(Long id) {
        Cliente cliente = buscarExistente(id);
        cliente.inativar();
        return ClienteResult.de(clientes.salvar(cliente));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResult> listar(String cpfCnpj, String nome) {
        String trechoDoNome = nome == null ? "" : nome.trim();
        String trechoDoDocumento = cpfCnpj == null ? "" : DocumentoFiscal.normalizar(cpfCnpj);
        return clientes.buscarAtivos(trechoDoNome, trechoDoDocumento).stream()
                .map(ClienteResult::de)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResult buscarPorId(Long id) {
        return ClienteResult.de(buscarExistente(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClienteResult> localizarPorId(Long id) {
        return clientes.buscarPorId(id).map(ClienteResult::de);
    }

    private Cliente buscarExistente(Long id) {
        return clientes.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("cliente não encontrado com o id: " + id));
    }
}
