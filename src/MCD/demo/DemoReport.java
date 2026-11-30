package MCD.demo;

import MCD.consistency.*;
import MCD.consistency.cli.*;
import MCD.consistency.decision.*;
import MCD.consistency.experiments.ResearchMetrics;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Russian presentation and additive export fields; existing JSON schemas and histories are retained. */
public final class DemoReport {
    static final Gson JSON=new GsonBuilder().setPrettyPrinting().serializeNulls().disableHtmlEscaping().create();
    private DemoReport() { }
    static void writeJson(Path path, JsonObject data) throws IOException { Files.writeString(path,JSON.toJson(data)+"\n",StandardCharsets.UTF_8); }
    static void matrix(PairwiseComparisonMatrix a, Path path) throws IOException {
        var text=new StringBuilder();
        for(double[] row:a.toArray()) { var line=new StringJoiner(","); for(double x:row) line.add(Double.toString(x)); text.append(line).append('\n'); }
        Files.writeString(path,text,StandardCharsets.UTF_8);
    }
    static void initial(MatrixInput input, PrintStream out) {
        out.println("Вход: "+input.path()); out.println("Размерность МПС: "+input.matrix().size());
        out.println("Исходная матрица:");
        for(double[] row:input.matrix().toArray()) out.println(Arrays.toString(row));
        double ci=ConsistencyMetrics.saatyIndex(input.matrix()), k=ConsistencyMetrics.koczkodajIndex(input.matrix()).value();
        out.printf(Locale.ROOT,"CI Саати: %.12g; порог CI ≤ 0.1: %s%nK Кочкодая: %.12g; порог K < 0.3: %s%n",ci,ci<=.1?"достигнут":"не достигнут",k,k<.3?"достигнут":"не достигнут");
    }
    static void analyze(MatrixInput input, Path output, PrintStream out) throws IOException {
        var a=new AnalysisResult(input,CliArguments.Method.BOTH,new AnalysisResult.Metrics(ConsistencyMetrics.saatyIndex(input.matrix()),ConsistencyMetrics.koczkodajIndex(input.matrix()).value()),null,null);
        var json=JsonParser.parseString(new ResultJson().format(a)).getAsJsonObject();
        json.addProperty("command","analyze");
        matrix(input.matrix(),output.resolve("original_matrix.csv")); writeJson(output.resolve("result.json"),json);
        out.println("Исправления не выполнялись. Результаты: "+output);
    }
    static JsonObject corrections(AnalysisResult a, AnalysisResult extra, Path output, PrintStream out) throws IOException {
        new ResultWriter().write(a,output);
        var root=JsonParser.parseString(new ResultJson().format(a)).getAsJsonObject();
        if(extra!=null) {
            String mode=extra.genetic().result().options().mutationMode().name().toLowerCase(Locale.ROOT);
            Path sub=output.resolve(mode); new ResultWriter().write(extra,sub);
            var result=JsonParser.parseString(new ResultJson().format(extra)).getAsJsonObject().getAsJsonObject("results").getAsJsonObject("genetic");
            String csv="genetic_"+mode+"_corrected.csv"; matrix(extra.genetic().result().best(),output.resolve(csv));
            result.addProperty("matrixCsv",csv); root.getAsJsonObject("results").add("genetic_"+mode,result);
            root.getAsJsonArray("methods").add("genetic_"+mode);
        }
        StringBuilder csv=new StringBuilder("scenario,ci,k,changedComparisons,deviationD,elapsedMillis,status,steps\n");
        csv.append("original,").append(a.initialMetrics().ci()).append(',').append(a.initialMetrics().k()).append(",0,0.0,0.0,NOT_APPLIED,0\n");
        out.println("\nНЕЗАВИСИМОЕ СРАВНЕНИЕ (каждый метод получает исходную МПС)");
        out.println("Метод | CI | K | изменённые сравнения | D | время, мс | статус | шаги");
        out.printf(Locale.ROOT,"Исходная МПС | %.12g | %.12g | 0 | 0 | — | без исправления | 0%n",a.initialMetrics().ci(),a.initialMetrics().k());
        for(var entry:root.getAsJsonObject("results").entrySet()) {
            var r=entry.getValue().getAsJsonObject();
            var rows=r.getAsJsonArray("matrix"); double[][] values=new double[rows.size()][];
            for(int i=0;i<rows.size();i++) { var row=rows.get(i).getAsJsonArray();values[i]=new double[row.size()];for(int j=0;j<row.size();j++)values[i][j]=row.get(j).getAsDouble(); }
            double d=ResearchMetrics.logDeviation(a.input().matrix(),new PairwiseComparisonMatrix(values)); r.addProperty("deviationD",d);
            double ci=r.getAsJsonObject("finalMetrics").get("ci").getAsDouble(),k=r.getAsJsonObject("finalMetrics").get("k").getAsDouble();
            int changed=r.get("changedComparisons").getAsInt(), steps=r.get(r.has("iterations")?"iterations":"generations").getAsInt();
            String status=r.get("status").getAsString(), name=entry.getKey(); double millis=r.get("elapsedMillis").getAsDouble();
            csv.append(name).append(',').append(ci).append(',').append(k).append(',').append(changed).append(',').append(d).append(',').append(millis).append(',').append(status).append(',').append(steps).append('\n');
            String label=name.equals("cosine")?"Косинусный метод (2018)": "GA (2026), "+r.getAsJsonObject("parameters").get("mutationMode").getAsString();
            out.printf(Locale.ROOT,"%s | %.12g | %.12g | %d | %.9g | %.3f | %s (%s) | %d%n",label,ci,k,changed,d,millis,status,statusText(status),steps);
            out.println("Параметры "+name+": "+r.getAsJsonObject("parameters"));
        }
        root.addProperty("deviationDefinition","ResearchMetrics.logDeviation: RMS of log ratios over i<j");
        writeJson(output.resolve("result.json"),root); Files.writeString(output.resolve("comparison.csv"),csv,StandardCharsets.UTF_8);
        out.println("Программа выполнена; достижение цели определяется статусом каждого метода. Результаты: "+output); return root;
    }
    static String statusText(String status) { return switch(status) {
        case "TARGET_REACHED" -> "целевой индекс достигнут";
        case "ALREADY_ACCEPTABLE" -> "исходная МПС уже приемлема";
        case "MAX_ITERATIONS","MAX_GENERATIONS" -> "достигнут лимит; цель не достигнута";
        case "NO_ADMISSIBLE_IMPROVEMENT","NO_ADMISSIBLE_MUTATION" -> "нет допустимых улучшений/мутаций";
        case "NO_ADMISSIBLE_CHANGES" -> "ограничения не допускают изменений";
        case "MUTATION_ATTEMPTS_EXHAUSTED" -> "исчерпаны попытки допустимой мутации";
        case "NOT_APPLIED" -> "исходная матрица без исправления";
        default -> status;
    }; }
    static void decision(DecisionAnalysis a, Path output, PrintStream out) {
        out.println("\nВЕСА КРИТЕРИЕВ И РАНЖИРОВАНИЕ АЛЬТЕРНАТИВ");
        CoggerYuExport.print(a,out);
        out.println("Для четырёх сценариев полной МПС: правый вектор Перрона + нормализация столбцов + взвешенная сумма.");
        out.println("Критерии по порядку: "+a.table().criteria()+"; направления: "+a.table().directions());
        for(var s:a.scenarios()) {
            out.printf(Locale.ROOT,"%n%s: CI=%.12g, K=%.12g, изменено=%d, D=%.9g, статус=%s (%s)%n",s.kind(),s.ci(),s.k(),s.changedComparisons(),ResearchMetrics.logDeviation(a.input().matrix(),s.matrix()),s.status(),statusText(s.status()));
            out.println("Веса: "+s.priorities().weights()+"; Δw: "+s.weightChanges());
            out.println("Баллы: "+s.ranking().scores()+"; ΔS: "+s.scoreChanges());
            out.println("Места: "+s.ranking().ranks()+"; Δместа (меньше — лучше): "+s.positionChanges());
            out.println("Рейтинг: "+s.ranking().ranking().stream().map(e->e.alternative()).toList()+"; лидер: "+s.ranking().winner());
            if(s.correction()!=null) {
                if(s.correction().cosine()!=null) out.println("Исправлений: "+s.correction().cosine().result().iterations()+"; время, мс: "+s.correction().cosine().elapsedMillis());
                else out.println("Поколений: "+s.correction().genetic().result().generations()+"; seed: "+s.correction().genetic().result().seed()+"; время, мс: "+s.correction().genetic().elapsedMillis());
            }
        }
        out.println("Результаты: "+output);
    }
}
