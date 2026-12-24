package br.com.oficinatrack.cliente.application.port.in;

import br.com.oficinatrack.cliente.domain.Cliente;
import br.com.oficinatrack.cliente.domain.TipoPessoa;

import java.time.LocalDateTime;

/**
 * Visão de um cliente entregue aos adaptadores e aos outros módulos.
 */
public record ClienteResult(Long id, String nome, String cpfCnpj, TipoPessoa tipoPessoa, String telefone,
                            String email, boolean ativo, LocalDateTime criadoEm, LocalDateTime atualizadoEm) {

    public static ClienteResult de(Cliente cliente) {
        return new ClienteResult(cliente.getId(), cliente.getNome(), cliente.getCpfCnpj(), cliente.getTipoPessoa(),
                cliente.getTelefone(), cliente.getEmail(), cliente.isAtivo(), cliente.getCriadoEm(),
                cliente.getAtualizadoEm());
    }
}
