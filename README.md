# Análise comparativa de algoritmos com uso de paralelismo

**Disciplina:** Computação Paralela  
**Dupla:** Clara Andrade e (preencher o segundo nome e os RAs)  
**Repositório:** https://github.com/claraandrade20/Analise_Algparalelismo

## Resumo

Este trabalho compara a contagem de uma palavra em texto nos três modos pedidos: serial na CPU, paralelo na CPU com um pool de threads e paralelo na GPU com OpenCL. A implementação está em Java e usa a biblioteca JOCL 2.0.4.

As entradas são os três livros fornecidos: *Don Quijote* (espanhol), *Dracula* e *Moby Dick* (inglês). Cada livro foi medido inteiro e também em dois prefixos, para separar o efeito do tamanho do efeito da obra. Cada configuração rodou cinco vezes. Os três métodos sempre devolveram a mesma contagem.

Nos livros inteiros, a CPU paralela ficou entre 1,5 e 1,8 vezes mais rápida que a serial, com o melhor resultado em 4 ou 8 threads. A GPU integrada ficou um pouco à frente da melhor CPU nesses três textos. Em trechos curtos, criar muitas threads frequentemente deixou a contagem mais lenta que o laço serial. Os tempos estão em `resultados/execucoes.csv` e `resultados/resumo.csv`, e os gráficos em `resultados/graficos/`.

## Introdução

O problema é contar quantas vezes uma palavra inteira aparece em um arquivo de texto e medir o tempo dessa contagem. A mesma regra vale para os três métodos, para que a comparação seja de desempenho e não de critério de busca.

Uma palavra é uma sequência de letras ou dígitos. Acentos do português e do espanhol em Latin-1 entram nessa regra. Maiúsculas e minúsculas são tratadas como iguais. Pontuação e espaço separam as palavras, então `tempo` não conta dentro de `temporizador`.

Os três métodos são:

- **SerialCPU.** Um único laço percorre o texto palavra por palavra.
- **ParallelCPU.** O texto é dividido em fatias, sempre no fim de uma palavra, e cada fatia vai para uma thread de um pool de tamanho fixo. O tamanho do pool é o controle do número de núcleos que o processo consegue ocupar.
- **ParallelGPU.** O texto vai para a GPU por OpenCL. Cada work-item olha uma posição. Se uma palavra começa ali e coincide com o alvo, ela entra na contagem. A soma é feita dentro do grupo de trabalho e depois no processador.

A classe `Contadores` expõe os três métodos. A saída de uma execução tem a forma pedida:

```text
SerialCPU: 20769 ocorrências em 27 ms
ParallelCPU: 20769 ocorrências em 15 ms
ParallelGPU: 20769 ocorrências em 15 ms
```

Esse exemplo usa as médias do *Don Quijote* inteiro, com 8 threads na CPU e grupo de trabalho 256 na GPU.

## Metodologia

A análise estatística dos resultados obtidos identifica padrões de desempenho e compara os algoritmos sob diferentes condições.

A contagem foi implementada em Java. O teste executa cada configuração, descarta um aquecimento e registra cinco tempos. A média, o desvio padrão amostral, o mínimo, o máximo, o speedup e a eficiência são calculados em seguida. O speedup é a média serial dividida pela média do método no mesmo texto. A eficiência da CPU é o speedup dividido pelo número de threads. O coeficiente de variação (desvio dividido pela média) indica o quanto as cinco repetições oscilaram.

Os textos são os arquivos do professor, na pasta `amostras`:

| Arquivo | Obra | Idioma | Palavra | Tamanho completo |
|---|---|---|---|---:|
| `DonQuixote-388208.txt` | Don Quijote | espanhol | que | 2.168.073 caracteres |
| `Dracula-165307.txt` | Dracula | inglês | the | 881.021 caracteres |
| `MobyDick-217452.txt` | Moby Dick | inglês | the | 1.260.539 caracteres |

*Don Quijote* está em espanhol, então a palavra contada é **que**. Nos dois livros em inglês a palavra é **the**. Essas palavras são frequentes na língua de cada obra, e a contagem percorre o arquivo inteiro, inclusive o cabeçalho do Project Gutenberg.

Para variar o tamanho sem trocar o texto, cada livro também foi medido nos primeiros 200 mil caracteres e nos primeiros 600 mil, com o corte no fim de uma palavra. O tamanho grande é o arquivo completo. Pequeno e médio não são arquivos novos: são prefixos lidos em memória.

Na CPU, o pool foi ajustado para 1, 2, 4, 8 e 12 threads. Doze é o número de processadores lógicos desta máquina. O Java não desliga núcleos do sistema operacional; o tamanho do pool limita quantas threads contam ao mesmo tempo. Na GPU, os livros completos também foram medidos com grupos de trabalho de 64, 128 e 256.

O tempo medido inclui a preparação do texto e a contagem. A compilação do kernel OpenCL fica de fora, porque acontece uma vez, antes das repetições. A leitura do arquivo também fica de fora do cronômetro.

