import java.util.Random;

/**
 * Busca Local Monotona - Melhor Melhora
 * Problema: Distribuicao de tarefas em maquinas paralelas (minimizar makespan)
 *
 * Algoritmo BL-Melhor Melhora:
 *   1. Identifica a maquina critica (maior carga)
 *   2. Avalia TODOS os movimentos possiveis de tarefas da maquina critica
 *   3. Aceita o MELHOR movimento (que mais reduz o makespan)
 *   4. Para quando nenhum movimento melhora (otimo local)
 */
public class BuscaLocalMonotona {

    // Gera tempos de processamento aleatorios entre 1 e 100
    static int[] gerarTempos(int n, Random rng) {
        int[] tempos = new int[n];
        for (int i = 0; i < n; i++) {
            tempos[i] = rng.nextInt(100) + 1;
        }
        return tempos;
    }

    // Gera alocacao inicial aleatoria de tarefas em maquinas
    static int[] gerarAlocacaoInicial(int n, int m, Random rng) {
        int[] alocacao = new int[n];
        for (int i = 0; i < n; i++) {
            alocacao[i] = rng.nextInt(m);
        }
        return alocacao;
    }

    // Calcula a carga(tempos) de cada maquina
    static int[] calcularCargas(int[] alocacao, int[] tempos, int n, int m) {
        int[] cargas = new int[m];
        for (int i = 0; i < n; i++) {
            cargas[alocacao[i]] += tempos[i];
        }
        return cargas;
    }

    // Retorna o makespan (maior carga entre todas as maquinas)
    static int makespan(int[] cargas) {
        int max = cargas[0];
        for (int i = 1; i < cargas.length; i++) {
            if (cargas[i] > max) max = cargas[i];
        }
        return max;
    }

    /**
     * Busca Local - Melhor Melhora.
     * Avalia todos os vizinhos e aceita o melhor movimento a cada iteracao.
     * Retorna array {makespan, iteracoes}.
     */
    static long[] buscaLocalMelhorMelhora(int n, int m, int[] tempos, int[] alocacaoInicial) {
        int[] alocacao = alocacaoInicial.clone();
        int[] cargas = calcularCargas(alocacao, tempos, n, m);
        long iteracoes = 0;

        while (true) {
            iteracoes++;

            // Encontrar maquina critica (maior carga)
            int critica = 0;
            for (int j = 1; j < m; j++) {
                if (cargas[j] > cargas[critica]) critica = j;
            }
            int makespanAtual = cargas[critica];

            // Pre-computar as 2 maiores cargas excluindo a maquina critica
            // para avaliar cada movimento em O(1)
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

            // Avaliar TODOS os movimentos da maquina critica e guardar o melhor
            int melhorTarefa = -1;
            int melhorDestino = -1;
            int melhorMakespan = makespanAtual; // so aceita se melhorar

            for (int i = 0; i < n; i++) {
                if (alocacao[i] != critica) continue;

                for (int destino = 0; destino < m; destino++) {
                    if (destino == critica) continue;

                    // Max das cargas inalteradas (maquinas que nao sao critica nem destino)
                    int maxInalteradas = (destino == max1Idx) ? max2Carga : max1Carga;

                    int novaCargaCritica = cargas[critica] - tempos[i];
                    int novaCargaDestino = cargas[destino] + tempos[i];
                    int novoMakespan = Math.max(Math.max(novaCargaCritica, novaCargaDestino), maxInalteradas);

                    if (novoMakespan < melhorMakespan) {
                        melhorMakespan = novoMakespan;
                        melhorTarefa = i;
                        melhorDestino = destino;
                    }
                }
            }

            if (melhorTarefa < 0) break; // Otimo local atingido (nenhum vizinho melhora)

            // Aplicar o melhor movimento encontrado
            cargas[critica] -= tempos[melhorTarefa];
            cargas[melhorDestino] += tempos[melhorTarefa];
            alocacao[melhorTarefa] = melhorDestino;
        }

        return new long[]{makespan(cargas), iteracoes};
    }

    /**
     * Busca Local - Primeira Melhora.
     * Aceita o primeiro vizinho que melhora a solucao.
     * Retorna array {makespan, iteracoes}.
     */
    static long[] buscaLocalPrimeiraMelhora(int n, int m, int[] tempos, int[] alocacaoInicial) {
        int[] alocacao = alocacaoInicial.clone();
        int[] cargas = calcularCargas(alocacao, tempos, n, m);
        long iteracoes = 0;

        while (true) {
            iteracoes++;

            // Encontrar maquina critica (maior carga)
            int critica = 0;
            for (int j = 1; j < m; j++) {
                if (cargas[j] > cargas[critica]) critica = j;
            }
            int makespanAtual = cargas[critica];

            // Pre-computar as 2 maiores cargas excluindo a maquina critica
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

            boolean melhorou = false;
            // Percorre tarefas e destinos procurando a PRIMEIRA melhora
            for (int i = 0; i < n; i++) {
                if (alocacao[i] != critica) continue;

                for (int destino = 0; destino < m; destino++) {
                    if (destino == critica) continue;

                    int maxInalteradas = (destino == max1Idx) ? max2Carga : max1Carga;
                    int novaCargaCritica = cargas[critica] - tempos[i];
                    int novaCargaDestino = cargas[destino] + tempos[i];
                    int novoMakespan = Math.max(Math.max(novaCargaCritica, novaCargaDestino), maxInalteradas);

                    if (novoMakespan < makespanAtual) {
                        // Aceita a primeira melhora encontrada
                        cargas[critica] -= tempos[i];
                        cargas[destino] += tempos[i];
                        alocacao[i] = destino;
                        melhorou = true;
                        break;
                    }
                }
                if (melhorou) break;
            }

            if (!melhorou) break; // Otimo local atingido
        }

        return new long[]{makespan(cargas), iteracoes};
    }
}
