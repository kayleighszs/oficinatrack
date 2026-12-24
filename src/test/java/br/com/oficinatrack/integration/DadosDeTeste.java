package br.com.oficinatrack.integration;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Gera documentos e placas válidos e únicos, para testes que compartilham o mesmo banco.
 */
final class DadosDeTeste {

    private static final AtomicLong SEQUENCIA = new AtomicLong(System.nanoTime() % 100_000_000L);

    private DadosDeTeste() {
    }

    static String cpf() {
        String base = "%09d".formatted(1 + SEQUENCIA.incrementAndGet() % 899_999_999L);
        String comPrimeiro = base + digito(base, 10);
        return comPrimeiro + digito(comPrimeiro, 11);
    }

    static String cnpj() {
        String base = "%08d0001".formatted(1 + SEQUENCIA.incrementAndGet() % 89_999_999L);
        String comPrimeiro = base + digitoCnpj(base, new int[]{5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
        return comPrimeiro + digitoCnpj(comPrimeiro, new int[]{6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
    }

    /** Placa no padrão antigo (AAA9999); a equivalente Mercosul troca o 5º caractere por letra. */
    static String placaAntiga() {
        long n = SEQUENCIA.incrementAndGet();
        return "" + letra(n / 10_000 / 26 / 26) + letra(n / 10_000 / 26) + letra(n / 10_000) + "%04d".formatted(n % 10_000);
    }

    private static char letra(long n) {
        return (char) ('A' + (n % 26));
    }

    private static int digito(String numeros, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < numeros.length(); i++) {
            soma += (numeros.charAt(i) - '0') * (pesoInicial - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private static int digitoCnpj(String numeros, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (numeros.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
