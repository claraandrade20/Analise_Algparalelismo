package br.computacao.paralela.analise;

public record Execucao(
        String metodo,
        String arquivo,
        String natureza,
        String tamanho,
        String palavra,
        long caracteres,
        int threads,
        String dispositivo,
        int amostra,
        long ocorrencias,
        long tempoNs
) {
    public double tempoMs() {
        return tempoNs / 1_000_000.0;
    }
}