A máquina do experimento, registrada em `resultados/ambiente.txt`, foi:

- Windows 11, Java Temurin 25.0.4.1
- Intel Core i5-1235U, 10 núcleos (2 de desempenho e 8 de eficiência) e 12 processadores lógicos
- GPU Intel UHD Graphics, 80 unidades de computação, OpenCL, alocação máxima de 1.635 MiB

## Resultados e Discussão

Nos três livros completos, serial, CPU paralela e GPU contaram o mesmo número de ocorrências: 20.769 vezes **que** no *Don Quijote*, 8.104 vezes **the** em *Dracula* e 14.727 vezes **the** em *Moby Dick*.

![Tempo médio nos textos completos](resultados/graficos/comparacao_textos_grandes.png)

| Obra | Serial | Melhor CPU | Threads | Melhor GPU | Grupo |
|---|---:|---:|---:|---:|---:|
| Don Quijote | 26,99 ms | 15,17 ms | 8 | 14,90 ms | 256 |
| Dracula | 10,37 ms | 6,93 ms | 4 | 5,10 ms | 64 |
| Moby Dick | 15,32 ms | 9,89 ms | 8 | 8,18 ms | 64 |

O speedup da melhor CPU ficou em 1,78, 1,50 e 1,55. O da melhor GPU ficou em 1,81, 2,03 e 1,87. A GPU integrada ganhou nos três livros inteiros, por uma margem pequena no *Don Quijote* e mais clara em *Dracula*. A contagem é uma varredura com pouca conta por caractere. A GPU ajuda porque lê o texto em paralelo, mas o ganho não cresce com as 80 unidades de computação: o limite é a memória, não a quantidade de operações.

![CPU serial e CPU paralela](resultados/graficos/comparacao_cpu_textos_grandes.png)

O tempo cresce com o tamanho do texto. No *Don Quijote*, o serial passou de 2,95 ms em 200 mil caracteres para 8,28 ms em 600 mil e 26,99 ms no livro inteiro. De 600 mil caracteres até o texto completo há cerca de 3,6 vezes mais caracteres e 3,3 vezes mais tempo, perto de uma reta. O trecho pequeno ainda carrega custo fixo, por isso a proporção entre o menor e o maior não é a mesma proporção de caracteres.

![Tempo por tamanho em Don Quijote](resultados/graficos/tempo_por_tamanho_don_quijote.png)

![Tempo por tamanho em Dracula](resultados/graficos/tempo_por_tamanho_dracula.png)

![Tempo por tamanho em Moby Dick](resultados/graficos/tempo_por_tamanho_moby_dick.png)

A natureza do texto muda a contagem e, em menor grau, o tempo. *Dracula* é o menor livro e o mais rápido nos três métodos. *Don Quijote* é o maior e o mais lento. *Moby Dick* fica no meio. A palavra **que** é mais longa que **the**, e o espanhol tem mais acentos, mas a varredura lê todos os caracteres de qualquer forma. O tamanho do arquivo pesa mais do que a palavra escolhida.

![Threads nos textos completos](resultados/graficos/nucleos_textos_grandes.png)

![Speedup nos textos completos](resultados/graficos/speedup_textos_grandes.png)

Passar de 1 para 2 threads é o maior salto. De 2 para 8 o tempo ainda cai, e de 8 para 12 volta a subir nos três livros. O i5-1235U tem dois núcleos de desempenho com hyper-threading e oito núcleos de eficiência. Com 12 threads, parte do trabalho cai nos núcleos mais lentos e as threads disputam a mesma memória. A eficiência acompanha essa queda: no *Don Quijote* inteiro ela vai de 1,04 com 1 thread para 0,75 com 2, 0,43 com 4, 0,22 com 8 e 0,13 com 12. O speedup de 1,78 com 8 threads está longe dos 8 ideais. A lei de Amdahl aparece aqui: a montagem do pool e a leitura sequencial da memória não paralelizam.

![Eficiência nos textos completos](resultados/graficos/eficiencia_textos_grandes.png)

Nos prefixos de 200 mil caracteres, muitas threads atrapalham. No começo do *Don Quijote*, o serial levou 2,95 ms e o pool de 2 threads levou 9,31 ms, com desvio alto. O custo de criar o pool é da mesma ordem do que a contagem. *Moby Dick* pequeno repetiu o padrão: 12 threads (3,44 ms) ficaram mais lentas que o serial (2,21 ms).

![Threads nos textos pequenos](resultados/graficos/nucleos_textos_pequenos.png)

O tamanho do grupo de trabalho da GPU, entre 64 e 256, mudou poucos milissegundos. Em *Dracula* e *Moby Dick* o grupo 64 foi o mais rápido. No *Don Quijote* os três grupos ficaram entre 14,90 ms e 15,97 ms, dentro da variação das repetições. Para esta busca, ajustar o grupo importa menos do que escolher entre serial, pool de CPU e GPU.

