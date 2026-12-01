package MCD.consistency.decision;

import MCD.Ranker;
import MCD.consistency.*;
import MCD.consistency.experiments.ResearchMetrics;

import java.util.*;

/**
 * Exact scale binding and invocation of the legacy computation, without mutating its global settings.
 */
public final class CoggerYuAdapter {
    public static final String ID = "COGGER_YU_ORIGINAL";

    public record Binding(int i, int j, double comparison, int answer, double reconstructed) {
    }

    public record Result(PairwiseComparisonMatrix matrix, List<List<Double>> upperComparisons, List<Binding> bindings,
                         List<Double> weights, List<List<Double>> nativeUtilities, WeightedRanking.Result commonRanking,
                         WeightedRanking.Result nativeRanking, double ci, double k, int differingComparisons,
                         double deviationD) {
        public Result {
            upperComparisons = upperComparisons.stream().map(List::copyOf).toList();
            bindings = List.copyOf(bindings);
            weights = List.copyOf(weights);
            nativeUtilities = nativeUtilities.stream().map(List::copyOf).toList();
        }
    }

    public static int answer(double ratio) {
        // Binary powers in the original P=2 scale are exactly representable. No rounding/tolerance mapping.
        for (int answer = 1; answer <= 9; answer++)
            if (Double.compare(ratio, Math.pow(2, 5 - answer)) == 0) return answer;
        throw new IllegalArgumentException("Cogger–Yu: соседнее сравнение " + ratio + " точно не представимо в шкале 2^(5-answer), answer=1..9. Округление не применяется; уберите --include-cogger-yu для четырёх сценариев.");
    }

    public Result calculate(PairwiseComparisonMatrix original, AlternativeTable table, List<List<Double>> normalized) {
        if (original.size() != table.criterionCount())
            throw new IllegalArgumentException("Cogger–Yu: число критериев не совпадает с МПС");
        int n = original.size(), m = table.alternativeCount();
        var bindings = new ArrayList<Binding>();
        var answers = new Integer[n - 1];
        for (int i = 0; i < n - 1; i++) {
            try {
                answers[i] = answer(original.get(i, i + 1));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Пара критериев " + (i + 1) + "," + (i + 2) + ": " + ex.getMessage(), ex);
            }
            bindings.add(new Binding(i, i + 1, original.get(i, i + 1), answers[i], Math.pow(2, 5 - answers[i])));
        }
        var data = new Double[m][n];
        for (int i = 0; i < m; i++) for (int j = 0; j < n; j++) data[i][j] = table.get(i, j);
        var optimization = new Integer[n];
        for (int j = 0; j < n; j++) optimization[j] = table.directions().get(j) == Direction.MAX ? 0 : 1;
        // This is the actual full legacy path: criterion weights, object weights, optimization, final multiplication.
        var computation = Ranker.computeCoggerYu(data, table.criteria().toArray(String[]::new), answers, optimization, 2, false);
        double[][] upper = computation.upperComparisons(), full = new double[n][n];
        int differing = 0;
        for (int i = 0; i < n; i++) {
            full[i][i] = 1;
            for (int j = i + 1; j < n; j++) {
                if (!Double.isFinite(upper[i][j]) || upper[i][j] <= 0 || !Double.isFinite(1 / upper[i][j]) || 1 / upper[i][j] <= 0)
                    throw new ArithmeticException("Cogger–Yu: переполнение/потеря положительности аналитического сравнения " + i + "," + j);
                full[i][j] = upper[i][j];
                full[j][i] = 1 / upper[i][j];
                if (Double.compare(full[i][j], original.get(i, j)) != 0) differing++;
            }
        }
        var matrix = new PairwiseComparisonMatrix(full); // Analytical ONLY. Never feeds back to Ranker.
        var weights = Arrays.stream(computation.criterionWeights()).boxed().toList();
        for (double w : weights)
            if (!Double.isFinite(w) || w <= 0)
                throw new ArithmeticException("Cogger–Yu: неконечные или неположительные веса");
        var common = new WeightedRanking().rank(table, normalized, weights);
        double[][] byCriterion = computation.criterionUtilities();
        var utilities = new ArrayList<List<Double>>();
        for (int i = 0; i < m; i++) {
            var row = new ArrayList<Double>();
            for (int j = 0; j < n; j++) {
                double x = byCriterion[j][i];
                if (!Double.isFinite(x))
                    throw new ArithmeticException("Cogger–Yu: неконечные нормализованные значения");
                row.add(x);
            }
            utilities.add(row);
        }
        var nativeRank = nativeRanking(table, computation.scores());
        return new Result(matrix, Arrays.stream(upper).map(row -> Arrays.stream(row).boxed().toList()).toList(), bindings,
                weights, utilities, common, nativeRank, ConsistencyMetrics.saatyIndex(matrix), ConsistencyMetrics.koczkodajIndex(matrix).value(), differing, ResearchMetrics.logDeviation(original, matrix));
    }

    private static WeightedRanking.Result nativeRanking(AlternativeTable table, double[] scores) {
        var indices = new ArrayList<Integer>();
        for (int i = 0; i < scores.length; i++) {
            if (!Double.isFinite(scores[i])) throw new ArithmeticException("Cogger–Yu: неконечные итоговые баллы");
            indices.add(i);
        }
        // Original prints g1..gm scores, not a sorted list. Sorting here is an explicitly derived presentation.
        indices.sort(Comparator.<Integer>comparingDouble(i -> scores[i]).reversed().thenComparingInt(i -> i));
        var entries = new ArrayList<WeightedRanking.Entry>();
        int[] ranks = new int[scores.length];
        for (int r = 0; r < indices.size(); r++) {
            int i = indices.get(r);
            ranks[i] = r + 1;
            entries.add(new WeightedRanking.Entry(r + 1, i, table.alternatives().get(i), scores[i]));
        }
        return new WeightedRanking.Result(Arrays.stream(scores).boxed().toList(), Arrays.stream(ranks).boxed().toList(), entries, entries.get(0).alternative());
    }
}
