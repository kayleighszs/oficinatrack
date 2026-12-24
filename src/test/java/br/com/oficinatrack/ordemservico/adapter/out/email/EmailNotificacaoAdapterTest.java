package br.com.oficinatrack.ordemservico.adapter.out.email;

import br.com.oficinatrack.ordemservico.domain.StatusOrdemServico;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailNotificacaoAdapterTest {
    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final EmailNotificacaoAdapter service = new EmailNotificacaoAdapter(mailSender, "smtp.teste", "oficina@teste.com");

    @AfterEach
    void limpar() {
        if (TransactionSynchronizationManager.isSynchronizationActive())
            TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void deveEnviarSomenteDepoisDoCommit() {
        TransactionSynchronizationManager.initSynchronization();
        service.enviar(StatusOrdemServico.FINALIZADA, "Veículo pronto.", "cliente@teste.com");
        verify(mailSender, after(200).never()).send(any(SimpleMailMessage.class));

        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);

        ArgumentCaptor<SimpleMailMessage> email = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(2000)).send(email.capture());
        assertArrayEquals(new String[]{"cliente@teste.com"}, email.getValue().getTo());
        assertEquals("oficina@teste.com", email.getValue().getFrom());
        assertEquals("Ordem de serviço: finalizada", email.getValue().getSubject());
        assertEquals("Veículo pronto.", email.getValue().getText());
    }

    @Test
    void falhaNoEnvioNaoDeveChegarEmQuemChamou() {
        doThrow(new MailSendException("fora do ar")).when(mailSender).send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() -> service.enviar(StatusOrdemServico.EXECUCAO, "Aprovado.", "cliente@teste.com"));
        verify(mailSender, timeout(2000)).send(any(SimpleMailMessage.class));
    }

    @Test
    void naoDeveEnviarSemEmailDoClienteOuSemServidor() {
        service.enviar(StatusOrdemServico.EXECUCAO, "Aprovado.", null);
        service.enviar(StatusOrdemServico.EXECUCAO, "Aprovado.", " ");
        new EmailNotificacaoAdapter(mailSender, "", "oficina@teste.com")
                .enviar(StatusOrdemServico.EXECUCAO, "Aprovado.", "cliente@teste.com");

        verify(mailSender, after(200).never()).send(any(SimpleMailMessage.class));
    }
}
