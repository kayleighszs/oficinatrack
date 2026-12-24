package br.com.oficinatrack.ordemservico.application.port.out;

import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;

public interface NotificacaoClientePort {
    /**
     * Avisa o cliente da mudança de status. Dentro de uma transação, só envia depois do commit; falha no envio
     * não afeta a ordem. Sem e-mail do cliente, não envia nada.
     */
    void enviar(StatusOrdemServico status, String mensagem, String emailCliente);
}
