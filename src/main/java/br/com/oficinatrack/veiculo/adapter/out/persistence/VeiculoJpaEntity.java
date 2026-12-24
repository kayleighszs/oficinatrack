package br.com.oficinatrack.veiculo.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "Veiculo")
@Table(name = "veiculos")
class VeiculoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String marca;

    private String modelo;

    private Integer ano;

    @Column(name = "placa", length = 10, unique = true, nullable = false)
    private String placa;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Column(nullable = false)
    private boolean ativo = true;

    protected VeiculoJpaEntity() {
    }

    VeiculoJpaEntity(Long clienteId) {
        this.clienteId = clienteId;
    }

    void atualizar(String placa, String marca, String modelo, Integer ano, boolean ativo) {
        this.placa = placa;
        this.marca = marca;
        this.modelo = modelo;
        this.ano = ano;
        this.ativo = ativo;
    }

    Long getId() {
        return id;
    }

    String getMarca() {
        return marca;
    }

    String getModelo() {
        return modelo;
    }

    Integer getAno() {
        return ano;
    }

    String getPlaca() {
        return placa;
    }

    Long getClienteId() {
        return clienteId;
    }

    boolean isAtivo() {
        return ativo;
    }
}
