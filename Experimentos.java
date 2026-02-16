import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;

public class Experimentos {

    static class Resultado {
        String heuristica;
        int n;
        int m;
        int replicacao;
        double tempo;
        long iteracoes;
        long valor;
        String parametro;

        public Resultado(String heuristica, int n, int m, int replicacao, double tempo, long iteracoes, long valor, String parametro) {
            this.heuristica = heuristica;
            this.n = n;
            this.m = m;
            this.replicacao = replicacao;
            this.tempo = tempo;
            this.iteracoes = iteracoes;
            this.valor = valor;
            this.parametro = parametro;
        }
    }

    public static void main(String[] args) {
        int[] maquinas = {10, 20, 50};
        double[] rs = {1.5, 2.0};
        int numReplicacoes = 10;
        double[] alphas = {0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9};

        List<Resultado> resultados = new ArrayList<>();

        System.out.println("Iniciando experimentos...");
        long inicioTotal = System.currentTimeMillis();

        for (int mVal : maquinas) {
            for (double r : rs) {
                int n = (int) Math.pow(mVal, r);
                System.out.printf("Executando para m=%d, n=%d...%n", mVal, n);

                for (int rep = 1; rep <= numReplicacoes; rep++) {
                    // Seed baseada nos parametros para reprodutibilidade
                    long seed = mVal * 10000L + (long)(r * 1000) + rep;
                    Random rng = new Random(seed);
                    
                    int[] tempos = BuscaLocalMonotona.gerarTempos(n, rng);
                    int[] alocacaoInicial = BuscaLocalMonotona.gerarAlocacaoInicial(n, mVal, rng);

                    // --- Busca Local Monotona (Melhor Melhora) ---
                    long t0 = System.nanoTime();
                    long[] resMonotona = BuscaLocalMonotona.buscaLocalMelhorMelhora(n, mVal, tempos, alocacaoInicial);
                    double tempoMonotona = (System.nanoTime() - t0) / 1e9;
                    
                    resultados.add(new Resultado("melhor_melhora", n, mVal, rep, tempoMonotona, resMonotona[1], resMonotona[0], "NA"));

                    // --- Busca Local Monotona (Primeira Melhora) ---
                    t0 = System.nanoTime();
                    long[] resPrimeira = BuscaLocalMonotona.buscaLocalPrimeiraMelhora(n, mVal, tempos, alocacaoInicial);
                    double tempoPrimeira = (System.nanoTime() - t0) / 1e9;

                    resultados.add(new Resultado("primeira_melhora", n, mVal, rep, tempoPrimeira, resPrimeira[1], resPrimeira[0], "NA"));

                    // --- Busca Local Nao-Monotona (Randomizada) ---
                    for (double alpha : alphas) {
                        // Resetar RNG para garantir consistencia interna se necessario, 
                        // mas aqui queremos variar a semente do algoritmo randomizado
                        long seedAlgo = seed * 1000L + Math.round(alpha * 100);
                        Random rngAlgo = new Random(seedAlgo);
                        
                        t0 = System.nanoTime();
                        long[] resRandom = BuscaLocalNaoMonotona.blmRandomizada(n, mVal, tempos, alocacaoInicial, alpha, rngAlgo);
                        double tempoRandom = (System.nanoTime() - t0) / 1e9;

                        resultados.add(new Resultado("randomizada", n, mVal, rep, tempoRandom, resRandom[1], resRandom[0], String.format(Locale.US, "%.1f", alpha)));
                    }
                }
            }
        }

        long fimTotal = System.currentTimeMillis();
        System.out.printf("Experimentos concluidos em %.2f segundos.%n", (fimTotal - inicioTotal) / 1000.0);

        // Salvar em CSV
        salvarCSV(resultados, "resultados.csv");

        // Analise dos resultados
        analisarResultados(resultados);
    }