![Grupo de trabalho da GPU](resultados/graficos/gpu_workgroup.png)

Cinco repetições deixam essa leitura mais firme. Nos livros completos, o coeficiente de variação do serial ficou entre 11% e 13%. Há exceções em trechos curtos: o pool de 2 threads no começo do *Don Quijote* teve coeficiente de 83%, e o serial do começo de *Dracula* teve 45%. Por isso a comparação principal usa os livros inteiros, em que a média se estabiliza.

A tabela completa, com desvio, mínimo, máximo, speedup e eficiência, está em `resultados/tabela_resumo.md`. Cada repetição está em `resultados/execucoes.csv`. A janela Swing, com a tabela e os mesmos gráficos, abre com `executar.bat ui`.

## Conclusão

Para estes livros, a CPU paralela compensa a partir de algumas centenas de milhares de caracteres, com 4 ou 8 threads. Doze threads nesta CPU híbrida não melhoraram o tempo. A GPU integrada foi a opção mais rápida nos três textos completos, com speedup de cerca de 1,8 a 2,0 em relação ao serial. O ganho é real e moderado, porque a contagem de palavras lê muita memória e faz pouca conta.

Em textos curtos, o laço serial é a escolha segura. O pool de threads paga a criação das threads antes de dividir um trabalho que já termina em poucos milissegundos.

Os três métodos concordaram em todas as contagens. Os CSV e os gráficos permitem repetir a comparação em outra máquina: o número de threads acompanha os processadores lógicos disponíveis.

## Como executar e onde está a biblioteca

A única biblioteca externa é a **JOCL 2.0.4**. Ela já está no projeto, neste caminho:

`lib/jocl-2.0.4.jar`

O JAR contém a DLL nativa do Windows. Não é preciso copiar a DLL para outra pasta. Se o arquivo for apagado, baixe de novo

https://repo1.maven.org/maven2/org/jocl/jocl/2.0.4/jocl-2.0.4.jar

e salve exatamente em `lib/jocl-2.0.4.jar`.

Também é preciso o JDK 17 ou mais novo, com `java` e `javac` no PATH, e o driver da placa de vídeo com OpenCL. No Windows, isso aparece como `C:\Windows\System32\OpenCL.dll`. Nesta máquina a GPU usada foi a Intel UHD Graphics.

Na pasta do projeto, dê dois cliques em `executar.bat` ou rode no terminal:

```text
executar.bat
executar.bat demo
executar.bat demo amostras\Dracula-165307.txt the
executar.bat ui
```

`executar.bat` compila e roda o benchmark. `demo` imprime as três linhas de contagem e tempo para um arquivo e uma palavra. `ui` abre os gráficos em Swing. O `pom.xml` existe para quem quiser usar Maven; o caminho suportado na correção é o `executar.bat`, porque ele aponta para o JAR que já está em `lib`.

## Referências

- AMD, ARM, Intel, NVIDIA e Khronos Group. *The OpenCL Specification*, versão 1.2. Khronos Group.
- Amdahl, Gene M. Validity of the Single Processor Approach to Achieving Large Scale Computing Capabilities. *AFIPS Conference Proceedings*, 1967.
- Hutter, Marco. JOCL: Java bindings for OpenCL, versão 2.0.4. Disponível em: http://www.jocl.org/
- Oracle. *java.util.concurrent*, documentação do `ExecutorService`. Java SE.
- Project Gutenberg. *Don Quijote*, *Dracula* e *Moby Dick; Or, The Whale*. Textos usados como amostras.

## Anexos

Os códigos ficam em `src/br/computacao/paralela/analise/`. Os três métodos estão em `Contadores.java`. A regra da palavra está em `RegrasTexto.java`. A GPU está em `MotorGpu.java` e no kernel `opencl/contar_palavras.cl`. O teste, o CSV e os gráficos estão em `Benchmark.java`, `ExportadorCsv.java`, `Graficos.java` e `JanelaResultados.java`.

```java
public static Resultado serialCpu(String texto, String palavra) {
    long inicio = System.nanoTime();
    int[] codigos = RegrasTexto.codigos(texto);
    int[] alvo = RegrasTexto.codigosPalavra(palavra);
    long ocorrencias = RegrasTexto.contarFaixa(codigos, alvo, 0, codigos.length);
    long fim = System.nanoTime();
    return new Resultado("SerialCPU", ocorrencias, fim - inicio, 1, "CPU serial");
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

public static Resultado parallelGpu(String texto, String palavra) {
    MotorGpu gpu = MotorGpu.obter();
    return gpu.contar(texto, palavra, gpu.workgroupPadrao());
}
```

O kernel OpenCL marca 1 quando uma palavra começa na posição do work-item e coincide com o alvo. O código completo está em `opencl/contar_palavras.cl`.

Link do projeto no GitHub: https://github.com/claraandrade20/Analise_Algparalelismo
