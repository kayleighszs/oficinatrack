package br.com.oficinatrack.estoque.application.port.in;

/**
 * Cadastro de peças e movimentação manual de estoque.
 */
public interface GerenciarPecasUseCase {

    PecaResult cadastrar(CadastrarPecaCommand comando);

    PecaResult atualizar(Long id, AtualizarPecaCommand comando);

    /**
     * Soma ou debita o saldo com a peça bloqueada para escrita e registra a movimentação manual.
     */
    PecaResult movimentar(Long id, MovimentarEstoqueCommand comando);
}
