package br.com.oficinatrack.estoque.domain;

import br.com.oficinatrack.shared.exception.ConflitoException;

public class EstoqueInsuficienteException extends ConflitoException {
    public EstoqueInsuficienteException(String message) {
        super(message);
    }
}
