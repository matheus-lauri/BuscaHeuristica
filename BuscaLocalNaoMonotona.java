import java.util.Random;

/**
 * Busca Local Nao-Monotona - BLM Randomizada
 * Problema: Distribuicao de tarefas em maquinas paralelas (minimizar makespan)
 */
public class BuscaLocalNaoMonotona {

    /**
     * BLM Randomizada.
     * Utiliza funcoes auxiliares de BuscaLocalMonotona para evitar duplicacao de codigo.
     * 
     * Retorna array {melhorMakespan, iteracoes}.
     */
    static long[] blmRandomizada(int n, int m, int[] tempos, int[] alocacaoInicial, double alpha, Random rng) {
        int[] alocacao = alocacaoInicial.clone();
        int[] cargas = BuscaLocalMonotona.calcularCargas(alocacao, tempos, n, m);

        int melhorMakespan = BuscaLocalMonotona.makespan(cargas);
        long iteracoes = 0;
        int semMelhora = 0;

        while (semMelhora < 1000) {
            iteracoes++;

            if (rng.nextDouble() < alpha) {
                // === CAMINHADA ALEATORIA ===
                int tarefa = rng.nextInt(n);
                int maqAtual = alocacao[tarefa];
                int novaMaq = rng.nextInt(m - 1);
                if (novaMaq >= maqAtual) novaMaq++;

                cargas[maqAtual] -= tempos[tarefa];
                cargas[novaMaq] += tempos[tarefa];
                alocacao[tarefa] = novaMaq;

            } else {
                // === MELHOR VIZINHO (Melhor Melhora da maquina critica) ===
                int critica = 0;
                for (int j = 1; j < m; j++) {
                    if (cargas[j] > cargas[critica]) critica = j;
                }
                int makespanAtual = cargas[critica];

                int max1Carga = -1, max1Idx = -1, max2Carga = -1;
                for (int j = 0; j < m; j++) {
                    if (j == critica) continue;
                    if (cargas[j] > max1Carga) {
                        max2Carga = max1Carga;
                        max1Carga = cargas[j];
                        max1Idx = j;
                    } else if (cargas[j] > max2Carga) {
                        max2Carga = cargas[j];
                    }
                }

                int melhorTarefa = -1;
                int melhorDestino = -1;
                int melhorMs = makespanAtual;

                for (int i = 0; i < n; i++) {
                    if (alocacao[i] != critica) continue;

                    for (int destino = 0; destino < m; destino++) {
                        if (destino == critica) continue;

                        int maxInalteradas = (destino == max1Idx) ? max2Carga : max1Carga;
                        int novaCrit = cargas[critica] - tempos[i];
                        int novaDest = cargas[destino] + tempos[i];
                        int novoMs = Math.max(Math.max(novaCrit, novaDest), maxInalteradas);

                        if (novoMs < melhorMs) {
                            melhorMs = novoMs;
                            melhorTarefa = i;
                            melhorDestino = destino;
                        }
                    }
                }

                if (melhorTarefa >= 0) {
                    cargas[critica] -= tempos[melhorTarefa];
                    cargas[melhorDestino] += tempos[melhorTarefa];
                    alocacao[melhorTarefa] = melhorDestino;
                }
            }

            int makespanCorrente = BuscaLocalMonotona.makespan(cargas);
            if (makespanCorrente < melhorMakespan) {
                melhorMakespan = makespanCorrente;
                semMelhora = 0;
            } else {
                semMelhora++;
            }
        }

        return new long[]{melhorMakespan, iteracoes};
    }
}