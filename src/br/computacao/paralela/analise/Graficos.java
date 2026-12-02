package br.computacao.paralela.analise;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Gráficos em Java2D, gravados em PNG e reaproveitados pela janela Swing. */
public final class Graficos {

    public interface Desenho {
        void pintar(Graphics2D g, int largura, int altura);
    }

    public record Item(String arquivo, String aba, Desenho desenho) {
    }

    private static final Locale BR = Locale.forLanguageTag("pt-BR");
    private static final Color[] CORES = {
            new Color(0x1F4E79),
            new Color(0x2E8B57),
            new Color(0xE07A3D),
            new Color(0x6B4C9A),
            new Color(0xC0392B),
            new Color(0x1A7A7A)
    };
    private static final String[] NATUREZAS = {"Don Quijote", "Dracula", "Moby Dick"};
    private static final String[] TAMANHOS = {"pequeno", "medio", "grande"};

    private Graficos() {
    }

    public static List<Item> itens(List<Resumo> resumos) {
        int threadsCpu = maxThreads(resumos, "ParallelCPU");
        int grupoGpu = maxThreads(resumos, "ParallelGPU");
        List<Item> itens = new ArrayList<>();

        itens.add(barrasComparacao(resumos, threadsCpu, grupoGpu, true,
                "comparacao_textos_grandes.png",
                "Tempo médio nos textos grandes",
                "Serial, CPU com " + threadsCpu + " threads e GPU"));
        itens.add(barrasComparacao(resumos, threadsCpu, grupoGpu, false,
                "comparacao_cpu_textos_grandes.png",
                "CPU serial e CPU paralela nos textos grandes",
                "Pool com " + threadsCpu + " threads"));

        for (String natureza : NATUREZAS) {
            itens.add(barrasPorTamanho(resumos, natureza, threadsCpu, grupoGpu));
        }
        itens.add(linhasNucleos(resumos, "grande",
                "nucleos_textos_grandes.png",
                "Efeito do número de threads nos textos grandes",
                "Tempo médio (ms)"));
        itens.add(linhasNucleos(resumos, "pequeno",
                "nucleos_textos_pequenos.png",
                "Efeito do número de threads nos textos pequenos",
                "Tempo médio (ms)"));
        itens.add(linhasNucleosMetrica(resumos, "grande", true,
                "speedup_textos_grandes.png",
                "Speedup da CPU paralela nos textos grandes",
                "Speedup (serial / paralelo)", 1.0, "serial = 1"));
        itens.add(linhasNucleosMetrica(resumos, "grande", false,
                "eficiencia_textos_grandes.png",
                "Eficiência da CPU paralela nos textos grandes",
                "Eficiência (speedup / threads)", 1.0, "ideal = 1"));
        Item gpu = linhasGpu(resumos);
        if (gpu != null) {
            itens.add(gpu);
        }
        return itens;
    }

