package br.com.oficinatrack.cliente.application.port.in;

import java.util.List;
import java.util.Optional;

/**
 * Consultas a clientes.
 */
public interface ConsultarClientesUseCase {

    /**
     * Lista os clientes ativos em ordem de nome. Filtros nulos ou vazios são ignorados; o documento pode vir com máscara.
     */
    List<ClienteResult> listar(String cpfCnpj, String nome);

    ClienteResult buscarPorId(Long id);

    Optional<ClienteResult> localizarPorId(Long id);
}
