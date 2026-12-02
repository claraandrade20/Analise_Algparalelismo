package br.computacao.paralela.analise;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Média, desvio padrão e speedup de um grupo de repetições. */
public final class Resumo {

    public final String metodo;
    public final String arquivo;
    public final String natureza;
    public final String tamanho;
    public final String palavra;
    public final long caracteres;
    public final int threads;
    public final String dispositivo;
    public final int repeticoes;
    public final double mediaMs;
    public final double desvioMs;
    public final double minMs;
    public final double maxMs;
    public final long ocorrencias;
    public final double speedup;
    public final double eficiencia;

    Resumo(String metodo, String arquivo, String natureza, String tamanho, String palavra,
                   long caracteres, int threads, String dispositivo, int repeticoes,
                   double mediaMs, double desvioMs, double minMs, double maxMs, long ocorrencias,
                   double speedup, double eficiencia) {
        this.metodo = metodo;
        this.arquivo = arquivo;
        this.natureza = natureza;
        this.tamanho = tamanho;
        this.palavra = palavra;
        this.caracteres = caracteres;
        this.threads = threads;
        this.dispositivo = dispositivo;
        this.repeticoes = repeticoes;
        this.mediaMs = mediaMs;
        this.desvioMs = desvioMs;
        this.minMs = minMs;
        this.maxMs = maxMs;
        this.ocorrencias = ocorrencias;
        this.speedup = speedup;
        this.eficiencia = eficiencia;
    }

    public static List<Resumo> calcular(List<Execucao> execucoes) {
        Map<String, List<Execucao>> grupos = new LinkedHashMap<>();
        for (Execucao execucao : execucoes) {
            String chave = execucao.metodo() + "\0" + execucao.arquivo() + "\0" + execucao.threads();
            grupos.computeIfAbsent(chave, k -> new ArrayList<>()).add(execucao);
        }

        List<Resumo> semSpeedup = new ArrayList<>();
        Map<String, Double> serial = new LinkedHashMap<>();
        for (List<Execucao> grupo : grupos.values()) {
            Resumo resumo = agregar(grupo, Double.NaN, Double.NaN);
            semSpeedup.add(resumo);
            if (resumo.metodo.equals("SerialCPU")) {
                serial.put(resumo.arquivo, resumo.mediaMs);
            }
        }

        List<Resumo> completos = new ArrayList<>();
        for (Resumo resumo : semSpeedup) {
            double base = serial.getOrDefault(resumo.arquivo, Double.NaN);
            double speedup = base / resumo.mediaMs;
            double eficiencia = Double.NaN;
            if (resumo.metodo.equals("SerialCPU")) {
                eficiencia = 1.0;
            } else if (resumo.metodo.equals("ParallelCPU") && resumo.threads > 0) {
                eficiencia = speedup / resumo.threads;
            }
            completos.add(new Resumo(
                    resumo.metodo, resumo.arquivo, resumo.natureza, resumo.tamanho, resumo.palavra,
                    resumo.caracteres, resumo.threads, resumo.dispositivo, resumo.repeticoes,
                    resumo.mediaMs, resumo.desvioMs, resumo.minMs, resumo.maxMs, resumo.ocorrencias,
                    speedup, eficiencia));
        }
        return completos;
    }

    private static Resumo agregar(List<Execucao> grupo, double speedup, double eficiencia) {
        Execucao primeiro = grupo.get(0);
        double soma = 0;
        double minimo = Double.POSITIVE_INFINITY;
        double maximo = Double.NEGATIVE_INFINITY;
        for (Execucao execucao : grupo) {
            if (execucao.ocorrencias() != primeiro.ocorrencias()) {
                throw new IllegalStateException("Contagens divergentes em " + primeiro.arquivo()
                        + " / " + primeiro.metodo() + ": " + primeiro.ocorrencias()
                        + " e " + execucao.ocorrencias());
            }
            double ms = execucao.tempoMs();
            soma += ms;
            minimo = Math.min(minimo, ms);
            maximo = Math.max(maximo, ms);
        }
        double media = soma / grupo.size();
        double variancia = 0;
        if (grupo.size() > 1) {
            for (Execucao execucao : grupo) {
                double d = execucao.tempoMs() - media;
                variancia += d * d;
            }
            variancia /= (grupo.size() - 1);
        }
        return new Resumo(
                primeiro.metodo(), primeiro.arquivo(), primeiro.natureza(), primeiro.tamanho(),
                primeiro.palavra(), primeiro.caracteres(), primeiro.threads(), primeiro.dispositivo(),
                grupo.size(), media, Math.sqrt(variancia), minimo, maximo, primeiro.ocorrencias(),
                speedup, eficiencia);
    }
}
