package br.computacao.paralela.analise;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public record Amostra(
        Path caminho,
        String arquivo,
        String natureza,
        String tamanho,
        String palavra,
        long caracteres,
        long ocorrenciasEsperadas
) {
    static Amostra ler(Path caminho, Path meta) throws IOException {
        String texto = Files.readString(meta, StandardCharsets.UTF_8);
        String arquivo = caminho.getFileName().toString();
        String natureza = valor(texto, "natureza");
        String tamanho = valor(texto, "tamanho");
        String palavra = valor(texto, "palavra");
        long caracteres = Long.parseLong(valor(texto, "caracteres"));
        long ocorrencias = Long.parseLong(valor(texto, "ocorrencias"));
        return new Amostra(caminho, arquivo, natureza, tamanho, palavra, caracteres, ocorrencias);
    }

    private static String valor(String texto, String chave) {
        String prefixo = chave + "=";
        for (String linha : texto.split("\n")) {
            if (linha.startsWith(prefixo)) {
                return linha.substring(prefixo.length()).trim();
            }
        }
        throw new IllegalStateException("Metadado ausente: " + chave);
    }
}
