package br.computacao.paralela.analise;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        String comando = args.length == 0 ? "benchmark" : args[0].toLowerCase(Locale.ROOT);
        switch (comando) {
            case "benchmark" -> benchmark();
            case "demo" -> demo(args);
            case "verificar" -> {
                Verificacao.executar();
                MotorGpu.encerrar();
            }
            case "ui" -> ui();
            case "graficos" -> regenerarGraficos();
            default -> ajuda();
        }
    }

    private static void benchmark() throws Exception {
        try {
            System.out.println("Verificando se serial, CPU paralela e GPU contam igual...");
            Verificacao.executar();
            System.out.println();
            List<Amostra> amostras = AmostrasFornecidas.carregar();
            List<Execucao> execucoes = Benchmark.executar(amostras);
            List<Resumo> resumos = Resumo.calcular(execucoes);
            Path pasta = Path.of("resultados");
            ExportadorCsv.salvar(pasta, execucoes, resumos, ambiente());
            Graficos.salvar(resumos, pasta.resolve("graficos"));
            Benchmark.imprimirTabela(resumos);
            System.out.println();
            System.out.println("Arquivos em resultados/. Para abrir os gráficos: executar.bat ui");
        } finally {
            MotorGpu.encerrar();
        }
    }

    private static void demo(String[] args) throws Exception {
        try {
            Path arquivo;
            String palavra;
            if (args.length >= 3) {
                arquivo = Path.of(args[1]);
                palavra = args[2];
            } else {
                arquivo = Path.of("amostras", "Dracula-165307.txt");
                palavra = "the";
            }
            if (!Files.exists(arquivo)) {
                throw new IllegalArgumentException("Arquivo não encontrado: " + arquivo);
            }
            String texto = Files.readString(arquivo, StandardCharsets.UTF_8);
            System.out.println("Arquivo: " + arquivo);
            System.out.println("Palavra: " + palavra);
            System.out.println(Contadores.serialCpu(texto, palavra).formatar());
            System.out.println(Contadores.parallelCpu(texto, palavra).formatar());
            System.out.println(Contadores.parallelGpu(texto, palavra).formatar());
        } finally {
            MotorGpu.encerrar();
        }
    }

    private static void ui() throws Exception {
        Path csv = Path.of("resultados", "resumo.csv");
        if (!Files.exists(csv)) {
            System.out.println("Ainda não há resultados. O benchmark será executado agora.");
            benchmark();
        }
        List<Resumo> resumos = ExportadorCsv.lerResumo(csv);
        JanelaResultados.abrir(resumos);
    }

    private static void regenerarGraficos() throws Exception {
        Path csv = Path.of("resultados", "resumo.csv");
        if (!Files.exists(csv)) {
            throw new IllegalStateException("Não há resultados/resumo.csv. Rode o benchmark antes.");
        }
        List<Resumo> resumos = ExportadorCsv.lerResumo(csv);
        Graficos.salvar(resumos, Path.of("resultados", "graficos"));
    }

    static String ambiente() {
        MotorGpu gpu = MotorGpu.obter();
        return "data=" + LocalDateTime.now()
                + System.lineSeparator() + "java=" + System.getProperty("java.version")
                + " " + System.getProperty("java.vendor")
                + System.lineSeparator() + "jvm=" + System.getProperty("java.vm.name")
                + System.lineSeparator() + "os=" + System.getProperty("os.name")
                + " " + System.getProperty("os.arch")
                + " " + System.getProperty("os.version")
                + System.lineSeparator() + "processadores_logicos=" + Runtime.getRuntime().availableProcessors()
                + System.lineSeparator() + "pools=" + Benchmark.poolsCpu()
                + System.lineSeparator() + "repeticoes=" + Benchmark.REPETICOES
                + System.lineSeparator() + "opencl=" + gpu.descricao()
                + System.lineSeparator() + "gpu_real=" + gpu.gpuDeVerdade()
                + System.lineSeparator() + "grupos_opencl=" + gpu.workgroupsDisponiveis()
                + System.lineSeparator();
    }

    private static void ajuda() {
        System.out.println("""
                Uso:
                  executar.bat              roda a verificação, o benchmark, o CSV e os gráficos
                  executar.bat demo         uma contagem nos três métodos (amostra narrativa pequena)
                  executar.bat demo arquivo.txt palavra
                  executar.bat ui           abre a janela Swing com a tabela e os gráficos
                  executar.bat graficos     redesenha os PNG a partir de resultados/resumo.csv
                  executar.bat verificar    só confere se as contagens coincidem
                """);
    }
}
