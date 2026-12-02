package br.computacao.paralela.analise;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Os três métodos pedidos no trabalho: serial na CPU, pool de threads na CPU
 * e OpenCL na GPU. Os três contam a mesma palavra com a mesma regra.
 */
public final class Contadores {

    private Contadores() {
    }

    /** Versão serial na CPU: um único loop percorre cada palavra do texto. */
    public static Resultado serialCpu(String texto, String palavra) {
        long inicio = System.nanoTime();
        int[] codigos = RegrasTexto.codigos(texto);
        int[] alvo = RegrasTexto.codigosPalavra(palavra);
        long ocorrencias = RegrasTexto.contarFaixa(codigos, alvo, 0, codigos.length);
        long fim = System.nanoTime();
        return new Resultado("SerialCPU", ocorrencias, fim - inicio, 1, "CPU serial");
    }

    /**
     * Versão paralela na CPU. O texto é dividido em fatias e cada fatia
     * é contada por uma thread de um pool de tamanho fixo.
     */
    public static Resultado parallelCpu(String texto, String palavra) {
        return parallelCpu(texto, palavra, Runtime.getRuntime().availableProcessors());
    }

    public static Resultado parallelCpu(String texto, String palavra, int threads) {
        int nThreads = Math.max(1, threads);
        long inicio = System.nanoTime();
        int[] codigos = RegrasTexto.codigos(texto);
        int[] alvo = RegrasTexto.codigosPalavra(palavra);
        int[] limites = RegrasTexto.limites(codigos, nThreads);
        long ocorrencias = contarEmPool(codigos, alvo, limites, nThreads);
        long fim = System.nanoTime();
        return new Resultado("ParallelCPU", ocorrencias, fim - inicio, nThreads,
                "CPU pool=" + nThreads);
    }

    /** Versão paralela na GPU, com o tamanho de grupo de trabalho padrão do dispositivo. */
    public static Resultado parallelGpu(String texto, String palavra) {
        MotorGpu gpu = MotorGpu.obter();
        return gpu.contar(texto, palavra, gpu.workgroupPadrao());
    }

    public static Resultado parallelGpu(String texto, String palavra, int workgroup) {
        return MotorGpu.obter().contar(texto, palavra, workgroup);
    }

    private static long contarEmPool(int[] codigos, int[] alvo, int[] limites, int threads) {
        ExecutorService pool = Executors.newFixedThreadPool(threads, tarefa -> {
            Thread thread = new Thread(tarefa, "parallel-cpu");
            thread.setDaemon(true);
            return thread;
        });
        AtomicLong total = new AtomicLong();
        AtomicReference<Throwable> erro = new AtomicReference<>();
        try {
            for (int i = 0; i < threads; i++) {
                int de = limites[i];
                int ate = limites[i + 1];
                pool.execute(() -> {
                    try {
                        if (erro.get() == null && ate > de) {
                            total.addAndGet(RegrasTexto.contarFaixa(codigos, alvo, de, ate));
                        }
                    } catch (Throwable falha) {
                        erro.compareAndSet(null, falha);
                    }
                });
            }
        } finally {
            pool.shutdown();
        }
        try {
            if (!pool.awaitTermination(1, TimeUnit.HOURS)) {
                pool.shutdownNow();
                throw new IllegalStateException("A contagem paralela não terminou no tempo limite.");
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
            throw new IllegalStateException("A contagem paralela foi interrompida.", e);
        }
        if (erro.get() != null) {
            throw new IllegalStateException("Falha em uma thread de contagem.", erro.get());
        }
        return total.get();
    }
}
