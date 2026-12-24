package br.com.oficinatrack.estoque.application.service;

import br.com.oficinatrack.estoque.application.port.in.AtualizarPecaCommand;
import br.com.oficinatrack.estoque.application.port.in.CadastrarPecaCommand;
import br.com.oficinatrack.estoque.application.port.in.ConsultarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.GerenciarPecasUseCase;
import br.com.oficinatrack.estoque.application.port.in.MovimentarEstoqueCommand;
import br.com.oficinatrack.estoque.application.port.in.PecaResult;
import br.com.oficinatrack.estoque.application.port.out.MovimentacaoEstoqueRepositoryPort;
import br.com.oficinatrack.estoque.application.port.out.PecaRepositoryPort;
import br.com.oficinatrack.estoque.domain.MovimentacaoEstoque;
import br.com.oficinatrack.estoque.domain.Peca;
import br.com.oficinatrack.estoque.domain.PecaNaoEncontradaException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class PecaService implements GerenciarPecasUseCase, ConsultarPecasUseCase {

    private final PecaRepositoryPort pecas;
    private final MovimentacaoEstoqueRepositoryPort movimentacoes;

    public PecaService(PecaRepositoryPort pecas, MovimentacaoEstoqueRepositoryPort movimentacoes) {
        this.pecas = pecas;
        this.movimentacoes = movimentacoes;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PecaResult> listar(String nome, Boolean estoqueBaixo, Pageable paginacao) {
        String trechoDoNome = nome == null ? "" : nome.trim();
        return pecas.buscar(trechoDoNome, estoqueBaixo, paginacao).map(PecaResult::de);
    }

    @Override
    @Transactional(readOnly = true)
    public PecaResult buscarPorId(Long id) {
        return PecaResult.de(pecas.buscarPorId(id).orElseThrow(() -> naoEncontrada(id)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PecaResult> localizarPorId(Long id) {
        return pecas.buscarPorId(id).map(PecaResult::de);
    }

    @Override
    @Transactional
    public PecaResult cadastrar(CadastrarPecaCommand comando) {
        Peca peca = Peca.cadastrar(comando.nome(), comando.valorUnitario(), comando.quantidadeEstoque(),
                comando.estoqueMinimo());
        return PecaResult.de(pecas.salvar(peca));
    }

    @Override
    @Transactional
    public PecaResult atualizar(Long id, AtualizarPecaCommand comando) {
        Peca peca = pecas.buscarPorId(id).orElseThrow(() -> naoEncontrada(id));
        peca.atualizarDadosCadastrais(comando.nome(), comando.valorUnitario(), comando.estoqueMinimo());
        return PecaResult.de(pecas.salvar(peca));
    }

    @Override
    @Transactional
    public PecaResult movimentar(Long id, MovimentarEstoqueCommand comando) {
        Peca peca = pecas.buscarParaAtualizacao(id).orElseThrow(() -> naoEncontrada(id));
        switch (comando.tipo()) {
            case ENTRADA -> peca.incrementarEstoque(comando.quantidade());
            case SAIDA -> peca.debitarEstoque(comando.quantidade());
        }
        Peca pecaAtualizada = pecas.salvar(peca);
        movimentacoes.registrar(MovimentacaoEstoque.registrarManual(
                pecaAtualizada, comando.tipo(), comando.quantidade(), comando.usuarioId()));
        return PecaResult.de(pecaAtualizada);
    }

    private static PecaNaoEncontradaException naoEncontrada(Long id) {
        return new PecaNaoEncontradaException("Peça não encontrada com o ID: " + id);
    }
}
