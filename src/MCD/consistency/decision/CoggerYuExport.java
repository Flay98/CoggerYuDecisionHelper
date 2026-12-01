package MCD.consistency.decision;

import MCD.consistency.experiments.ResearchMetrics;
import com.google.gson.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Optional, explicit five-scenario schema. Old four-scenario exports remain unchanged.
 */
public final class CoggerYuExport {
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();
    public static final List<String> FILES = List.of("cogger_yu_original_matrix.csv", "cogger_yu_upper.csv", "cogger_yu_adjacent.csv",
            "cogger_yu_native_scores.csv", "cogger_yu_native_utilities.csv", "comparison.csv");

    private CoggerYuExport() {
    }

    public static JsonObject scenario(DecisionAnalysis a) {
        var c = a.coggerYu();
        var r = new JsonObject();
        r.addProperty("id", CoggerYuAdapter.ID);
        r.addProperty("status", "BUILT_FROM_ADJACENT_INPUT");
        r.addProperty("changedComparisons", c.differingComparisons());
        r.addProperty("differingComparisons", c.differingComparisons());
        r.addProperty("differenceMeaning", "Construction differences from ignored nonadjacent input; NOT consistency corrections");
        r.addProperty("expertComparisons", a.table().criterionCount() - 1);
        r.addProperty("matrixCsv", FILES.get(0));
        r.add("matrix", JSON.toJsonTree(c.matrix().toArray()));
        r.addProperty("ci", c.ci());
        r.addProperty("k", c.k());
        r.addProperty("deviationD", c.deviationD());
        r.add("weights", JSON.toJsonTree(c.weights()));
        r.add("weightChanges", JSON.toJsonTree(delta(c.weights(), a.scenarios().get(0).priorities().weights())));
        var computation = new JsonObject();
        computation.addProperty("method", "LEGACY_COGGER_YU_D_TIMES_U_ROW_SUMS");
        computation.addProperty("formula", "C=diag(1/(n-i))*U; w=normalize(C*(C*1)), i=0..n-1");
        r.add("weightComputation", computation);
        r.addProperty("normalizedAlternativesRef", "#/normalizedAlternatives");
        r.addProperty("rankingProcedure", "COGGER_YU_WEIGHTS_WITH_COMMON_COLUMN_NORMALIZATION_WEIGHTED_SUM");
        r.add("scores", JSON.toJsonTree(c.commonRanking().scores()));
        r.add("scoreChanges", JSON.toJsonTree(delta(c.commonRanking().scores(), a.scenarios().get(0).ranking().scores())));
        r.add("ranksByAlternative", JSON.toJsonTree(c.commonRanking().ranks()));
        var positions = new ArrayList<Integer>();
        for (int i = 0; i < a.table().alternativeCount(); i++)
            positions.add(c.commonRanking().ranks().get(i) - a.scenarios().get(0).ranking().ranks().get(i));
        r.add("positionChanges", JSON.toJsonTree(positions));
        r.add("ranking", JSON.toJsonTree(c.commonRanking().ranking()));
        r.addProperty("winner", c.commonRanking().winner());
        r.add("correction", JsonNull.INSTANCE);
        return r;
    }

