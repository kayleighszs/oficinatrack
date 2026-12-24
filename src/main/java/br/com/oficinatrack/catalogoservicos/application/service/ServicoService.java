package br.com.oficinatrack.catalogoservicos.application.service;

import br.com.oficinatrack.catalogoservicos.application.port.in.ConsultarServicosUseCase;
import br.com.oficinatrack.catalogoservicos.application.port.in.GerenciarServicosUseCase;
import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoCommand;
import br.com.oficinatrack.catalogoservicos.application.port.in.ServicoResult;
import br.com.oficinatrack.catalogoservicos.application.port.out.ServicoRepositoryPort;
import br.com.oficinatrack.catalogoservicos.domain.Servico;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ServicoService implements GerenciarServicosUseCase, ConsultarServicosUseCase {

    private final ServicoRepositoryPort servicos;

    public ServicoService(ServicoRepositoryPort servicos) {
        this.servicos = servicos;
    }

    @Override
    @Transactional
    public ServicoResult cadastrar(ServicoCommand comando) {
        Servico novo = new Servico(comando.nome(), comando.valor(), comando.tempoMedioEstimadoMinutos());
        return ServicoResult.de(servicos.salvar(novo));
    }

    @Override
    @Transactional
    public void atualizar(Long id, ServicoCommand comando) {
        Servico servico = buscarExistente(id);
        servico.atualizarDados(comando.nome(), comando.valor(), comando.tempoMedioEstimadoMinutos());
        servicos.salvar(servico);
    }

    @Override
    @Transactional
    public void inativar(Long id) {
        Servico servico = buscarExistente(id);
        servico.inativar();
        servicos.salvar(servico);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ServicoResult> listar(String nome, Pageable paginacao) {
        Page<Servico> pagina = nome == null || nome.isBlank()
                ? servicos.listarTodos(paginacao)
                : servicos.listarPorTrechoDoNome(nome, paginacao);
        return pagina.map(ServicoResult::de);
    }

    @Override
    @Transactional(readOnly = true)
    public ServicoResult buscarPorId(Long id) {
        return ServicoResult.de(buscarExistente(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ServicoResult> buscarAtivo(Long id) {
        return servicos.buscarPorId(id)
                .filter(Servico::isAtivo)
                .map(ServicoResult::de);
    }

    private Servico buscarExistente(Long id) {
        return servicos.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Serviço não encontrado com o ID: " + id));
    }
}
