package br.com.oficinatrack.ordemservico.adapter.out.email;

import br.com.oficinatrack.ordemservico.application.port.out.NotificacaoClientePort;
import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.concurrent.CompletableFuture;

/**
 * Dentro de uma transação, só envia depois do commit. Sem MAIL_HOST, só mostra o e-mail no log.
 * Falha no envio vai para o log e não afeta a OS.
 */
@Component
class EmailNotificacaoAdapter implements NotificacaoClientePort {
    private static final Logger log = LoggerFactory.getLogger(EmailNotificacaoAdapter.class);

    private final JavaMailSender mailSender;
    private final String host;
    private final String remetente;

    EmailNotificacaoAdapter(JavaMailSender mailSender, @Value("${spring.mail.host:}") String host,
                            @Value("${api.email.remetente}") String remetente) {
        this.mailSender = mailSender;
        this.host = host;
        this.remetente = remetente;
    }

    @Override
    public void enviar(StatusOrdemServico status, String mensagem, String emailCliente) {
        if (emailCliente == null || emailCliente.isBlank()) {
            log.info("E-mail do status {} não enviado: cliente sem e-mail.", status);
            return;
        }
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(remetente);
        email.setTo(emailCliente);
        email.setSubject("Ordem de serviço: " + descrever(status));
        email.setText(mensagem);

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            enviarEmSegundoPlano(status, email);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() { enviarEmSegundoPlano(status, email); }
        });
    }

    private void enviarEmSegundoPlano(StatusOrdemServico status, SimpleMailMessage email) {
        if (host.isBlank()) {
            log.info("MAIL_HOST vazio, e-mail apenas simulado. Para: {} | Assunto: {} | Mensagem: {}",
                    email.getTo()[0], email.getSubject(), email.getText());
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                mailSender.send(email);
            } catch (RuntimeException ex) {
                log.error("Falha ao enviar o e-mail do status {}.", status, ex);
            }
        });
    }

    private String descrever(StatusOrdemServico status) {
        return switch (status) {
            case AGUARDANDO_APROVACAO -> "aguardando aprovação";
            case EXECUCAO -> "em execução";
            case FINALIZADA -> "finalizada";
            default -> status.name();
        };
    }
}
