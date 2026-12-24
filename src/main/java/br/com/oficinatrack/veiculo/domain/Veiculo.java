package br.com.oficinatrack.veiculo.domain;

import br.com.oficinatrack.shared.exception.RegraDeNegocioException;

/**
 * Veículo de um cliente. Nunca é excluído: apenas inativado.
 */
public class Veiculo {

    private final Long id;
    private final Long clienteId;
    private Placa placa;
    private String marca;
    private String modelo;
    private Integer ano;
    private boolean ativo;

    private Veiculo(Long id, Long clienteId, Placa placa, String marca, String modelo, Integer ano, boolean ativo) {
        this.id = id;
        this.clienteId = clienteId;
        this.placa = placa;
        this.marca = marca;
        this.modelo = modelo;
        this.ano = ano;
        this.ativo = ativo;
    }

    public static Veiculo cadastrar(Long clienteId, Placa placa, String marca, String modelo, Integer ano) {
        exigirModelo(modelo);
        return new Veiculo(null, clienteId, placa, marca, modelo, ano, true);
    }

    /**
     * Recria um veículo já persistido, sem revalidar os dados gravados.
     */
    public static Veiculo reconstituir(Long id, Long clienteId, Placa placa, String marca, String modelo, Integer ano,
                                       boolean ativo) {
        return new Veiculo(id, clienteId, placa, marca, modelo, ano, ativo);
    }

    public void trocarPlaca(Placa novaPlaca) {
        this.placa = novaPlaca;
    }

    public void alterarMarca(String marca) {
        this.marca = marca;
    }

    public void alterarModelo(String modelo) {
        exigirModelo(modelo);
        this.modelo = modelo;
    }

    public void alterarAno(Integer ano) {
        this.ano = ano;
    }

    public void definirAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    private static void exigirModelo(String modelo) {
        if (modelo == null || modelo.isBlank()) {
            throw new RegraDeNegocioException("modelo não pode ser vazio");
        }
    }

    public Long getId() {
        return id;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public Placa getPlaca() {
        return placa;
    }

    public String getMarca() {
        return marca;
    }

    public String getModelo() {
        return modelo;
    }

    public Integer getAno() {
        return ano;
    }

    public boolean isAtivo() {
        return ativo;
    }
}
