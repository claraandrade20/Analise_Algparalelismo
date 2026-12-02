package br.computacao.paralela.analise;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Benchmark {

    public static final int REPETICOES = 5;

    private Benchmark() {
    }

    public static List<Integer> poolsCpu() {
        int maximo = Runtime.getRuntime().availableProcessors();
        List<Integer> pools = new ArrayList<>();
        int valor = 1;
        while (valor < maximo) {
            pools.add(valor);
            valor *= 2;
        }
        pools.add(maximo);
        return pools;
    }

    public static List<Execucao> executar(List<Amostra> amostras) throws IOException {
        List<Integer> pools = poolsCpu();
        List<Integer> gruposGpu = MotorGpu.obter().workgroupsDisponiveis();
        int grupoPadrao = MotorGpu.obter().workgroupPadrao();
        List<Execucao> execucoes = new ArrayList<>();

        System.out.println("Repetições medidas: " + REPETICOES + " (mais 1 aquecimento por configuração)");
        System.out.println("Pools de threads: " + pools);
        System.out.println("Grupos de trabalho da GPU: " + gruposGpu);
        System.out.println();

        for (Amostra amostra : amostras) {
            String bruto = AmostrasFornecidas.ler(amostra.caminho());
            String texto = AmostrasFornecidas.recortar(bruto, (int) amostra.caracteres());
            if (texto.length() != amostra.caracteres()) {
                throw new IllegalStateException("Tamanho inesperado em " + amostra.arquivo()
                        + ": " + texto.length() + " em vez de " + amostra.caracteres());
            }
            long serial = Contadores.serialCpu(texto, amostra.palavra()).ocorrencias;
            Amostra medida = amostra.ocorrenciasEsperadas() < 0
                    ? new Amostra(amostra.caminho(), amostra.arquivo(), amostra.natureza(),
                    amostra.tamanho(), amostra.palavra(), amostra.caracteres(), serial)
                    : amostra;
            if (amostra.ocorrenciasEsperadas() >= 0 && serial != amostra.ocorrenciasEsperadas()) {
                throw new IllegalStateException(amostra.arquivo() + ": a contagem serial foi " + serial
                        + ", mas o esperado era " + amostra.ocorrenciasEsperadas() + ".");
            }
            System.out.println("--- " + medida.arquivo() + " | " + medida.natureza()
                    + " | " + medida.caracteres() + " caracteres | palavra \"" + medida.palavra()
                    + "\" | " + serial + " ocorrências ---");

            medir(execucoes, medida, () -> Contadores.serialCpu(texto, medida.palavra()));
            for (int threads : pools) {
                medir(execucoes, medida, () -> Contadores.parallelCpu(texto, medida.palavra(), threads));
            }
            List<Integer> grupos = medida.tamanho().equals("grande") ? gruposGpu : List.of(grupoPadrao);
            for (int grupo : grupos) {
                medir(execucoes, medida, () -> Contadores.parallelGpu(texto, medida.palavra(), grupo));
            }
            System.out.println();
        }
        return execucoes;
    }

    private static void medir(List<Execucao> destino, Amostra amostra, Provedor provedor) {
        Resultado aquecimento = provedor.executar();
        conferir(amostra, aquecimento);
        for (int i = 1; i <= REPETICOES; i++) {
            Resultado resultado = provedor.executar();
            conferir(amostra, resultado);
            destino.add(new Execucao(
                    resultado.metodo,
                    amostra.arquivo(),
                    amostra.natureza(),
                    amostra.tamanho(),
                    amostra.palavra(),
                    amostra.caracteres(),
                    resultado.threads,
                    resultado.dispositivo,
                    i,
                    resultado.ocorrencias,
                    resultado.tempoNs));
            System.out.printf("  %-12s threads=%-3d amostra %d/%d  %d ocorrências em %s%n",
                    resultado.metodo, resultado.threads, i, REPETICOES,
                    resultado.ocorrencias, Resultado.formatarTempo(resultado.tempoNs));
        }
    }

    private static void conferir(Amostra amostra, Resultado resultado) {
        if (resultado.ocorrencias != amostra.ocorrenciasEsperadas()) {
            throw new IllegalStateException(amostra.arquivo() + " / " + resultado.metodo
                    + " (threads=" + resultado.threads + ") contou " + resultado.ocorrencias
                    + ", esperado " + amostra.ocorrenciasEsperadas());
        }
    }

    @FunctionalInterface
    private interface Provedor {
        Resultado executar();
    }

    public static void imprimirTabela(List<Resumo> resumos) {
        System.out.println();
        System.out.printf("%-12s %-22s %8s %12s %10s %10s%n",
                "metodo", "arquivo", "threads", "media_ms", "desvio", "speedup");
        for (Resumo resumo : resumos) {
            System.out.printf(Locale.US, "%-12s %-22s %8d %12.3f %10.3f %10.3f%n",
                    resumo.metodo, resumo.arquivo, resumo.threads,
                    resumo.mediaMs, resumo.desvioMs, resumo.speedup);
        }
    }
}
