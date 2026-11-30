package MCD.demo;

import MCD.consistency.cli.*;
import MCD.consistency.decision.DecisionCli;
import com.google.gson.*;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class DemoCliTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();
    private final ByteArrayOutputStream stdout=new ByteArrayOutputStream(),stderr=new ByteArrayOutputStream();
    private int run(String...args) {stdout.reset();stderr.reset();return DemoCli.run(args,new PrintStream(stdout,true,StandardCharsets.UTF_8),new PrintStream(stderr,true,StandardCharsets.UTF_8));}
    private Path output(String name) {return temp.getRoot().toPath().resolve(name);}
    private JsonObject json(Path dir)throws IOException {return JsonParser.parseString(Files.readString(dir.resolve("result.json"))).getAsJsonObject();}
    private String input() {return "examples/input/inconsistent_3x3.csv";}
    private String[] correction(String command,Path output,String...extra) {
        var args=new ArrayList<>(List.of(command,"--input",input(),"--seed","42","--output-dir",output.toString()));args.addAll(List.of(extra));return args.toArray(String[]::new);
    }
    @Test public void emptyAndAllCommandHelpAreSideEffectFree() {
        assertEquals(0,run());assertTrue(stdout.toString(StandardCharsets.UTF_8).contains("CoggerYuDecisionHelper"));
        for(String c:List.of("help","analyze","cosine","genetic","compare","decision","reproduce","original","verify"))assertEquals(c,0,run(c,"--help"));
    }
    @Test public void unknownCommandAndUnknownArgumentFail() {assertEquals(2,run("no-such"));assertEquals(2,run("analyze","--input",input(),"--wat","1"));}
    @Test public void missingAndDuplicateArgumentsFail() {
        assertEquals(2,run("cosine","--input"));assertEquals(2,run("compare","--input",input(),"--input",input()));assertEquals(2,run("compare","--seed","abc","--input",input()));
    }
    @Test public void inputValidationRejectsMissingAndInvalidFiles()throws Exception {
        assertEquals(1,run("analyze","--input",output("missing.csv").toString()));
        Path bad=output("bad.csv");Files.writeString(bad,"1,0\n1,1\n");assertEquals(2,run("analyze","--input",bad.toString()));
    }
    @Test public void analysisComputesMetricsWithoutCorrections()throws Exception {
        Path dir=output("analysis");assertEquals(0,run("analyze","--input",input(),"--output-dir",dir.toString()));
        var j=json(dir);assertEquals(.183720900491,j.getAsJsonObject("initialMetrics").get("ci").getAsDouble(),1e-12);
        assertEquals(5./6,j.getAsJsonObject("initialMetrics").get("k").getAsDouble(),1e-15);assertTrue(j.getAsJsonObject("results").isEmpty());
        assertArrayEquals(new double[]{1,3,1},new MatrixFileReader().read(dir.resolve("original_matrix.csv")).matrix().toArray()[0],0);
    }
    @Test public void analyzeRejectsIgnoredAlgorithmSettings() {assertEquals(2,run("analyze","--input",input(),"--seed","42"));}
    @Test public void cosineActuallyCorrectsExpectedPairAndComputesD()throws Exception {
        Path dir=output("cosine");assertEquals(0,run(correction("cosine",dir)));
        var c=json(dir).getAsJsonObject("results").getAsJsonObject("cosine");assertEquals("TARGET_REACHED",c.get("status").getAsString());
        assertEquals(6,c.getAsJsonArray("matrix").get(0).getAsJsonArray().get(2).getAsDouble(),0);assertEquals(1,c.get("changedComparisons").getAsInt());
        assertEquals(Math.log(6)/Math.sqrt(3),c.get("deviationD").getAsDouble(),1e-15);assertEquals(1,c.getAsJsonArray("history").size());
    }
    @Test public void alreadyAcceptableRetainsInputAndReportsStatus()throws Exception {
        Path dir=output("acceptable");assertEquals(0,run("compare","--input","examples/input/consistent_3x3.csv","--seed","42","--output-dir",dir.toString()));
        for(var r:json(dir).getAsJsonObject("results").entrySet()) {assertEquals("ALREADY_ACCEPTABLE",r.getValue().getAsJsonObject().get("status").getAsString());assertEquals(0,r.getValue().getAsJsonObject().get("deviationD").getAsDouble(),0);}
    }
    @Test public void limitIsProgramCompletionButNotCorrectionSuccess()throws Exception {
        Path dir=output("limit");assertEquals(0,run(correction("cosine",dir,"--max-iterations","0")));
        assertEquals("MAX_ITERATIONS",json(dir).getAsJsonObject("results").getAsJsonObject("cosine").get("status").getAsString());assertTrue(stdout.toString(StandardCharsets.UTF_8).contains("цель не достигнута"));
    }
    @Test public void bothGeneticModesAreSavedAndIndependent()throws Exception {
        Path dir=output("both");assertEquals(0,run(correction("compare",dir,"--both-mutations")));
        var j=json(dir);assertEquals(3,j.getAsJsonObject("results").size());
        assertEquals("BIDIRECTIONAL",j.getAsJsonObject("results").getAsJsonObject("genetic_bidirectional").getAsJsonObject("parameters").get("mutationMode").getAsString());
        for(var e:j.getAsJsonObject("results").entrySet())assertEquals(5./6,e.getValue().getAsJsonObject().getAsJsonObject("initialMetrics").get("k").getAsDouble(),1e-15);
        Path separate=output("single");assertEquals(0,run(correction("genetic",separate,"--mutation-mode","BIDIRECTIONAL")));
        assertEquals(json(separate).getAsJsonObject("results").getAsJsonObject("genetic").get("matrix"),j.getAsJsonObject("results").getAsJsonObject("genetic_bidirectional").get("matrix"));
    }
    @Test public void csvAndJsonGeneticInputsGiveSameResult()throws Exception {
        var matrices=new ArrayList<JsonElement>();
        for(String ext:List.of("csv","json")) {Path dir=output(ext);assertEquals(0,run("genetic","--input","examples/input/sayadi_4x4."+ext,"--seed","42","--min-comparison","0.1111111111111111","--max-comparison","9","--output-dir",dir.toString()));matrices.add(json(dir).getAsJsonObject("results").getAsJsonObject("genetic").get("matrix"));}
        assertEquals(matrices.get(0),matrices.get(1));
    }
    @Test public void incompatibleScaleFailsWithoutClipping() {assertEquals(2,run("genetic","--input","examples/input/sayadi_4x4.csv","--output-dir",output("bad-scale").toString()));assertFalse(Files.exists(output("bad-scale")));}
    @Test public void mathematicalDefaultsAreExactlyTheOldCliDefaults()throws Exception {
        Path old=output("old"),fresh=output("new");assertEquals(0,ConsistencyCli.run(new String[]{"--input",input(),"--method","both","--seed","42","--output-dir",old.toString()},System.out,System.err));
        assertEquals(0,run(correction("compare",fresh)));
        var actual=json(fresh);for(var e:actual.getAsJsonObject("results").entrySet())e.getValue().getAsJsonObject().remove("deviationD");actual.remove("deviationDefinition");
        DemoVerifier.compare(json(old),actual,"old/new");
    }
    @Test public void repeatSeedVerifiesIgnoringRuntimeAndPaths()throws Exception {
        Path a=output("seed-a"),b=output("seed-b");assertEquals(0,run(correction("compare",a)));assertEquals(0,run(correction("compare",b)));DemoVerifier.verify(a,b);
        assertEquals(0,run("verify","--expected",a.toString(),"--actual",b.toString()));
    }
    @Test public void verifierRejectsChangedMatrixWithConcreteLocation()throws Exception {
        Path a=output("a"),b=output("b");assertEquals(0,run(correction("compare",a)));assertEquals(0,run(correction("compare",b)));
        var data=json(b);data.getAsJsonObject("results").getAsJsonObject("genetic").addProperty("changedComparisons",999);Files.writeString(b.resolve("result.json"),data.toString());
        assertEquals(2,run("verify","--expected",a.toString(),"--actual",b.toString()));assertTrue(stderr.toString(StandardCharsets.UTF_8).contains("changedComparisons"));
    }
    @Test public void verifierRejectsChangedCsvAndMissingFile()throws Exception {
        Path a=output("a"),b=output("b");assertEquals(0,run(correction("cosine",a)));assertEquals(0,run(correction("cosine",b)));
        Files.writeString(b.resolve("cosine_corrected.csv"),"1,3,5\n0.3333333333333333,1,2\n0.2,0.5,1\n");assertThrows(IllegalArgumentException.class,()->DemoVerifier.verify(a,b));
        Files.delete(b.resolve("cosine_corrected.csv"));assertThrows(IllegalArgumentException.class,()->DemoVerifier.verify(a,b));
    }
    @Test public void verifierIgnoresOnlyDocumentedVolatileFields() {
        var a=JsonParser.parseString("{\"seed\":9223372036854775806,\"elapsedMillis\":1,\"inputFile\":\"a\"}");var b=a.deepCopy().getAsJsonObject();
        b.addProperty("elapsedMillis",999);b.addProperty("inputFile","b");DemoVerifier.compare(a,b,"test");b.addProperty("seed",Long.MAX_VALUE);assertThrows(IllegalArgumentException.class,()->DemoVerifier.compare(a,b,"test"));
    }
    @Test public void outputDirectoriesProtectInputsAndExpectedAndResearch()throws Exception {
        for(String target:List.of("examples/expected/fail","examples/input/fail","experiments/reproduction/fail","dist/fail"))assertEquals(2,run(correction("cosine",Path.of(target))));
        Path dir=output("populated");Files.createDirectories(dir);Files.writeString(dir.resolve("keep"),"untouched");assertEquals(2,run(correction("cosine",dir)));assertEquals("untouched",Files.readString(dir.resolve("keep")));
    }
    @Test public void symlinkOutputIsRejected()throws Exception {
        Path real=output("real");Files.createDirectory(real);Path link=output("link");Files.createSymbolicLink(link,real);assertEquals(2,run(correction("cosine",link)));
    }
    @Test public void unicodeAndSpacesPathsRoundTrip()throws Exception {
        Path input=output("Матрица с пробелами.csv");Files.copy(Path.of(input()),input);Path dir=output("Результаты с пробелами");assertEquals(0,run("cosine","--input",input.toString(),"--output-dir",dir.toString()));
        assertEquals(6,new MatrixFileReader().read(dir.resolve("cosine_corrected.csv")).matrix().get(0,2),0);
    }
    @Test public void inputBytesAndExpectedInputsNeverChange()throws Exception {
        byte[] before=Files.readAllBytes(Path.of(input()));assertEquals(0,run(correction("compare",output("protected"))));assertArrayEquals(before,Files.readAllBytes(Path.of(input())));
        assertEquals(2,run(correction("cosine",Path.of("examples/input"))));assertArrayEquals(before,Files.readAllBytes(Path.of(input())));
    }
    @Test public void explicitOutputCannotBeAccidentallyReused()throws Exception {Path dir=output("once");assertEquals(0,run(correction("cosine",dir)));var before=Files.readString(dir.resolve("result.json"));assertEquals(2,run(correction("cosine",dir)));assertEquals(before,Files.readString(dir.resolve("result.json")));}
    @Test public void decisionMatchesOldProcedureAndChangesWinnerCToA()throws Exception {
        Path dir=output("decision");var args=new String[]{"--matrix","examples/input/criteria_3x3.csv","--alternatives","examples/input/alternatives_3x3.csv","--directions","max,min,max","--seed","42","--output-dir",dir.toString()};
        var all=new ArrayList<>(List.of("decision"));all.addAll(List.of(args));assertEquals(0,run(all.toArray(String[]::new)));
        var scenarios=json(dir).getAsJsonArray("scenarios");assertEquals(4,scenarios.size());assertEquals("C",scenarios.get(0).getAsJsonObject().get("winner").getAsString());assertEquals("A",scenarios.get(1).getAsJsonObject().get("winner").getAsString());assertEquals(2./3,scenarios.get(1).getAsJsonObject().getAsJsonArray("weights").get(0).getAsDouble(),1e-15);
        Path old=output("olddecision");args[args.length-1]=old.toString();assertEquals(0,DecisionCli.run(args,System.out,System.err));DemoVerifier.verify(old,dir);
    }
    @Test public void newInputCopiesMatchCompatibilityPaths()throws Exception {
        for(String file:List.of("consistent_3x3.csv","inconsistent_3x3.csv","sayadi_4x4.csv","sayadi_4x4.json"))assertArrayEquals(Files.readAllBytes(Path.of("examples/matrices",file)),Files.readAllBytes(Path.of("examples/input",file)));
        for(String file:List.of("criteria_3x3.csv","alternatives_3x3.csv"))assertArrayEquals(Files.readAllBytes(Path.of("examples/decision",file)),Files.readAllBytes(Path.of("examples/input",file)));
    }
}
