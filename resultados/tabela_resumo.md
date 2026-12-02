# Resumo estatístico

Média e desvio padrão amostral de 5 execuções. O speedup é a média serial dividida pela média do método, no mesmo arquivo.

| Método | Arquivo | Threads | Ocorrências | Média (ms) | Desvio (ms) | CV (%) | Speedup | Eficiência |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| SerialCPU | DonQuixote-388208.txt (pequeno) | 1 | 1866 | 2,95 | 0,16 | 5,49 | 1,00 | 1,00 |
| ParallelCPU | DonQuixote-388208.txt (pequeno) | 1 | 1866 | 3,37 | 0,31 | 9,22 | 0,88 | 0,88 |
| ParallelCPU | DonQuixote-388208.txt (pequeno) | 2 | 1866 | 9,31 | 7,72 | 82,87 | 0,32 | 0,16 |
| ParallelCPU | DonQuixote-388208.txt (pequeno) | 4 | 1866 | 7,34 | 4,46 | 60,73 | 0,40 | 0,10 |
| ParallelCPU | DonQuixote-388208.txt (pequeno) | 8 | 1866 | 5,32 | 1,81 | 33,99 | 0,55 | 0,07 |
| ParallelCPU | DonQuixote-388208.txt (pequeno) | 12 | 1866 | 5,89 | 2,01 | 34,07 | 0,50 | 0,04 |
| ParallelGPU | DonQuixote-388208.txt (pequeno) | 256 | 1866 | 3,08 | 0,91 | 29,41 | 0,96 | — |
| SerialCPU | DonQuixote-388208.txt (medio) | 1 | 6012 | 8,28 | 1,05 | 12,62 | 1,00 | 1,00 |
| ParallelCPU | DonQuixote-388208.txt (medio) | 1 | 6012 | 9,87 | 0,89 | 9,05 | 0,84 | 0,84 |
| ParallelCPU | DonQuixote-388208.txt (medio) | 2 | 6012 | 6,94 | 0,94 | 13,50 | 1,19 | 0,60 |
| ParallelCPU | DonQuixote-388208.txt (medio) | 4 | 6012 | 5,54 | 1,46 | 26,33 | 1,49 | 0,37 |
| ParallelCPU | DonQuixote-388208.txt (medio) | 8 | 6012 | 5,41 | 0,95 | 17,64 | 1,53 | 0,19 |
| ParallelCPU | DonQuixote-388208.txt (medio) | 12 | 6012 | 5,50 | 0,91 | 16,56 | 1,50 | 0,13 |
| ParallelGPU | DonQuixote-388208.txt (medio) | 256 | 6012 | 4,52 | 1,01 | 22,26 | 1,83 | — |
| SerialCPU | DonQuixote-388208.txt (grande) | 1 | 20769 | 26,99 | 2,88 | 10,68 | 1,00 | 1,00 |
| ParallelCPU | DonQuixote-388208.txt (grande) | 1 | 20769 | 26,07 | 2,62 | 10,07 | 1,04 | 1,04 |
| ParallelCPU | DonQuixote-388208.txt (grande) | 2 | 20769 | 18,04 | 0,97 | 5,40 | 1,50 | 0,75 |
| ParallelCPU | DonQuixote-388208.txt (grande) | 4 | 20769 | 15,87 | 1,47 | 9,25 | 1,70 | 0,43 |
| ParallelCPU | DonQuixote-388208.txt (grande) | 8 | 20769 | 15,17 | 0,71 | 4,70 | 1,78 | 0,22 |
| ParallelCPU | DonQuixote-388208.txt (grande) | 12 | 20769 | 17,49 | 2,30 | 13,15 | 1,54 | 0,13 |
| ParallelGPU | DonQuixote-388208.txt (grande) | 64 | 20769 | 14,99 | 1,38 | 9,21 | 1,80 | — |
| ParallelGPU | DonQuixote-388208.txt (grande) | 128 | 20769 | 15,97 | 1,32 | 8,26 | 1,69 | — |
| ParallelGPU | DonQuixote-388208.txt (grande) | 256 | 20769 | 14,90 | 1,05 | 7,04 | 1,81 | — |
| SerialCPU | Dracula-165307.txt (pequeno) | 1 | 2194 | 5,89 | 2,67 | 45,38 | 1,00 | 1,00 |
| ParallelCPU | Dracula-165307.txt (pequeno) | 1 | 2194 | 4,22 | 0,49 | 11,51 | 1,40 | 1,40 |
| ParallelCPU | Dracula-165307.txt (pequeno) | 2 | 2194 | 3,38 | 1,18 | 34,88 | 1,74 | 0,87 |
| ParallelCPU | Dracula-165307.txt (pequeno) | 4 | 2194 | 2,89 | 0,54 | 18,82 | 2,04 | 0,51 |
| ParallelCPU | Dracula-165307.txt (pequeno) | 8 | 2194 | 3,78 | 0,69 | 18,18 | 1,56 | 0,19 |
| ParallelCPU | Dracula-165307.txt (pequeno) | 12 | 2194 | 3,56 | 1,42 | 39,98 | 1,66 | 0,14 |
| ParallelGPU | Dracula-165307.txt (pequeno) | 256 | 2194 | 2,12 | 0,67 | 31,47 | 2,78 | — |
| SerialCPU | Dracula-165307.txt (medio) | 1 | 5547 | 8,17 | 0,76 | 9,33 | 1,00 | 1,00 |
| ParallelCPU | Dracula-165307.txt (medio) | 1 | 5547 | 8,10 | 0,48 | 5,98 | 1,01 | 1,01 |
| ParallelCPU | Dracula-165307.txt (medio) | 2 | 5547 | 6,43 | 1,84 | 28,62 | 1,27 | 0,64 |
| ParallelCPU | Dracula-165307.txt (medio) | 4 | 5547 | 4,98 | 0,53 | 10,67 | 1,64 | 0,41 |
| ParallelCPU | Dracula-165307.txt (medio) | 8 | 5547 | 4,98 | 0,46 | 9,16 | 1,64 | 0,21 |
| ParallelCPU | Dracula-165307.txt (medio) | 12 | 5547 | 5,77 | 1,19 | 20,68 | 1,42 | 0,12 |
| ParallelGPU | Dracula-165307.txt (medio) | 256 | 5547 | 4,43 | 0,73 | 16,44 | 1,85 | — |
| SerialCPU | Dracula-165307.txt (grande) | 1 | 8104 | 10,37 | 1,26 | 12,16 | 1,00 | 1,00 |
| ParallelCPU | Dracula-165307.txt (grande) | 1 | 8104 | 11,02 | 0,49 | 4,41 | 0,94 | 0,94 |
| ParallelCPU | Dracula-165307.txt (grande) | 2 | 8104 | 8,76 | 1,36 | 15,48 | 1,18 | 0,59 |
| ParallelCPU | Dracula-165307.txt (grande) | 4 | 8104 | 6,93 | 0,67 | 9,65 | 1,50 | 0,37 |
| ParallelCPU | Dracula-165307.txt (grande) | 8 | 8104 | 8,82 | 1,24 | 14,08 | 1,18 | 0,15 |
| ParallelCPU | Dracula-165307.txt (grande) | 12 | 8104 | 7,72 | 1,01 | 13,04 | 1,34 | 0,11 |
| ParallelGPU | Dracula-165307.txt (grande) | 64 | 8104 | 5,10 | 0,68 | 13,41 | 2,03 | — |
| ParallelGPU | Dracula-165307.txt (grande) | 128 | 8104 | 6,23 | 1,32 | 21,15 | 1,67 | — |
| ParallelGPU | Dracula-165307.txt (grande) | 256 | 8104 | 5,61 | 1,12 | 19,96 | 1,85 | — |
| SerialCPU | MobyDick-217452.txt (pequeno) | 1 | 2056 | 2,21 | 0,39 | 17,65 | 1,00 | 1,00 |
| ParallelCPU | MobyDick-217452.txt (pequeno) | 1 | 2056 | 2,86 | 0,25 | 8,66 | 0,77 | 0,77 |
| ParallelCPU | MobyDick-217452.txt (pequeno) | 2 | 2056 | 2,22 | 0,31 | 13,91 | 1,00 | 0,50 |
| ParallelCPU | MobyDick-217452.txt (pequeno) | 4 | 2056 | 2,16 | 0,23 | 10,67 | 1,02 | 0,26 |
| ParallelCPU | MobyDick-217452.txt (pequeno) | 8 | 2056 | 2,64 | 0,92 | 34,73 | 0,84 | 0,10 |
| ParallelCPU | MobyDick-217452.txt (pequeno) | 12 | 2056 | 3,44 | 0,28 | 8,06 | 0,64 | 0,05 |
| ParallelGPU | MobyDick-217452.txt (pequeno) | 256 | 2056 | 1,56 | 0,23 | 14,81 | 1,42 | — |
| SerialCPU | MobyDick-217452.txt (medio) | 1 | 6543 | 6,40 | 0,64 | 10,04 | 1,00 | 1,00 |
| ParallelCPU | MobyDick-217452.txt (medio) | 1 | 6543 | 6,97 | 0,55 | 7,84 | 0,92 | 0,92 |
| ParallelCPU | MobyDick-217452.txt (medio) | 2 | 6543 | 6,08 | 0,91 | 14,96 | 1,05 | 0,53 |
| ParallelCPU | MobyDick-217452.txt (medio) | 4 | 6543 | 5,68 | 0,56 | 9,86 | 1,13 | 0,28 |
| ParallelCPU | MobyDick-217452.txt (medio) | 8 | 6543 | 6,14 | 0,47 | 7,62 | 1,04 | 0,13 |
| ParallelCPU | MobyDick-217452.txt (medio) | 12 | 6543 | 7,31 | 1,36 | 18,57 | 0,88 | 0,07 |
| ParallelGPU | MobyDick-217452.txt (medio) | 256 | 6543 | 4,38 | 0,49 | 11,23 | 1,46 | — |
| SerialCPU | MobyDick-217452.txt (grande) | 1 | 14727 | 15,32 | 2,04 | 13,30 | 1,00 | 1,00 |
| ParallelCPU | MobyDick-217452.txt (grande) | 1 | 14727 | 15,47 | 1,18 | 7,62 | 0,99 | 0,99 |
| ParallelCPU | MobyDick-217452.txt (grande) | 2 | 14727 | 11,56 | 0,56 | 4,85 | 1,33 | 0,66 |
| ParallelCPU | MobyDick-217452.txt (grande) | 4 | 14727 | 10,42 | 0,98 | 9,36 | 1,47 | 0,37 |
| ParallelCPU | MobyDick-217452.txt (grande) | 8 | 14727 | 9,89 | 1,30 | 13,10 | 1,55 | 0,19 |
| ParallelCPU | MobyDick-217452.txt (grande) | 12 | 14727 | 12,78 | 1,58 | 12,35 | 1,20 | 0,10 |
| ParallelGPU | MobyDick-217452.txt (grande) | 64 | 14727 | 8,18 | 0,32 | 3,89 | 1,87 | — |
| ParallelGPU | MobyDick-217452.txt (grande) | 128 | 14727 | 9,64 | 1,31 | 13,55 | 1,59 | — |
| ParallelGPU | MobyDick-217452.txt (grande) | 256 | 14727 | 10,15 | 1,61 | 15,85 | 1,51 | — |

CV é o coeficiente de variação (desvio padrão / média). Eficiência = speedup / threads, apenas na CPU. Na GPU, a coluna threads é o tamanho do grupo de trabalho OpenCL.