    public static JsonObject details(DecisionAnalysis a) {
        var c = a.coggerYu();
        var r = new JsonObject();
        r.addProperty("preferenceBase", 2);
        r.addProperty("scaleFormula", "2^(5-answer), integer answer in [1,9]; exact equality required");
        r.add("adjacentInputs", JSON.toJsonTree(c.bindings()));
        r.add("upperComparisons", JSON.toJsonTree(c.upperComparisons()));
        r.addProperty("upperConstruction", "U[j,i]=U[j,i-1]*U[j+1,i] for j<i-1; zero lower triangle; original recurrence retained");
        var ignored = new JsonArray();
        for (int i = 0; i < a.input().matrix().size(); i++)
            for (int j = i + 2; j < a.input().matrix().size(); j++) {
                var p = new JsonObject();
                p.addProperty("i", i);
                p.addProperty("j", j);
                p.addProperty("unavailableInput", a.input().matrix().get(i, j));
                p.addProperty("constructed", c.matrix().get(i, j));
                ignored.add(p);
            }
        r.add("nonadjacentComparisonsNotRead", ignored);
        r.addProperty("analyticMatrixPurpose", "Reciprocal completion for diagnostics only; never supplied back to Ranker");
        r.addProperty("nativeProcedure", "Original object upper ratios -> diagonal scaling -> row-sum multiplication -> VerticalNormalize -> optimization -> final multiplication");
        r.add("nativeNormalizedAlternatives", JSON.toJsonTree(c.nativeUtilities()));
        r.add("nativeScores", JSON.toJsonTree(c.nativeRanking().scores()));
        r.add("nativeRanksByAlternative", JSON.toJsonTree(c.nativeRanking().ranks()));
        r.add("nativeRanking", JSON.toJsonTree(c.nativeRanking().ranking()));
        r.addProperty("nativeWinner", c.nativeRanking().winner());
        r.addProperty("nativeRankingNote", "Original application prints g1..gm scores with six decimals; displayed ordering is derived by descending full-precision scores, exact ties keep input order");
        r.addProperty("minimizationWarning", "Legacy MIN normalization may yield negative utilities; preserved and exported without clipping");
        return r;
    }

    static List<Double> delta(List<Double> values, List<Double> baseline) {
        var d = new ArrayList<Double>();
        for (int i = 0; i < values.size(); i++) d.add(values.get(i) - baseline.get(i));
        return d;
    }

    static void appendCommonCsv(DecisionAnalysis a, StringBuilder weights, StringBuilder scores, StringBuilder ranks) {
        var c = a.coggerYu();
        var original = a.scenarios().get(0);
        for (int j = 0; j < a.table().criterionCount(); j++)
            weights.append(CoggerYuAdapter.ID).append(',').append(a.table().criteria().get(j)).append(',').append(a.table().directions().get(j)).append(',').append(c.weights().get(j)).append(',').append(c.weights().get(j) - original.priorities().weights().get(j)).append('\n');
        for (int i = 0; i < a.table().alternativeCount(); i++) {
            String name = a.table().alternatives().get(i);
            int position = c.commonRanking().ranks().get(i), before = original.ranking().ranks().get(i);
            scores.append(CoggerYuAdapter.ID).append(',').append(name).append(',').append(c.commonRanking().scores().get(i)).append(',').append(c.commonRanking().scores().get(i) - original.ranking().scores().get(i)).append('\n');
            ranks.append(CoggerYuAdapter.ID).append(',').append(name).append(',').append(before).append(',').append(position).append(',').append(position - before).append(',').append(c.commonRanking().winner().equals(name)).append('\n');
        }
    }

    static void write(DecisionAnalysis a, Path output) throws IOException {
        var c = a.coggerYu();
        write(output.resolve(FILES.get(0)), csv(c.matrix().toArray()));
        write(output.resolve(FILES.get(1)), csv(c.upperComparisons().stream().map(row -> row.stream().mapToDouble(Double::doubleValue).toArray()).toArray(double[][]::new)));
        var bindings = new StringBuilder("i,j,inputComparison,answer,preferenceBase,reconstructed\n");
        for (var b : c.bindings())
            bindings.append(b.i()).append(',').append(b.j()).append(',').append(b.comparison()).append(',').append(b.answer()).append(",2,").append(b.reconstructed()).append('\n');
        write(output.resolve(FILES.get(2)), bindings.toString());
        var nativeScores = new StringBuilder("alternative,score,rank,winner\n");
        var utilities = new StringBuilder("alternative," + String.join(",", a.table().criteria()) + "\n");
        for (int i = 0; i < a.table().alternativeCount(); i++) {
            var name = a.table().alternatives().get(i);
            nativeScores.append(name).append(',').append(c.nativeRanking().scores().get(i)).append(',').append(c.nativeRanking().ranks().get(i)).append(',').append(c.nativeRanking().winner().equals(name)).append('\n');
            utilities.append(name);
            for (double x : c.nativeUtilities().get(i)) utilities.append(',').append(x);
            utilities.append('\n');
        }
        write(output.resolve(FILES.get(3)), nativeScores.toString());
        write(output.resolve(FILES.get(4)), utilities.toString());
        var comparison = new StringBuilder("scenario,expertComparisons,ci,k,differingComparisons,deviationD,status,differenceMeaning,commonWinner,nativeWinner\n");
        comparison.append(CoggerYuAdapter.ID).append(',').append(a.table().criterionCount() - 1).append(',').append(c.ci()).append(',').append(c.k()).append(',').append(c.differingComparisons()).append(',').append(c.deviationD()).append(",BUILT_FROM_ADJACENT_INPUT,construction,").append(c.commonRanking().winner()).append(',').append(c.nativeRanking().winner()).append('\n');
        int pairs = a.table().criterionCount() * (a.table().criterionCount() - 1) / 2;
        for (var s : a.scenarios())
            comparison.append(s.kind()).append(',').append(pairs).append(',').append(s.ci()).append(',').append(s.k()).append(',').append(s.changedComparisons()).append(',').append(ResearchMetrics.logDeviation(a.input().matrix(), s.matrix())).append(',').append(s.status()).append(',').append(s.correction() == null ? "none" : "correction").append(',').append(s.ranking().winner()).append(",NA\n");
        write(output.resolve(FILES.get(5)), comparison.toString());
    }

