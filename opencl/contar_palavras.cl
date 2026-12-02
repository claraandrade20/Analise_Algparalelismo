// Conta ocorrencias de uma palavra inteira.
// Cada work-item olha um indice do texto. Se uma palavra comeca ali e
// coincide com o alvo, contribui com 1. A soma do grupo vai para parciais.
//
// A regra de letra/digito e de minuscula precisa ser a mesma de RegrasTexto.java
// (ASCII e Latin-1, suficiente para portugues).

int minusculo(int c) {
    if (c >= 65 && c <= 90) {
        return c + 32;
    }
    if ((c >= 192 && c <= 214) || (c >= 216 && c <= 222)) {
        return c + 32;
    }
    return c;
}

int eh_palavra(int c) {
    int l = minusculo(c);
    if (l >= 97 && l <= 122) return 1;
    if (l >= 48 && l <= 57) return 1;
    if (l >= 224 && l <= 246) return 1;
    if (l >= 248 && l <= 255) return 1;
    return 0;
}

__kernel void contar_palavras(
    __global const int *texto,
    const int n,
    __global const int *alvo,
    const int m,
    __global int *parciais,
    __local int *reducao)
{
    int gid = get_global_id(0);
    int lid = get_local_id(0);
    int grupo = get_local_size(0);
    int conta = 0;

    if (gid < n && eh_palavra(texto[gid]) && (gid == 0 || !eh_palavra(texto[gid - 1]))) {
        if (m > 0 && gid + m <= n) {
            int ok = 1;
            for (int k = 0; k < m; k++) {
                if (!eh_palavra(texto[gid + k]) || minusculo(texto[gid + k]) != alvo[k]) {
                    ok = 0;
                    break;
                }
            }
            if (ok && (gid + m == n || !eh_palavra(texto[gid + m]))) {
                conta = 1;
            }
        }
    }

    reducao[lid] = conta;
    barrier(CLK_LOCAL_MEM_FENCE);

    // grupo e potencia de 2; todas as threads executam o mesmo numero de barreiras
    for (int deslocamento = grupo >> 1; deslocamento > 0; deslocamento >>= 1) {
        if (lid < deslocamento) {
            reducao[lid] += reducao[lid + deslocamento];
        }
        barrier(CLK_LOCAL_MEM_FENCE);
    }

    if (lid == 0) {
        parciais[get_group_id(0)] = reducao[0];
    }
}
