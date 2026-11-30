package MCD.demo;

import MCD.consistency.*;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Read-only semantic comparison: tolerances apply to computed reals, never to seeds or ranks. */
public final class DemoVerifier {
    private static final Set<String> VOLATILE=Set.of("elapsedMillis","inputFile","matrixFile","alternativesFile");
    private DemoVerifier() { }
    public static void verify(Path expected, Path actual) throws IOException {
        if(!Files.isRegularFile(expected.resolve("result.json")) || !Files.isRegularFile(actual.resolve("result.json")))
            throw new IllegalArgumentException("В обоих каталогах должен присутствовать result.json");
        try(var files=Files.walk(expected)) {
            for(Path file:files.filter(Files::isRegularFile).sorted().toList()) {
                Path rel=expected.relativize(file), other=actual.resolve(rel);
                if(!Files.isRegularFile(other)) throw new IllegalArgumentException("Отсутствует файл: "+other);
                String name=file.getFileName().toString();
                if(name.endsWith(".json")) {
                    JsonElement e=read(file), a=read(other); compare(e,a,rel.toString()); validateMetrics(a,rel.toString());
                } else if(name.endsWith(".csv")) compareCsv(file,other,rel.toString());
            }
        }
    }
    private static JsonElement read(Path path) throws IOException {
        try(var reader=Files.newBufferedReader(path,StandardCharsets.UTF_8)) { return JsonParser.parseReader(reader); }
    }
    private static void validateMetrics(JsonElement e,String path) {
        if(e.isJsonArray()) { for(var child:e.getAsJsonArray()) validateMetrics(child,path); return; }
        if(!e.isJsonObject()) return;
        var o=e.getAsJsonObject();
        if(o.has("matrix") && (o.has("finalMetrics") || o.has("initialMetrics") || o.has("ci"))) {
            var rows=o.getAsJsonArray("matrix"); var data=new double[rows.size()][];
            for(int i=0;i<data.length;i++) { var row=rows.get(i).getAsJsonArray(); data[i]=new double[row.size()]; for(int j=0;j<data[i].length;j++)data[i][j]=row.get(j).getAsDouble(); }
            var m=new PairwiseComparisonMatrix(data); var metrics=o.has("finalMetrics")?o.getAsJsonObject("finalMetrics"):o.has("initialMetrics")?o.getAsJsonObject("initialMetrics"):o;
            number(metrics.get("ci").getAsDouble(),ConsistencyMetrics.saatyIndex(m),path+"/пересчёт CI");
            number(metrics.get("k").getAsDouble(),ConsistencyMetrics.koczkodajIndex(m).value(),path+"/пересчёт K");
        }
        for(var field:o.entrySet()) validateMetrics(field.getValue(),path+"/"+field.getKey());
    }
    static void compare(JsonElement expected,JsonElement actual,String path) {
        if(expected.isJsonObject() && actual.isJsonObject()) {
            var e=expected.getAsJsonObject(); var a=actual.getAsJsonObject();
            var ek=new HashSet<>(e.keySet());ek.removeAll(VOLATILE);var ak=new HashSet<>(a.keySet());ak.removeAll(VOLATILE);
            if(!ek.equals(ak)) fail(path,"набор полей "+ek,ak.toString());
            for(String key:ek) compare(e.get(key),a.get(key),path+"/"+key);
        } else if(expected.isJsonArray() && actual.isJsonArray()) {
            var e=expected.getAsJsonArray();var a=actual.getAsJsonArray();
            if(e.size()!=a.size()) fail(path,"длина="+e.size(),"длина="+a.size());
            for(int i=0;i<e.size();i++)compare(e.get(i),a.get(i),path+"/"+i);
        } else if(expected.isJsonPrimitive() && actual.isJsonPrimitive() && expected.getAsJsonPrimitive().isNumber() && actual.getAsJsonPrimitive().isNumber()) {
            String e=expected.getAsString(),a=actual.getAsString();
            if(e.matches("-?\\d+") && a.matches("-?\\d+")) {
                if(new java.math.BigDecimal(e).compareTo(new java.math.BigDecimal(a))!=0)fail(path,e,a);
            } else number(expected.getAsDouble(),actual.getAsDouble(),path);
        } else if(!expected.equals(actual)) fail(path,expected.toString(),actual.toString());
    }
    private static void compareCsv(Path expected,Path actual,String path) throws IOException {
        var e=Files.readAllLines(expected,StandardCharsets.UTF_8);var a=Files.readAllLines(actual,StandardCharsets.UTF_8);
        if(e.size()!=a.size())fail(path,"строк="+e.size(),"строк="+a.size());
        String[] headers=e.isEmpty()?new String[0]:e.get(0).split(",",-1);
        for(int i=0;i<e.size();i++) {
            String[] ec=e.get(i).split(",",-1),ac=a.get(i).split(",",-1);
            if(ec.length!=ac.length)fail(path+":"+(i+1),"столбцов="+ec.length,"столбцов="+ac.length);
            for(int j=0;j<ec.length;j++) {
                if(i>0 && j<headers.length && headers[j].equals("elapsedMillis"))continue;
                if(ec[j].equals(ac[j]))continue;
                String location=path+":"+(i+1)+":"+(j+1);
                try { number(Double.parseDouble(ec[j]),Double.parseDouble(ac[j]),location); }
                catch(NumberFormatException ex) { fail(location,ec[j],ac[j]); }
            }
        }
    }
    private static void number(double e,double a,String path) {
        // 1e-10 relative, 1e-12 absolute; substantially tighter than published rounded values.
        if(!Double.isFinite(e)||!Double.isFinite(a)||Math.abs(e-a)>1e-12+1e-10*Math.max(Math.abs(e),Math.abs(a)))fail(path,Double.toString(e),Double.toString(a));
    }
    private static void fail(String path,String expected,String actual) {
        throw new IllegalArgumentException("Несовпадение "+path+": ожидалось "+expected+", получено "+actual);
    }
}
