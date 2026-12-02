package br.computacao.paralela.analise;

import java.util.Locale;

/** Contagem e tempo de uma execução. O tempo está em nanossegundos. */
public final class Resultado {

    public final String metodo;
    public final long ocorrencias;
    public final long tempoNs;
    public final int threads;
    public final String dispositivo;

    public Resultado(String metodo, long ocorrencias, long tempoNs, int threads, String dispositivo) {
        this.metodo = metodo;
        this.ocorrencias = ocorrencias;
        this.tempoNs = tempoNs;
        this.threads = threads;
        this.dispositivo = dispositivo;
    }

    public double tempoMs() {
        return tempoNs / 1_000_000.0;
    }

    public String formatar() {
        return metodo + ": " + ocorrencias + " ocorrências em " + formatarTempo(tempoNs);
    }

    public static String formatarTempo(long tempoNs) {
        double ms = tempoNs / 1_000_000.0;
        Locale br = Locale.forLanguageTag("pt-BR");
        if (ms >= 100) {
            return String.format(br, "%.0f ms", ms);
        }
        if (ms >= 10) {
            return String.format(br, "%.1f ms", ms);
        }
        return String.format(br, "%.2f ms", ms);
    }
}
