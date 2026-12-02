package br.computacao.paralela.analise;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class ExportadorCsv {

    private static final Locale BR = Locale.forLanguageTag("pt-BR");
    private static final Locale US = Locale.US;

    private ExportadorCsv() {
    }

    public static void salvar(Path pasta, List<Execucao> execucoes, List<Resumo> resumos, String ambiente)
            throws IOException {
        Files.createDirectories(pasta);
        escreverExecucoes(pasta.resolve("execucoes.csv"), execucoes);
        escreverResumo(pasta.resolve("resumo.csv"), resumos);
        Files.writeString(pasta.resolve("tabela_resumo.md"), tabelaMarkdown(resumos), StandardCharsets.UTF_8);
        Files.writeString(pasta.resolve("ambiente.txt"), ambiente, StandardCharsets.UTF_8);
        System.out.println("CSV e tabela: " + pasta.toAbsolutePath());
    }

    public static List<Resumo> lerResumo(Path csv) throws IOException {
        List<String> linhas = Files.readAllLines(csv, StandardCharsets.UTF_8);
        if (linhas.isEmpty()) {
            return List.of();
        }
        List<Resumo> resumos = new ArrayList<>();
        for (int i = 1; i < linhas.size(); i++) {
            String linha = linhas.get(i).trim();
            if (linha.isEmpty()) {
                continue;
            }
            List<String> c = colunas(linha);
            resumos.add(reconstituir(c));
        }
        return resumos;
    }

    private static void escreverExecucoes(Path arquivo, List<Execucao> execucoes) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            w.write("metodo,arquivo,natureza,tamanho,palavra,caracteres,threads,dispositivo,amostra,ocorrencias,tempo_ns,tempo_ms");
            w.newLine();
            for (Execucao e : execucoes) {
                w.write(String.join(",",
                        e.metodo(),
                        e.arquivo(),
                        e.natureza(),
                        e.tamanho(),
                        e.palavra(),
                        Long.toString(e.caracteres()),
                        Integer.toString(e.threads()),
                        celula(e.dispositivo()),
                        Integer.toString(e.amostra()),
                        Long.toString(e.ocorrencias()),
                        Long.toString(e.tempoNs()),
                        String.format(US, "%.4f", e.tempoMs())));
                w.newLine();
            }
        }
    }

    private static void escreverResumo(Path arquivo, List<Resumo> resumos) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(arquivo, StandardCharsets.UTF_8)) {
            w.write('\uFEFF');
            w.write("metodo,arquivo,natureza,tamanho,palavra,caracteres,threads,dispositivo,repeticoes,"
                    + "media_ms,desvio_ms,min_ms,max_ms,ocorrencias,speedup,eficiencia");
            w.newLine();
            for (Resumo r : ordenar(resumos)) {
                w.write(String.join(",",
                        r.metodo,
                        r.arquivo,
                        r.natureza,
                        r.tamanho,
                        r.palavra,
                        Long.toString(r.caracteres),
                        Integer.toString(r.threads),
                        celula(r.dispositivo),
                        Integer.toString(r.repeticoes),
                        String.format(US, "%.4f", r.mediaMs),
                        String.format(US, "%.4f", r.desvioMs),
                        String.format(US, "%.4f", r.minMs),
                        String.format(US, "%.4f", r.maxMs),
                        Long.toString(r.ocorrencias),
                        String.format(US, "%.4f", r.speedup),
                        Double.isNaN(r.eficiencia) ? "" : String.format(US, "%.4f", r.eficiencia)));
                w.newLine();
            }
        }
    }

    public static String tabelaMarkdown(List<Resumo> resumos) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Resumo estatístico\n\n");
        sb.append("Média e desvio padrão amostral de ").append(Benchmark.REPETICOES);
        sb.append(" execuções. O speedup é a média serial dividida pela média do método, no mesmo arquivo.\n\n");
        sb.append("| Método | Arquivo | Threads | Ocorrências | Média (ms) | Desvio (ms) | CV (%) | Speedup | Eficiência |\n");
        sb.append("|---|---|---:|---:|---:|---:|---:|---:|---:|\n");
        for (Resumo r : ordenar(resumos)) {
            double cv = r.mediaMs == 0 ? 0 : 100.0 * r.desvioMs / r.mediaMs;
            sb.append("| ").append(r.metodo)
                    .append(" | ").append(r.arquivo)
                    .append(" | ").append(r.threads)
                    .append(" | ").append(r.ocorrencias)
                    .append(" | ").append(numero(r.mediaMs))
                    .append(" | ").append(numero(r.desvioMs))
                    .append(" | ").append(numero(cv))
                    .append(" | ").append(numero(r.speedup))
                    .append(" | ").append(Double.isNaN(r.eficiencia) ? "—" : numero(r.eficiencia))
                    .append(" |\n");
        }
        sb.append("\nCV é o coeficiente de variação (desvio padrão / média). ");
        sb.append("Eficiência = speedup / threads, apenas na CPU. ");
        sb.append("Na GPU, a coluna threads é o tamanho do grupo de trabalho OpenCL.\n");
        return sb.toString();
    }

    static List<Resumo> ordenar(List<Resumo> resumos) {
        List<Resumo> copia = new ArrayList<>(resumos);
        copia.sort(Comparator
                .comparingInt((Resumo r) -> ordem(r.natureza, "Don Quijote", "Dracula", "Moby Dick"))
                .thenComparingInt(r -> ordem(r.tamanho, "pequeno", "medio", "grande"))
                .thenComparingInt(r -> ordem(r.metodo, "SerialCPU", "ParallelCPU", "ParallelGPU"))
                .thenComparingInt(r -> r.threads));
        return copia;
    }

    private static int ordem(String valor, String... sequencia) {
        for (int i = 0; i < sequencia.length; i++) {
            if (sequencia[i].equals(valor)) {
                return i;
            }
        }
        return sequencia.length;
    }

    private static String numero(double valor) {
        return String.format(BR, "%.2f", valor);
    }

    private static String celula(String valor) {
        if (valor == null || valor.isEmpty()) {
            return "";
        }
        if (valor.contains(",") || valor.contains("\"") || valor.contains("\n")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    private static Resumo reconstituir(List<String> c) {
        if (c.size() < 16) {
            throw new IllegalStateException("Linha incompleta no resumo.csv: " + c);
        }
        double eficiencia = c.get(15).isBlank() ? Double.NaN : Double.parseDouble(c.get(15));
        return new Resumo(
                c.get(0), c.get(1), c.get(2), c.get(3), c.get(4),
                Long.parseLong(c.get(5)), Integer.parseInt(c.get(6)), c.get(7), Integer.parseInt(c.get(8)),
                Double.parseDouble(c.get(9)), Double.parseDouble(c.get(10)),
                Double.parseDouble(c.get(11)), Double.parseDouble(c.get(12)),
                Long.parseLong(c.get(13)), Double.parseDouble(c.get(14)), eficiencia);
    }

    private static List<String> colunas(String linha) {
        List<String> cols = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean aspas = false;
        for (int i = 0; i < linha.length(); i++) {
            char caractere = linha.charAt(i);
            if (aspas) {
                if (caractere == '"') {
                    if (i + 1 < linha.length() && linha.charAt(i + 1) == '"') {
                        atual.append('"');
                        i++;
                    } else {
                        aspas = false;
                    }
                } else {
                    atual.append(caractere);
                }
            } else if (caractere == '"') {
                aspas = true;
            } else if (caractere == ',') {
                cols.add(atual.toString());
                atual.setLength(0);
            } else if (caractere != '\r') {
                atual.append(caractere);
            }
        }
        cols.add(atual.toString());
        if (!cols.isEmpty()) {
            cols.set(0, cols.get(0).replace("\uFEFF", ""));
        }
        return cols;
    }
}
