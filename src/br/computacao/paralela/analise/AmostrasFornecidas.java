package br.computacao.paralela.analise;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * As três amostras do trabalho: Don Quixote, Dracula e Moby Dick.
 * O arquivo completo é o tamanho grande. Pequeno e médio são prefixos do
 * mesmo arquivo, cortados no fim de uma palavra, para separar o efeito do
 * tamanho do efeito da obra.
 */
public final class AmostrasFornecidas {

    public static final int PEQUENO = 200_000;
    public static final int MEDIO = 600_000;

    private AmostrasFornecidas() {
    }

    public static List<Amostra> carregar() throws IOException {
        List<Amostra> amostras = new ArrayList<>();
        amostras.addAll(livro("DonQuixote-388208.txt", "Don Quijote", "que"));
        amostras.addAll(livro("Dracula-165307.txt", "Dracula", "the"));
        amostras.addAll(livro("MobyDick-217452.txt", "Moby Dick", "the"));
        return amostras;
    }

    public static String ler(Path caminho) throws IOException {
        byte[] bytes = Files.readAllBytes(caminho);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                    .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            return Charset.forName("Windows-1252").decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        }
    }

    /** Recorta em um separador, para uma palavra não ficar partida. */
    public static String recortar(String texto, int maximo) {
        if (maximo >= texto.length()) {
            return texto;
        }
        int fim = maximo;
        while (fim > 0 && RegrasTexto.ehPalavra(texto.charAt(fim - 1))) {
            fim--;
        }
        if (fim == 0) {
            fim = maximo;
        }
        return texto.substring(0, fim);
    }

    private static List<Amostra> livro(String nomeArquivo, String natureza, String palavra) throws IOException {
        Path caminho = Path.of("amostras", nomeArquivo);
        if (!Files.exists(caminho)) {
            throw new IllegalStateException("Amostra não encontrada: " + caminho.toAbsolutePath()
                    + ". Os três arquivos do professor precisam estar na pasta amostras.");
        }
        String texto = ler(caminho);
        int[] alvos = {PEQUENO, MEDIO, texto.length()};
        String[] tamanhos = {"pequeno", "medio", "grande"};
        List<Amostra> lista = new ArrayList<>();
        for (int i = 0; i < tamanhos.length; i++) {
            String fatia = recortar(texto, alvos[i]);
            String arquivo = nomeArquivo + " (" + tamanhos[i] + ")";
            lista.add(new Amostra(caminho, arquivo, natureza, tamanhos[i], palavra,
                    fatia.length(), -1));
        }
        return lista;
    }
}
