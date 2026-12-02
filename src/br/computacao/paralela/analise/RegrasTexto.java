package br.computacao.paralela.analise;

/**
 * Regra única de "palavra" usada pela CPU serial, pela CPU paralela e pela GPU.
 * Uma palavra é uma sequência máxima de letras ou dígitos (ASCII e Latin-1).
 * A comparação ignora maiúsculas e minúsculas.
 */
public final class RegrasTexto {

    private RegrasTexto() {
    }

    public static int minusculo(int c) {
        if (c >= 'A' && c <= 'Z') {
            return c + 32;
        }
        if ((c >= 0x00C0 && c <= 0x00D6) || (c >= 0x00D8 && c <= 0x00DE)) {
            return c + 32;
        }
        return c;
    }

    public static boolean ehPalavra(int c) {
        int l = minusculo(c);
        if (l >= 'a' && l <= 'z') {
            return true;
        }
        if (l >= '0' && l <= '9') {
            return true;
        }
        if (l >= 0x00E0 && l <= 0x00F6) {
            return true;
        }
        return l >= 0x00F8 && l <= 0x00FF;
    }

    public static int[] codigos(String texto) {
        int n = texto.length();
        int[] codigos = new int[n];
        for (int i = 0; i < n; i++) {
            codigos[i] = texto.charAt(i);
        }
        return codigos;
    }

    public static int[] codigosPalavra(String palavra) {
        if (palavra == null) {
            throw new IllegalArgumentException("Informe a palavra que deve ser contada.");
        }
        String limpa = palavra.trim();
        if (limpa.isEmpty()) {
            throw new IllegalArgumentException("A palavra buscada está vazia.");
        }
        int[] codigos = new int[limpa.length()];
        for (int i = 0; i < limpa.length(); i++) {
            int c = limpa.charAt(i);
            if (!ehPalavra(c)) {
                throw new IllegalArgumentException(
                        "A busca precisa ser uma única palavra, sem espaço nem pontuação: " + palavra);
            }
            codigos[i] = minusculo(c);
        }
        return codigos;
    }

    /**
     * Loop simples: percorre o trecho [inicio, fim) palavra por palavra.
     * Os limites precisam cair em separadores para uma palavra não ser cortada.
     */
    public static long contarFaixa(int[] texto, int[] alvo, int inicio, int fim) {
        int m = alvo.length;
        long conta = 0;
        int i = inicio;
        while (i < fim) {
            while (i < fim && !ehPalavra(texto[i])) {
                i++;
            }
            if (i >= fim) {
                break;
            }
            int comeco = i;
            while (i < fim && ehPalavra(texto[i])) {
                i++;
            }
            if (i - comeco == m && coincide(texto, comeco, alvo)) {
                conta++;
            }
        }
        return conta;
    }

    /** Pontos de corte entre threads, sempre em um separador (ou no fim do texto). */
    public static int[] limites(int[] texto, int threads) {
        int n = texto.length;
        int t = Math.max(1, threads);
        int[] limites = new int[t + 1];
        limites[0] = 0;
        limites[t] = n;
        int anterior = 0;
        for (int i = 1; i < t; i++) {
            int p = (int) ((long) n * i / t);
            if (p < anterior) {
                p = anterior;
            }
            while (p < n && ehPalavra(texto[p])) {
                p++;
            }
            limites[i] = p;
            anterior = p;
        }
        return limites;
    }

    private static boolean coincide(int[] texto, int comeco, int[] alvo) {
        for (int k = 0; k < alvo.length; k++) {
            if (minusculo(texto[comeco + k]) != alvo[k]) {
                return false;
            }
        }
        return true;
    }
}