    private static void write(Path path, String value) throws IOException {
        Files.writeString(path, value, StandardCharsets.UTF_8);
    }

    private static String csv(double[][] values) {
        var text = new StringBuilder();
        for (double[] row : values) {
            var line = new StringJoiner(",");
            for (double x : row) line.add(Double.toString(x));
            text.append(line).append('\n');
        }
        return text.toString();
    }

    public static void print(DecisionAnalysis a, PrintStream out) {
        var c = a.coggerYu();
        if (c == null) return;
        out.println("\nСРАВНЕНИЕ ПЯТИ СЦЕНАРИЕВ — общая нормализация и взвешенная сумма");
        out.println("Сценарий | экспертных сравнений | CI | K | различий | D | рейтинг | лидер");
        out.printf(Locale.ROOT, "%s | %d | %.12g | %.12g | %d | %.12g | %s | %s%n", CoggerYuAdapter.ID, a.table().criterionCount() - 1, c.ci(), c.k(), c.differingComparisons(), c.deviationD(), order(c.commonRanking()), c.commonRanking().winner());
        for (var s : a.scenarios())
            out.printf(Locale.ROOT, "%s | %d | %.12g | %.12g | %d | %.12g | %s | %s%n", s.kind(), a.table().criterionCount() * (a.table().criterionCount() - 1) / 2, s.ci(), s.k(), s.changedComparisons(), ResearchMetrics.logDeviation(a.input().matrix(), s.matrix()), order(s.ranking()), s.ranking().winner());
        out.println("\nCOGGER_YU_ORIGINAL — исходное вычисление весов; общий рейтинг показан отдельно от собственного");
        out.println("Соседние сравнения и ответы шкалы P=2: " + c.bindings());
        out.printf(Locale.ROOT, "Независимых экспертных сравнений: %d вместо %d; CI=%.12g; K=%.12g; различий построения=%d; D=%.12g%n", a.table().criterionCount() - 1, a.table().criterionCount() * (a.table().criterionCount() - 1) / 2, c.ci(), c.k(), c.differingComparisons(), c.deviationD());
        out.println("Веса исходного Cogger–Yu: " + c.weights());
        out.println("Общая нормализация и взвешенная сумма: баллы=" + c.commonRanking().scores() + "; рейтинг=" + c.commonRanking().ranking().stream().map(WeightedRanking.Entry::alternative).toList() + "; лидер=" + c.commonRanking().winner());
        out.println("Собственные вычисления исходного приложения: баллы=" + c.nativeRanking().scores() + "; производный рейтинг=" + c.nativeRanking().ranking().stream().map(WeightedRanking.Entry::alternative).toList() + "; лидер=" + c.nativeRanking().winner());
        out.println("Это построение по соседним оценкам, не коррекция полной МПС. При n>=4 исходная рекурсия может не обеспечивать согласованность.");
    }

    private static String order(WeightedRanking.Result ranking) {
        return ranking.ranking().stream().map(WeightedRanking.Entry::alternative).collect(java.util.stream.Collectors.joining(" > "));
    }
}
