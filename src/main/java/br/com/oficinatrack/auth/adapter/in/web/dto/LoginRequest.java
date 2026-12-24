package br.com.oficinatrack.auth.adapter.in.web.dto;

public class LoginRequest {
    private String usuario;

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    private String senha;
}