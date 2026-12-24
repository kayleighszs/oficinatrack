package br.com.oficinatrack.veiculo.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class VeiculoRequest {
    @NotNull(message = "clienteId é obrigatório")
    private Long clienteId;
    @NotBlank(message = "placa é obrigatória")
    private String placa;
    private String marca;
    @NotBlank(message = "modelo é obrigatório")
    private String modelo;
    @Positive(message = "ano deve ser positivo")
    private Integer ano;

    public Long getClienteId() { return clienteId; }
    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }
    public String getPlaca() { return placa; }
    public void setPlaca(String placa) { this.placa = placa; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public Integer getAno() { return ano; }
    public void setAno(Integer ano) { this.ano = ano; }
}
