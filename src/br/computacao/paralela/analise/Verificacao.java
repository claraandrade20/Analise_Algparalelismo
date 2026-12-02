package br.computacao.paralela.analise;

/** Conferência de que os três métodos devolvem a mesma contagem. */
public final class Verificacao {

    private Verificacao() {
    }

    public static void executar() {
        caso("pontuacao e caixa",
                "O paralelismo, o Paralelismo e PARALELISMO.\nFim paralelismo!",
                "paralelismo", 4);
        caso("nao conta pedaco de palavra",
                "temporizador tempo TEMPO tempos",
                "tempo", 2);
        caso("acentos",
                "A água da Água e da ÁGUA.",
                "água", 3);
        caso("ausente",
                "nenhuma destas palavras serve",
                "quark", 0);

        StringBuilder muitos = new StringBuilder();
        for (int i = 0; i < 10_000; i++) {
            muitos.append("tempo casa ");
        }
        caso("dez mil repeticoes", muitos.toString(), "tempo", 10_000);

        MotorGpu gpu = MotorGpu.obter();
        long anterior = gpu.limiteChunkForcado;
        gpu.limiteChunkForcado = 103;
        try {
            caso("texto fatiado na gpu", muitos.toString(), "tempo", 10_000);
        } finally {
            gpu.limiteChunkForcado = anterior;
        }

        for (int grupo : gpu.workgroupsDisponiveis()) {
            long obtido = gpu.contar(muitos.toString(), "tempo", grupo).ocorrencias;
            if (obtido != 10_000) {
                throw new IllegalStateException("GPU com grupo " + grupo + " contou " + obtido + " em vez de 10000.");
            }
        }
        System.out.println("Verificação: serial, pool de threads e GPU concordam em todos os casos.");
    }

    private static void caso(String nome, String texto, String palavra, long esperado) {
        long serial = Contadores.serialCpu(texto, palavra).ocorrencias;
        long gpu = Contadores.parallelGpu(texto, palavra).ocorrencias;
        if (serial != esperado || gpu != esperado) {
            throw new IllegalStateException(nome + ": esperado " + esperado
                    + ", serial " + serial + ", gpu " + gpu);
        }
        int nucleos = Runtime.getRuntime().availableProcessors();
        for (int threads : new int[]{1, 2, 3, 7, nucleos}) {
            long obtido = Contadores.parallelCpu(texto, palavra, threads).ocorrencias;
            if (obtido != esperado) {
                throw new IllegalStateException(nome + ": pool de " + threads
                        + " threads contou " + obtido + " em vez de " + esperado);
            }
        }
    }
}