    public static void salvar(List<Resumo> resumos, Path pasta) throws IOException {
        Files.createDirectories(pasta);
        for (Item item : itens(resumos)) {
            BufferedImage imagem = new BufferedImage(1280, 760, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = imagem.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            item.desenho().pintar(g, 1280, 760);
            g.dispose();
            Path destino = pasta.resolve(item.arquivo());
            ImageIO.write(imagem, "png", destino.toFile());
            System.out.println("Gráfico: " + destino);
        }
    }

    private static Item barrasComparacao(List<Resumo> resumos, int threadsCpu, int grupoGpu,
                                        boolean incluirGpu, String arquivo, String titulo, String subtitulo) {
        List<String> categorias = new ArrayList<>();
        List<double[]> series = new ArrayList<>();
        List<double[]> erros = new ArrayList<>();
        List<String> nomes = new ArrayList<>();
        nomes.add("Serial");
        nomes.add("CPU paralela (" + threadsCpu + ")");
        if (incluirGpu) {
            nomes.add("GPU (grupo " + grupoGpu + ")");
        }
        for (int i = 0; i < nomes.size(); i++) {
            series.add(new double[NATUREZAS.length]);
            erros.add(new double[NATUREZAS.length]);
        }
        for (int i = 0; i < NATUREZAS.length; i++) {
            categorias.add(NATUREZAS[i]);
            String arq = arquivoDe(resumos, NATUREZAS[i], "grande");
            preencher(series.get(0), erros.get(0), i, buscar(resumos, "SerialCPU", arq, 1));
            preencher(series.get(1), erros.get(1), i, buscar(resumos, "ParallelCPU", arq, threadsCpu));
            if (incluirGpu) {
                preencher(series.get(2), erros.get(2), i, buscar(resumos, "ParallelGPU", arq, grupoGpu));
            }
        }
        return new Item(arquivo, titulo, (g, w, h) ->
                desenharBarras(g, w, h, titulo, subtitulo, "Tempo médio (ms)", categorias, nomes, series, erros));
    }

    private static Item barrasPorTamanho(List<Resumo> resumos, String natureza, int threadsCpu, int grupoGpu) {
        List<String> categorias = new ArrayList<>();
        List<String> nomes = List.of("Serial", "CPU paralela (" + threadsCpu + ")", "GPU (grupo " + grupoGpu + ")");
        List<double[]> series = new ArrayList<>();
        List<double[]> erros = new ArrayList<>();
        for (int i = 0; i < nomes.size(); i++) {
            series.add(new double[TAMANHOS.length]);
            erros.add(new double[TAMANHOS.length]);
        }
        for (int i = 0; i < TAMANHOS.length; i++) {
            categorias.add(TAMANHOS[i]);
            String arq = arquivoDe(resumos, natureza, TAMANHOS[i]);
            preencher(series.get(0), erros.get(0), i, buscar(resumos, "SerialCPU", arq, 1));
            preencher(series.get(1), erros.get(1), i, buscar(resumos, "ParallelCPU", arq, threadsCpu));
            preencher(series.get(2), erros.get(2), i, buscarGpuDoArquivo(resumos, arq, grupoGpu));
        }
        String titulo = "Tempo por tamanho do texto (" + natureza + ")";
        String nomeArquivo = "tempo_por_tamanho_"
                + natureza.toLowerCase(java.util.Locale.ROOT).replace(' ', '_') + ".png";
        return new Item(nomeArquivo, titulo, (g, w, h) ->
                desenharBarras(g, w, h, titulo, "Barras de erro: desvio padrão", "Tempo médio (ms)",
                        categorias, nomes, series, erros));
    }

    private static Item linhasNucleos(List<Resumo> resumos, String tamanho, String arquivo,
                                     String titulo, String eixoY) {
        return linhasNucleosMetrica(resumos, tamanho, null, arquivo, titulo, eixoY, null, null);
    }

    /** metrica nula = tempo; true = speedup; false = eficiência. */
    private static Item linhasNucleosMetrica(List<Resumo> resumos, String tamanho, Boolean speedup,
                                            String arquivo, String titulo, String eixoY,
                                            Double linha, String rotuloLinha) {
        List<Integer> xsInt = threadsDe(resumos, "ParallelCPU");
        double[] xs = new double[xsInt.size()];
        for (int i = 0; i < xsInt.size(); i++) {
            xs[i] = xsInt.get(i);
        }
        List<String> nomes = new ArrayList<>();
        List<double[]> ys = new ArrayList<>();
        for (String natureza : NATUREZAS) {
            String arq = arquivoDe(resumos, natureza, tamanho);
            if (arq == null) {
                continue;
            }
            nomes.add(natureza);
            double[] valores = new double[xsInt.size()];
            for (int i = 0; i < xsInt.size(); i++) {
                Resumo r = buscar(resumos, "ParallelCPU", arq, xsInt.get(i));
                if (r == null) {
                    valores[i] = Double.NaN;
                } else if (speedup == null) {
                    valores[i] = r.mediaMs;
                } else if (speedup) {
                    valores[i] = r.speedup;
                } else {
                    valores[i] = r.eficiencia;
                }
            }
            ys.add(valores);
        }
        return new Item(arquivo, titulo, (g, w, h) ->
                desenharLinhas(g, w, h, titulo, "Threads no pool", eixoY, nomes, xs, ys, linha, rotuloLinha));
    }

    private static Item linhasGpu(List<Resumo> resumos) {
        List<Integer> grupos = threadsDe(resumos, "ParallelGPU");
        if (grupos.size() < 2) {
            return null;
        }
        double[] xs = new double[grupos.size()];
        for (int i = 0; i < grupos.size(); i++) {
            xs[i] = grupos.get(i);
        }
        List<String> nomes = new ArrayList<>();
        List<double[]> ys = new ArrayList<>();
        for (String natureza : NATUREZAS) {
            String arq = arquivoDe(resumos, natureza, "grande");
            if (arq == null) {
                continue;
            }
            boolean temVariacao = false;
            double[] valores = new double[grupos.size()];
            for (int i = 0; i < grupos.size(); i++) {
                Resumo r = buscar(resumos, "ParallelGPU", arq, grupos.get(i));
                valores[i] = r == null ? Double.NaN : r.mediaMs;
                if (r != null) {
                    temVariacao = true;
                }
            }
            if (temVariacao) {
                nomes.add(natureza);
                ys.add(valores);
            }
        }
        if (nomes.isEmpty()) {
            return null;
        }
        String titulo = "GPU: tempo e tamanho do grupo de trabalho";
        return new Item("gpu_workgroup.png", titulo, (g, w, h) ->
                desenharLinhas(g, w, h, titulo, "Work-group OpenCL", "Tempo médio (ms)",
                        nomes, xs, ys, null, null));
    }

    private static void preencher(double[] valores, double[] erros, int indice, Resumo resumo) {
        if (resumo == null) {
            valores[indice] = Double.NaN;
            erros[indice] = Double.NaN;
        } else {
            valores[indice] = resumo.mediaMs;
            erros[indice] = resumo.desvioMs;
        }
    }

    private static void desenharBarras(Graphics2D g, int w, int h, String titulo, String subtitulo, String eixoY,
                                      List<String> categorias, List<String> series,
                                      List<double[]> valores, List<double[]> erros) {
        Area area = preparar(g, w, h, titulo, subtitulo, eixoY);
        double maximo = 0;
        for (int s = 0; s < series.size(); s++) {
            for (int c = 0; c < categorias.size(); c++) {
                double v = valores.get(s)[c];
                double e = erros.get(s)[c];
                if (!Double.isNaN(v)) {
                    maximo = Math.max(maximo, v + (Double.isNaN(e) ? 0 : e));
                }
            }
        }
        double topo = topoEixo(maximo);
        desenharGrade(g, area, topo, false, null, null);
        int nCat = categorias.size();
        int nSer = series.size();
        for (int c = 0; c < nCat; c++) {
            double grupoX = area.esquerda + (c + 0.5) * (area.largura / (double) nCat);
            double larguraBarra = (area.largura / (double) nCat) * 0.72 / nSer;
            for (int s = 0; s < nSer; s++) {
                double v = valores.get(s)[c];
                if (Double.isNaN(v)) {
                    continue;
                }
                double x = grupoX - (nSer * larguraBarra) / 2.0 + s * larguraBarra;
                int y = area.y(v, topo);
                int y0 = area.y(0, topo);
                g.setColor(CORES[s % CORES.length]);
                g.fillRect((int) x, y, (int) Math.max(1, larguraBarra - 4), Math.max(1, y0 - y));
                double erro = erros.get(s)[c];
                if (!Double.isNaN(erro) && erro > 0) {
                    int yTopo = area.y(v + erro, topo);
                    int yBase = area.y(Math.max(0, v - erro), topo);
                    int cx = (int) (x + larguraBarra / 2.0);
                    g.setColor(new Color(0x222222));
                    g.drawLine(cx, yTopo, cx, yBase);
                    g.drawLine(cx - 4, yTopo, cx + 4, yTopo);
                    g.drawLine(cx - 4, yBase, cx + 4, yBase);
                }
            }
            g.setColor(new Color(0x333333));
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            desenharCentralizado(g, categorias.get(c), (int) grupoX, area.base + 24);
        }
        legenda(g, w, h, series);
    }

    private static void desenharLinhas(Graphics2D g, int w, int h, String titulo, String eixoX, String eixoY,
                                      List<String> series, double[] xs, List<double[]> ys,
                                      Double linha, String rotuloLinha) {
        Area area = preparar(g, w, h, titulo, eixoX, eixoY);
        double xmin = xs[0];
        double xmax = xs[xs.length - 1];
        if (xmax == xmin) {
            xmin -= 1;
            xmax += 1;
        }
        double maximo = 0;
        for (double[] serie : ys) {
            for (double v : serie) {
                if (!Double.isNaN(v)) {
                    maximo = Math.max(maximo, v);
                }
            }
        }
        if (linha != null) {
            maximo = Math.max(maximo, linha);
        }
        double topo = topoEixo(maximo);
        desenharGrade(g, area, topo, true, xs, new double[]{xmin, xmax});
        if (linha != null) {
            int y = area.y(linha, topo);
            g.setColor(new Color(0x888888));
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
                    new float[]{6f, 6f}, 0f));
            g.drawLine(area.esquerda, y, area.direita, y);
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            g.drawString(rotuloLinha, area.esquerda + 8, y - 6);
        }
        g.setStroke(new BasicStroke(2.4f));
        for (int s = 0; s < series.size(); s++) {
            g.setColor(CORES[s % CORES.length]);
            int anteriorX = -1;
            int anteriorY = -1;
            double[] valores = ys.get(s);
            for (int i = 0; i < xs.length; i++) {
                if (Double.isNaN(valores[i])) {
                    anteriorX = -1;
                    continue;
                }
                int x = area.x(xs[i], xmin, xmax);
                int y = area.y(valores[i], topo);
                if (anteriorX >= 0) {
                    g.drawLine(anteriorX, anteriorY, x, y);
                }
                g.fillOval(x - 5, y - 5, 10, 10);
                anteriorX = x;
                anteriorY = y;
            }
        }
        legenda(g, w, h, series);
    }

    private static Area preparar(Graphics2D g, int w, int h, String titulo, String subtitulo, String eixoY) {
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x1A1A1A));
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        desenharCentralizado(g, titulo, w / 2, 36);
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(0x555555));
        desenharCentralizado(g, subtitulo, w / 2, 58);
        Area area = new Area(92, 78, w - 40, h - 92);
        g.setColor(new Color(0x333333));
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        FontMetrics fm = g.getFontMetrics();
        Graphics2D rot = (Graphics2D) g.create();
        rot.translate(22, area.topo + area.altura / 2.0);
        rot.rotate(-Math.PI / 2);
        rot.drawString(eixoY, -fm.stringWidth(eixoY) / 2, 0);
        rot.dispose();
        g.setColor(new Color(0x222222));
        g.drawLine(area.esquerda, area.topo, area.esquerda, area.base);
        g.drawLine(area.esquerda, area.base, area.direita, area.base);
        return area;
    }

    private static void desenharGrade(Graphics2D g, Area area, double topo, boolean eixoXNumerico,
                                     double[] xs, double[] faixaX) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setStroke(new BasicStroke(1f));
        int divisoes = 5;
        for (int i = 0; i <= divisoes; i++) {
            double valor = topo * i / divisoes;
            int y = area.y(valor, topo);
            g.setColor(new Color(0xE6E6E6));
            if (i > 0) {
                g.drawLine(area.esquerda, y, area.direita, y);
            }
            g.setColor(new Color(0x444444));
            String rotulo = numero(valor);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(rotulo, area.esquerda - 10 - fm.stringWidth(rotulo), y + 4);
        }
        if (eixoXNumerico && xs != null) {
            for (double x : xs) {
                int px = area.x(x, faixaX[0], faixaX[1]);
                g.setColor(new Color(0x333333));
                String rotulo = numero(x);
                desenharCentralizado(g, rotulo, px, area.base + 22);
            }
        }
    }

    private static void legenda(Graphics2D g, int w, int h, List<String> series) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        FontMetrics fm = g.getFontMetrics();
        int largura = 0;
        for (String nome : series) {
            largura += 22 + fm.stringWidth(nome) + 18;
        }
        int x = Math.max(92, (w - largura) / 2);
        int y = h - 28;
        for (int i = 0; i < series.size(); i++) {
            g.setColor(CORES[i % CORES.length]);
            g.fillRect(x, y - 12, 14, 14);
            g.setColor(new Color(0x222222));
            g.drawString(series.get(i), x + 18, y);
            x += 22 + fm.stringWidth(series.get(i)) + 18;
        }
    }

    private static void desenharCentralizado(Graphics2D g, String texto, int centroX, int baseline) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(texto, centroX - fm.stringWidth(texto) / 2, baseline);
    }

    private static double topoEixo(double maximo) {
        if (maximo <= 0) {
            return 1;
        }
        double bruto = maximo / 5.0;
        double potencia = Math.pow(10, Math.floor(Math.log10(bruto)));
        double n = bruto / potencia;
        double passo = (n <= 1 ? 1 : n <= 2 ? 2 : n <= 5 ? 5 : 10) * potencia;
        return Math.ceil((maximo * 1.08) / passo) * passo;
    }

    private static String numero(double valor) {
        double abs = Math.abs(valor);
        if (abs >= 100 || Math.abs(valor - Math.rint(valor)) < 1e-6 && abs >= 1) {
            return String.format(BR, "%.0f", valor);
        }
        if (abs >= 10) {
            return String.format(BR, "%.1f", valor);
        }
        return String.format(BR, "%.2f", valor);
    }

    private static int maxThreads(List<Resumo> resumos, String metodo) {
        int maximo = 1;
        for (Resumo r : resumos) {
            if (r.metodo.equals(metodo)) {
                maximo = Math.max(maximo, r.threads);
            }
        }
        return maximo;
    }

    private static List<Integer> threadsDe(List<Resumo> resumos, String metodo) {
        List<Integer> lista = new ArrayList<>();
        for (Resumo r : resumos) {
            if (r.metodo.equals(metodo) && !lista.contains(r.threads)) {
                lista.add(r.threads);
            }
        }
        lista.sort(Integer::compareTo);
        return lista;
    }

    private static String arquivoDe(List<Resumo> resumos, String natureza, String tamanho) {
        for (Resumo r : resumos) {
            if (r.natureza.equals(natureza) && r.tamanho.equals(tamanho)) {
                return r.arquivo;
            }
        }
        return null;
    }

    private static Resumo buscar(List<Resumo> resumos, String metodo, String arquivo, int threads) {
        if (arquivo == null) {
            return null;
        }
        for (Resumo r : resumos) {
            if (r.metodo.equals(metodo) && r.arquivo.equals(arquivo) && r.threads == threads) {
                return r;
            }
        }
        return null;
    }

    /** Nos textos que não variam o grupo, usa o único resultado de GPU daquele arquivo. */
    private static Resumo buscarGpuDoArquivo(List<Resumo> resumos, String arquivo, int grupoPreferido) {
        Resumo preferido = buscar(resumos, "ParallelGPU", arquivo, grupoPreferido);
        if (preferido != null) {
            return preferido;
        }
        Resumo melhor = null;
        for (Resumo r : resumos) {
            if (r.metodo.equals("ParallelGPU") && r.arquivo.equals(arquivo)) {
                if (melhor == null || r.threads > melhor.threads) {
                    melhor = r;
                }
            }
        }
        return melhor;
    }

    private static final class Area {
        final int esquerda;
        final int topo;
        final int direita;
        final int base;
        final int largura;
        final int altura;

        Area(int esquerda, int topo, int direita, int base) {
            this.esquerda = esquerda;
            this.topo = topo;
            this.direita = direita;
            this.base = base;
            this.largura = direita - esquerda;
            this.altura = base - topo;
        }

        int y(double valor, double topoEixo) {
            double t = topoEixo == 0 ? 0 : valor / topoEixo;
            return base - (int) Math.round(t * altura);
        }

        int x(double valor, double xmin, double xmax) {
            double t = (valor - xmin) / (xmax - xmin);
            return esquerda + (int) Math.round(t * largura);
        }
    }
}