    private static void salvarCSV(List<Resultado> resultados, String filename) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            pw.println("heuristica,n,m,replicacao,tempo,iteracoes,valor,parametro");
            for (Resultado r : resultados) {
                pw.printf(Locale.US, "%s,%d,%d,%d,%.4f,%d,%d,%s%n",
                        r.heuristica, r.n, r.m, r.replicacao, r.tempo, r.iteracoes, r.valor, r.parametro);
            }
            System.out.println("Resultados salvos em " + filename);
        } catch (IOException e) {
            System.err.println("Erro ao salvar arquivo: " + e.getMessage());
        }
    }

    private static void analisarResultados(List<Resultado> resultados) {
        System.out.println("=== ANALISE DOS RESULTADOS ===");

        Map<String, Double> tempoTotal = new HashMap<>();
        Map<String, Long> iterTotal = new HashMap<>();
        Map<String, Integer> count = new HashMap<>();

        for (Resultado r : resultados) {
            tempoTotal.put(r.heuristica, tempoTotal.getOrDefault(r.heuristica, 0.0) + r.tempo);
            iterTotal.put(r.heuristica, iterTotal.getOrDefault(r.heuristica, 0L) + r.iteracoes);
            count.put(r.heuristica, count.getOrDefault(r.heuristica, 0) + 1);
        }

        System.out.println("1. Media de Iteracoes:");
        for (String h : count.keySet()) {
            System.out.printf("   %s: %.2f%n", h, (double) iterTotal.get(h) / count.get(h));
        }

        System.out.println("\n2. Media de Tempo (s):");
        for (String h : count.keySet()) {
            System.out.printf("   %s: %.4f%n", h, tempoTotal.get(h) / count.get(h));
        }

        // 3. Qualidade dos Resultados (Menor makespan)
        // Comparar pareado por instancia (n, m, replicacao)
        Map<String, Long> melhorRandomPorInstancia = new HashMap<>();
        Map<String, Long> melhorMelhoraPorInstancia = new HashMap<>();
        Map<String, Long> primeiraMelhoraPorInstancia = new HashMap<>();

        for (Resultado r : resultados) {
            String chave = r.n + "-" + r.m + "-" + r.replicacao;
            if (r.heuristica.equals("melhor_melhora")) {
                melhorMelhoraPorInstancia.put(chave, r.valor);
            } else if (r.heuristica.equals("primeira_melhora")) {
                primeiraMelhoraPorInstancia.put(chave, r.valor);
            } else if (r.heuristica.equals("randomizada")) {
                if (!melhorRandomPorInstancia.containsKey(chave) || r.valor < melhorRandomPorInstancia.get(chave)) {
                    melhorRandomPorInstancia.put(chave, r.valor);
                }
            }
        }

        long somaMM = 0, somaPM = 0, somaRand = 0;
        for (Long val : melhorMelhoraPorInstancia.values()) somaMM += val;
        for (Long val : primeiraMelhoraPorInstancia.values()) somaPM += val;
        for (Long val : melhorRandomPorInstancia.values()) somaRand += val;

        System.out.println("\n3. Qualidade dos Resultados (Soma dos Makespans - Menor eh melhor):");
        System.out.printf("   Melhor Melhora: %d%n", somaMM);
        System.out.printf("   Primeira Melhora: %d%n", somaPM);
        System.out.printf("   Randomizada (Melhor): %d%n", somaRand);

        // 4. Analise de parametros para Randomizada
        Map<String, Long> somaQualidadeAlpha = new HashMap<>();
        Map<String, Double> somaTempoAlpha = new HashMap<>();
        Map<String, Integer> countAlpha = new HashMap<>();

        for (Resultado r : resultados) {
            if (r.heuristica.equals("randomizada")) {
                somaQualidadeAlpha.put(r.parametro, somaQualidadeAlpha.getOrDefault(r.parametro, 0L) + r.valor);
                somaTempoAlpha.put(r.parametro, somaTempoAlpha.getOrDefault(r.parametro, 0.0) + r.tempo);
                countAlpha.put(r.parametro, countAlpha.getOrDefault(r.parametro, 0) + 1);
            }
        }

        System.out.println("\n4. Analise por Parametro (Alpha) na Randomizada:");
        List<String> alphasOrdenados = new ArrayList<>(countAlpha.keySet());
        Collections.sort(alphasOrdenados);

        for (String alpha : alphasOrdenados) {
            double mediaQualidade = (double) somaQualidadeAlpha.get(alpha) / countAlpha.get(alpha);
            double mediaTempo = somaTempoAlpha.get(alpha) / countAlpha.get(alpha);
            System.out.printf("   Alpha %s: Makespan Medio = %.2f, Tempo Medio = %.5fs%n", alpha, mediaQualidade, mediaTempo);
        }
    }
}
