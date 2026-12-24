package br.com.oficinatrack.publico.application.service;

import br.com.oficinatrack.ordemservico.application.port.in.ConsultarOrdensServicoUseCase;
import br.com.oficinatrack.publico.application.port.in.AcessoPublicoResult;
import br.com.oficinatrack.publico.application.port.in.GerenciarAcessosPublicosUseCase;
import br.com.oficinatrack.publico.application.port.out.AcessoPublicoRepositoryPort;
import br.com.oficinatrack.publico.domain.AcessoPublicoOrdemServico;
import br.com.oficinatrack.shared.exception.CredencialPublicaException;
import br.com.oficinatrack.shared.exception.RecursoNaoEncontradoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AcessoPublicoService implements GerenciarAcessosPublicosUseCase {
    private final AcessoPublicoRepositoryPort acessos;
    private final ConsultarOrdensServicoUseCase consultarOrdens;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${api.public-access.expiration-days:7}")
    private long expirationDays;

    public AcessoPublicoService(AcessoPublicoRepositoryPort acessos, ConsultarOrdensServicoUseCase consultarOrdens) {
        this.acessos = acessos;
        this.consultarOrdens = consultarOrdens;
    }

    @Override
    @Transactional
    public AcessoPublicoResult emitir(Long ordemServicoId) {
        String numeroOs = consultarOrdens.detalhar(ordemServicoId).numeroOs();
        acessos.buscarAtivosDaOrdem(ordemServicoId).forEach(ativo -> {
            ativo.revogar();
            acessos.salvar(ativo);
        });
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LocalDateTime expiraEm = LocalDateTime.now().plusDays(expirationDays);
        AcessoPublicoOrdemServico acesso = acessos.salvar(
                AcessoPublicoOrdemServico.emitir(ordemServicoId, hash(token), expiraEm));
        return new AcessoPublicoResult(acesso.getId(), token, numeroOs, acesso.getExpiraEm());
    }

    @Override
    @Transactional
    public void revogar(Long ordemServicoId, Long acessoId) {
        AcessoPublicoOrdemServico acesso = acessos.buscarDaOrdem(acessoId, ordemServicoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Acesso público não encontrado."));
        acesso.revogar();
        acessos.salvar(acesso);
    }

    /**
     * Confere o token e se ele é da ordem com esse número. Compara só ids, sem carregar a ordem: quem decide o
     * orçamento depois a busca com bloqueio e precisa ler o estado mais recente.
     */
    @Transactional(readOnly = true)
    public void validar(String authorization, String numeroOs) {
        String token = extrairToken(authorization);
        AcessoPublicoOrdemServico acesso = acessos.buscarPorTokenHash(hash(token))
                .filter(AcessoPublicoOrdemServico::estaValido)
                .orElseThrow(CredencialPublicaException::new);
        boolean mesmaOrdem = consultarOrdens.localizarIdPorNumero(numeroOs)
                .map(acesso.getOrdemServicoId()::equals).orElse(false);
        if (!mesmaOrdem) throw new RecursoNaoEncontradoException("Atendimento não encontrado.");
    }

    private String extrairToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7)
            throw new CredencialPublicaException();
        return authorization.substring(7).trim();
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível", ex);
        }
    }
}
