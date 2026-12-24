package br.com.oficinatrack.auth.application.port.out;

public interface VerificacaoDeCredenciaisPort {
    /** Devolve o nome do usuário autenticado ou lança a exceção de credenciais inválidas. */
    String verificar(String usuario, String senha);
}
