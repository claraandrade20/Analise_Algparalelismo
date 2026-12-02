package br.computacao.paralela.analise;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.Locale;

/** Visualização Swing dos mesmos gráficos gravados em PNG. */
public final class JanelaResultados {

    private JanelaResultados() {
    }

    public static void abrir(List<Resumo> resumos) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignorado) {
                // segue com o visual padrão do Swing
            }
            JFrame janela = new JFrame("Análise comparativa — contagem de palavras em paralelo");
            janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            JTabbedPane abas = new JTabbedPane();
            abas.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
            abas.addTab("Tabela", tabela(resumos));
            for (Graficos.Item item : Graficos.itens(resumos)) {
                abas.addTab(encurtar(item.aba()), painel(item.desenho()));
            }
            janela.add(new JLabel("  Feche a janela para encerrar. Os PNG estão em resultados/graficos."),
                    BorderLayout.SOUTH);
            janela.add(abas, BorderLayout.CENTER);
            janela.setSize(1280, 800);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }

    private static JScrollPane tabela(List<Resumo> resumos) {
        String[] colunas = {"Método", "Arquivo", "Threads", "Ocorrências", "Média (ms)", "Desvio", "Speedup", "Eficiência"};
        DefaultTableModel modelo = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        Locale br = Locale.forLanguageTag("pt-BR");
        for (Resumo r : ExportadorCsv.ordenar(resumos)) {
            modelo.addRow(new Object[]{
                    r.metodo,
                    r.arquivo,
                    r.threads,
                    r.ocorrencias,
                    String.format(br, "%.2f", r.mediaMs),
                    String.format(br, "%.2f", r.desvioMs),
                    String.format(br, "%.2f", r.speedup),
                    Double.isNaN(r.eficiencia) ? "—" : String.format(br, "%.2f", r.eficiencia)
            });
        }
        JTable tabela = new JTable(modelo);
        tabela.setFont(new Font("SansSerif", Font.PLAIN, 14));
        tabela.setRowHeight(22);
        tabela.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));
        return new JScrollPane(tabela);
    }

    private static JPanel painel(Graficos.Desenho desenho) {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                desenho.pintar(g2, getWidth(), getHeight());
                g2.dispose();
            }
        };
    }

    private static String encurtar(String titulo) {
        if (titulo.length() <= 32) {
            return titulo;
        }
        return titulo.substring(0, 29) + "...";
    }
}
