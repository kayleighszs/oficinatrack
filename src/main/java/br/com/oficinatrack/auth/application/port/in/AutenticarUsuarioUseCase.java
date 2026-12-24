package br.com.oficinatrack.auth.application.port.in;

public interface AutenticarUsuarioUseCase {
    /** Confere usuário e senha e emite o JWT. Credenciais inválidas são recusadas sem dizer qual parte errou. */
    TokenEmitido autenticar(String usuario, String senha);
}
