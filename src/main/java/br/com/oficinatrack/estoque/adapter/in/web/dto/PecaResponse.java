package br.com.oficinatrack.estoque.adapter.in.web.dto;

import br.com.oficinatrack.estoque.application.port.in.PecaResult;

import java.math.BigDecimal;

public record PecaResponse(
        Long id,
        String nome,
        BigDecimal valorUnitario,
        Integer quantidadeEstoque,
        Integer estoqueMinimo,
        Boolean estoqueBaixo,
        Boolean ativo
) {
    public static PecaResponse from(PecaResult peca) {
        return new PecaResponse(
                peca.id(),
                peca.nome(),
                peca.valorUnitario(),
                peca.quantidadeEstoque(),
                peca.estoqueMinimo(),
                peca.estoqueBaixo(),
                peca.ativo()
        );
    }
}
