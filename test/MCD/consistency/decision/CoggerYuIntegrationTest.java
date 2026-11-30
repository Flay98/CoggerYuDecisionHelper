package MCD.consistency.decision;

import MCD.demo.DemoCli;
import MCD.demo.DemoVerifier;
import MCD.consistency.cli.*;
import com.google.gson.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class CoggerYuIntegrationTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private Path out(String name){return temp.getRoot().toPath().resolve(name);}
    private String[] args(Path output,boolean include) {
        var a=new ArrayList<>(List.of("--matrix",CoggerYuAdapterTest.ROOT.resolve("one_conflict_3x3.csv").toString(),"--alternatives",CoggerYuAdapterTest.ROOT.resolve("alternatives_3x3.csv").toString(),"--directions","max,min,max","--seed","42","--min-comparison","0.0625","--max-comparison","16","--output-dir",output.toString()));
        if(include)a.add("--include-cogger-yu");return a.toArray(String[]::new);
    }
    private DecisionAnalysis analyze(boolean include)throws Exception {
        var p=DecisionArguments.parse(args(out("unused"),include));var input=new MatrixFileReader().read(p.matrix());var table=new AlternativesReader().read(p.alternatives(),p.directions(),3);return new DecisionRunner().analyze(input,p.alternatives(),table,p);
    }
    private JsonObject root(Path dir)throws Exception{return JsonParser.parseString(Files.readString(dir.resolve("result.json"))).getAsJsonObject();}
    private int run(String[] args) {var a=new ArrayList<>(List.of("decision"));a.addAll(List.of(args));return DemoCli.run(a.toArray(String[]::new),new PrintStream(new ByteArrayOutputStream()),System.err);}
    @Test public void optionIsExplicitAndDefaultsRemainUnchanged() {assertFalse(DecisionArguments.parse(args(out("a"),false)).includeCoggerYu());assertTrue(DecisionArguments.parse(args(out("a"),true)).includeCoggerYu());assertEquals(DecisionArguments.parse(args(out("a"),false)).correction(),DecisionArguments.parse(args(out("a"),true)).correction());}
    @Test public void duplicateFlagAndUnsupportedAssignmentsAreRejected(){var a=new ArrayList<>(List.of(args(out("a"),true)));a.add("--include-cogger-yu");assertThrows(IllegalArgumentException.class,()->DecisionArguments.parse(a.toArray(String[]::new)));assertThrows(IllegalArgumentException.class,()->DecisionArguments.parse(new String[]{"--include-cogger-yu=true"}));}
    @Test public void fourOriginalScenariosRemainNumericallyIdentical()throws Exception {
        var old=analyze(false);var five=analyze(true);assertNull(old.coggerYu());assertNotNull(five.coggerYu());assertEquals(4,five.scenarios().size());
        for(int i=0;i<4;i++){var a=old.scenarios().get(i);var b=five.scenarios().get(i);assertArrayEquals(a.matrix().toArray(),b.matrix().toArray());assertEquals(a.priorities(),b.priorities());assertEquals(a.ranking(),b.ranking());assertEquals(a.ci(),b.ci(),0);assertEquals(a.k(),b.k(),0);if(i>1)assertEquals(a.correction().genetic().result().history(),b.correction().genetic().result().history());}
    }
    @Test public void incompatibleOldMatrixStillRunsFourButFailsExplicitFive()throws Exception {
        var base=new ArrayList<>(List.of("--matrix","examples/input/criteria_3x3.csv","--alternatives","examples/input/alternatives_3x3.csv","--directions","max,min,max","--seed","42","--output-dir",out("old").toString()));
        assertEquals(0,run(base.toArray(String[]::new)));base.set(base.size()-1,out("incompatible").toString());base.add("--include-cogger-yu");assertEquals(2,run(base.toArray(String[]::new)));assertFalse(Files.exists(out("incompatible")));
    }
    @Test public void exportsFiveRowsAndSeparatesNativeScores()throws Exception {
        Path output=out("five");assertEquals(0,run(args(output,true)));var json=root(output);assertEquals(5,json.getAsJsonArray("scenarios").size());assertEquals(CoggerYuAdapter.ID,json.getAsJsonArray("scenarios").get(0).getAsJsonObject().get("id").getAsString());
        assertEquals(6,Files.readAllLines(output.resolve("comparison.csv")).size());assertEquals(16,Files.readAllLines(output.resolve("criterion_weights.csv")).size());
        var details=json.getAsJsonObject("coggerYuOriginal");assertEquals(2,details.getAsJsonArray("adjacentInputs").size());assertEquals(1,details.getAsJsonArray("nonadjacentComparisonsNotRead").size());
        assertNotEquals(details.getAsJsonArray("nativeScores"),json.getAsJsonArray("scenarios").get(0).getAsJsonObject().getAsJsonArray("scores"));
        assertEquals(4,new MatrixFileReader().read(output.resolve("cogger_yu_original_matrix.csv")).matrix().get(0,2),0);
        assertThrows(IllegalArgumentException.class,()->new MatrixFileReader().read(output.resolve("cogger_yu_upper.csv")));
    }
    @Test public void noFakeEigenvectorMetadataOrCorrectionIsExported()throws Exception {
        var j=new DecisionJson().create(analyze(true));var c=j.getAsJsonArray("scenarios").get(0).getAsJsonObject();
        assertEquals("LEGACY_COGGER_YU_D_TIMES_U_ROW_SUMS",c.getAsJsonObject("weightComputation").get("method").getAsString());assertFalse(c.getAsJsonObject("weightComputation").has("eigenvalue"));assertTrue(c.get("correction").isJsonNull());assertEquals(2,c.get("expertComparisons").getAsInt());
        for(int i=1;i<5;i++)assertEquals(3,j.getAsJsonArray("scenarios").get(i).getAsJsonObject().get("expertComparisons").getAsInt());
    }
    @Test public void fixedSeedAndExportsAreVerifiable()throws Exception {
        Path a=out("a"),b=out("b");assertEquals(0,run(args(a,true)));assertEquals(0,run(args(b,true)));DemoVerifier.verify(a,b);
        var nativeCsv=Files.readString(b.resolve("cogger_yu_native_scores.csv"));Files.writeString(b.resolve("cogger_yu_native_scores.csv"),nativeCsv.replaceFirst("0\\.","9."));assertThrows(IllegalArgumentException.class,()->DemoVerifier.verify(a,b));
    }
    @Test public void newExportCannotOverwriteEitherInputEvenThroughNewFileName()throws Exception {
        var analysis=analyze(true);Path target=out("link");Files.createDirectories(target);Files.createLink(target.resolve("cogger_yu_original_matrix.csv"),analysis.input().path());assertThrows(IllegalArgumentException.class,()->new DecisionWriter().write(analysis,target));
    }
    @Test public void newResultsCarryCommonScoresComputedFromActualLegacyWeights()throws Exception {
        var a=analyze(true);var c=a.coggerYu();var checked=new WeightedRanking().rank(a.table(),a.normalized(),c.weights());assertEquals(checked,c.commonRanking());
        for(double w:c.weights())assertTrue(w>0);assertEquals(1,c.weights().stream().mapToDouble(Double::doubleValue).sum(),1e-14);
        for(var values:List.of(c.commonRanking().scores(),c.nativeRanking().scores()))assertEquals(1,values.stream().mapToDouble(Double::doubleValue).sum(),1e-14);
    }
    @Test public void oldExportsHaveNoOptionalNewFieldsOrFiles()throws Exception {
        var a=analyze(false);new DecisionWriter().write(a,out("old"));var j=root(out("old"));assertFalse(j.has("coggerYuOriginal"));assertEquals(4,j.getAsJsonArray("scenarios").size());assertFalse(Files.exists(out("old/comparison.csv")));assertEquals("PERRON_RIGHT_EIGENVECTOR_COLUMN_NORMALIZATION_WEIGHTED_SUM",j.get("procedure").getAsString());
    }
    @Test public void standaloneLegacyMainStillProducesActualScores()throws Exception {
        Path javaExecutable=Path.of(System.getProperty("java.home"),"bin","java");var process=new ProcessBuilder(javaExecutable.toString(),"-Dfile.encoding=UTF-8","-cp",System.getProperty("java.class.path"),"MCD.Main").redirectErrorStream(true).start();
        String stdin="3\n"+CoggerYuAdapterTest.ROOT.resolve("legacy_table_3.csv")+"\n4\n4\n0\n1\n0\n1\n";process.getOutputStream().write(stdin.getBytes(StandardCharsets.UTF_8));process.getOutputStream().close();
        assertTrue(process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS));var text=new String(process.getInputStream().readAllBytes(),StandardCharsets.UTF_8);assertEquals(0,process.exitValue());
        var scores=CoggerYuAdapterTest.run("one_conflict_3x3",3).nativeRanking().scores();var matcher=java.util.regex.Pattern.compile("g(\\d+) score: ([0-9.,-]+)").matcher(text);int count=0;
        while(matcher.find()){assertEquals(scores.get(Integer.parseInt(matcher.group(1))-1),Double.parseDouble(matcher.group(2).replace(',','.')),5.1e-7);count++;}assertEquals(3,count);
    }
    @Test public void consoleFiveScenarioTableContainsTheComputedMetrics()throws Exception {
        Path output=out("console");var arguments=new ArrayList<>(List.of("decision"));arguments.addAll(List.of(args(output,true)));
        var buffer=new ByteArrayOutputStream();assertEquals(0,DemoCli.run(arguments.toArray(String[]::new),new PrintStream(buffer,true,StandardCharsets.UTF_8),System.err));
        var lines=buffer.toString(StandardCharsets.UTF_8).lines().toList();
        for(var item:root(output).getAsJsonArray("scenarios")) {
            var scenario=item.getAsJsonObject();String prefix=scenario.get("id").getAsString()+" | ";
            String line=lines.stream().filter(x->x.startsWith(prefix)).findFirst().orElseThrow();String[] cells=line.split(" \\| ");
            assertEquals(scenario.get("expertComparisons").getAsInt(),Integer.parseInt(cells[1]));
            assertEquals(scenario.get("ci").getAsDouble(),Double.parseDouble(cells[2]),1e-12);
            assertEquals(scenario.get("k").getAsDouble(),Double.parseDouble(cells[3]),1e-12);
            assertEquals(scenario.get("changedComparisons").getAsInt(),Integer.parseInt(cells[4]));
            assertEquals(scenario.get("deviationD").getAsDouble(),Double.parseDouble(cells[5]),1e-12);
            assertEquals(scenario.get("winner").getAsString(),cells[7]);
        }
    }

}
