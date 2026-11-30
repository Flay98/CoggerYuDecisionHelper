package MCD.consistency.decision;

import MCD.*;
import MCD.consistency.*;
import MCD.consistency.cli.MatrixFileReader;
import MCD.consistency.experiments.ResearchMetrics;
import com.google.gson.*;
import org.junit.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.Assert.*;

public class CoggerYuAdapterTest {
    static final Path ROOT=Path.of("examples/decision/cogger_yu");
    static AlternativeTable table(int n)throws Exception {
        return new AlternativesReader().read(ROOT.resolve(n==3?"alternatives_3x3.csv":"alternatives_4criteria.csv"),Direction.parse(n==3?"max,min,max":"max,min,max,max"),n);
    }
    static PairwiseComparisonMatrix input(String name)throws Exception {return new MatrixFileReader().read(ROOT.resolve(name+".csv")).matrix();}
    static CoggerYuAdapter.Result run(String name,int n)throws Exception {var table=table(n);return new CoggerYuAdapter().calculate(input(name),table,new WeightedRanking().normalize(table));}
    @Test public void exactScaleCoversAllNineAnswers() {
        for(int a=1;a<=9;a++)assertEquals(a,CoggerYuAdapter.answer(Math.pow(2,5-a)));
    }
    @Test public void incompatibleAndNearScaleValuesAreRejectedWithoutRounding() {
        for(double value:new double[]{3,6,9,Math.nextUp(2),Math.nextDown(.5),0,Double.NaN,Double.POSITIVE_INFINITY})assertThrows(IllegalArgumentException.class,()->CoggerYuAdapter.answer(value));
    }
    @Test public void correctThreeByThreeRawAndAnalyticalStructures()throws Exception {
        var c=run("one_conflict_3x3",3);assertEquals(4,c.upperComparisons().get(0).get(2),0);assertEquals(0,c.upperComparisons().get(2).get(0),0);
        assertEquals(.25,c.matrix().get(2,0),0);assertEquals(1,c.differingComparisons());assertEquals(0,c.k(),1e-15);assertEquals(0,c.ci(),1e-14);
        assertEquals(Math.log(4)/Math.sqrt(3),c.deviationD(),1e-15);assertEquals(List.of(4,4),c.bindings().stream().map(CoggerYuAdapter.Binding::answer).toList());
    }
    @Test public void fourByFourPreservesOriginalNontransitiveRecurrence()throws Exception {
        var c=run("multiple_conflicts_4x4",4);assertEquals(16,c.matrix().get(0,3),0);assertNotEquals(8,c.matrix().get(0,3),0);
        assertEquals(.5,c.k(),1e-15);assertTrue(c.ci()>0);assertEquals(3,c.differingComparisons());
    }
    @Test public void allAnalyticalEntriesArePositiveReciprocalWithUnitDiagonal()throws Exception {
        for(var c:List.of(run("consistent_3x3",3),run("multiple_conflicts_4x4",4)))for(int i=0;i<c.matrix().size();i++)for(int j=0;j<c.matrix().size();j++) {
            assertTrue(c.matrix().get(i,j)>0);assertEquals(1,c.matrix().get(i,j)*c.matrix().get(j,i),1e-15);if(i==j)assertEquals(1,c.matrix().get(i,j),0);
        }
    }
    @Test public void ignoresNonadjacentUnrepresentableInputRatherThanRoundingIt()throws Exception {
        var a=new PairwiseComparisonMatrix(new double[][]{{1,2,3},{.5,1,2},{1./3,.5,1}});var t=table(3);
        var c=new CoggerYuAdapter().calculate(a,t,new WeightedRanking().normalize(t));assertEquals(4,c.matrix().get(0,2),0);assertEquals(3,a.get(0,2),0);
    }
    @Test public void consistentInputNeedsNoConstructionDifferencesButWeightsAreNotPerron()throws Exception {
        var c=run("consistent_3x3",3);assertEquals(0,c.differingComparisons());assertEquals(0,c.deviationD(),0);
        var perron=new PerronWeights().calculate(input("consistent_3x3"));assertNotEquals(perron.weights(),c.weights());
    }
    @Test public void matchesFrozenActualOriginalExecutableWeightsUpperAndScores()throws Exception {
        var refs=JsonParser.parseString(Files.readString(Path.of("test/MCD/consistency/decision/fixtures/cogger_yu_prechange.json"))).getAsJsonObject().getAsJsonArray("cases");
        for(var ref:refs) {
            var r=ref.getAsJsonObject();int n=r.get("size").getAsInt();var c=run(n==3?"one_conflict_3x3":"multiple_conflicts_4x4",n);
            for(int i=0;i<n;i++){assertEquals(r.getAsJsonArray("weights").get(i).getAsDouble(),c.weights().get(i),0);for(int j=0;j<n;j++)assertEquals(r.getAsJsonArray("upper").get(i).getAsJsonArray().get(j).getAsDouble(),c.upperComparisons().get(i).get(j),0);}
            for(int i=0;i<3;i++)assertEquals(r.getAsJsonArray("printedScores").get(i).getAsDouble(),c.nativeRanking().scores().get(i),5.1e-7);
        }
    }
    @Test public void currentInteractiveSurveyAlsoMatchesAdapter()throws Exception {
        var t=table(4);var c=run("multiple_conflicts_4x4",4);var data=new Double[3][4];for(int i=0;i<3;i++)for(int j=0;j<4;j++)data[i][j]=t.get(i,j);
        var previous=System.out;var p=Ranker.P;var method=Ranker.method;var info=Ranker.AdditionalInfo;var buffer=new ByteArrayOutputStream();
        try {System.setOut(new PrintStream(buffer,true,StandardCharsets.UTF_8));Ranker.P=2d;Ranker.method=ChoiceMethod.CoggerYu;Ranker.AdditionalInfo=false;
            Ranker.Survey(data,t.criteria().toArray(String[]::new),new Scanner("4\n4\n4\n0\n1\n0\n0\n"));
        }finally{System.setOut(previous);Ranker.P=p;Ranker.method=method;Ranker.AdditionalInfo=info;}
        var match=Pattern.compile("g(\\d+) score: ([0-9.,-]+)").matcher(buffer.toString(StandardCharsets.UTF_8));int count=0;
        while(match.find()){assertEquals(c.nativeRanking().scores().get(Integer.parseInt(match.group(1))-1),Double.parseDouble(match.group(2).replace(',','.')),5.1e-7);count++;}assertEquals(3,count);
    }
    @Test public void distinguishesNativeScoresFromCommonNormalizationOnHandExample() {
        var a=new PairwiseComparisonMatrix(new double[][]{{1,1},{1,1}});var table=new AlternativeTable(List.of("A","B"),List.of("x","y"),List.of(Direction.MAX,Direction.MAX),new double[][]{{2,4},{1,2}});
        var c=new CoggerYuAdapter().calculate(a,table,new WeightedRanking().normalize(table));assertEquals(List.of(.5,.5),c.weights());assertEquals(7./11,c.nativeRanking().scores().get(0),1e-15);assertEquals(2./3,c.commonRanking().scores().get(0),1e-15);
    }
    @Test public void preservesNegativeNativeMinUtilitiesWithoutClipping() {
        var a=new PairwiseComparisonMatrix(new double[][]{{1,1},{1,1}});var table=new AlternativeTable(List.of("A","B","C"),List.of("x","y"),List.of(Direction.MIN,Direction.MAX),new double[][]{{1e6,1},{1,1},{1,1}});
        var c=new CoggerYuAdapter().calculate(a,table,new WeightedRanking().normalize(table));assertTrue(c.nativeUtilities().get(0).get(0)<0);for(double s:c.nativeRanking().scores())assertTrue(Double.isFinite(s));
    }
    @Test public void leavesLegacyGlobalSettingsAndOutputUntouched()throws Exception {
        var p=Ranker.P;var method=Ranker.method;var info=Ranker.AdditionalInfo;var previous=System.out;var buffer=new ByteArrayOutputStream();
        try {Ranker.P=3d;Ranker.method=ChoiceMethod.Simple;Ranker.AdditionalInfo=true;System.setOut(new PrintStream(buffer));var c=run("consistent_3x3",3);assertEquals(4,c.matrix().get(0,2),0);assertEquals(3d,Ranker.P,0);assertEquals(ChoiceMethod.Simple,Ranker.method);assertTrue(Ranker.AdditionalInfo);assertEquals(0,buffer.size());}
        finally{Ranker.P=p;Ranker.method=method;Ranker.AdditionalInfo=info;System.setOut(previous);}
    }
    @Test public void snapshotsAreImmutableAndInputsRetained()throws Exception {
        var a=input("one_conflict_3x3");var before=a.toArray();var t=table(3);var c=new CoggerYuAdapter().calculate(a,t,new WeightedRanking().normalize(t));
        assertThrows(UnsupportedOperationException.class,()->c.weights().set(0,0d));assertThrows(UnsupportedOperationException.class,()->c.upperComparisons().get(0).set(1,99d));
        for(int i=0;i<3;i++)assertArrayEquals(before[i],a.toArray()[i],0);
        var snapshot=new CoggerYuComputation(new double[][]{{1}},new double[]{1},new double[][]{{1}},new double[]{1});snapshot.scores()[0]=99;snapshot.upperComparisons()[0][0]=99;assertEquals(1,snapshot.scores()[0],0);assertEquals(1,snapshot.upperComparisons()[0][0],0);
    }
    @Test public void nativeTiesKeepAlternativeOrder() {
        var a=new PairwiseComparisonMatrix(new double[][]{{1,1},{1,1}});var table=new AlternativeTable(List.of("B","A","C"),List.of("x","y"),List.of(Direction.MAX,Direction.MAX),new double[][]{{1,1},{1,1},{1,1}});
        var c=new CoggerYuAdapter().calculate(a,table,new WeightedRanking().normalize(table));assertEquals(List.of(1,2,3),c.nativeRanking().ranks());assertEquals("B",c.nativeRanking().winner());
    }
    @Test public void dimensionsAreValidated()throws Exception {var t=table(4);assertThrows(IllegalArgumentException.class,()->new CoggerYuAdapter().calculate(input("consistent_3x3"),t,new WeightedRanking().normalize(t)));}
    @Test public void diagnosticsReuseCoreMetrics()throws Exception {var a=input("multiple_conflicts_4x4");var c=run("multiple_conflicts_4x4",4);assertEquals(ConsistencyMetrics.saatyIndex(c.matrix()),c.ci(),0);assertEquals(ConsistencyMetrics.koczkodajIndex(c.matrix()).value(),c.k(),0);assertEquals(ResearchMetrics.logDeviation(a,c.matrix()),c.deviationD(),0);}
    @Test public void recurrenceOverflowIsReportedWithoutClippingOrSubstitution() {
        int n=13;double[][] a=new double[n][n],values=new double[2][n];
        for(int i=0;i<n;i++)for(int j=0;j<n;j++)a[i][j]=1;
        for(int i=0;i<n-1;i++){a[i][i+1]=2;a[i+1][i]=.5;}
        var names=new ArrayList<String>();var directions=new ArrayList<Direction>();
        for(int j=0;j<n;j++){names.add("c"+j);directions.add(Direction.MAX);values[0][j]=1;values[1][j]=1;}
        var table=new AlternativeTable(List.of("A","B"),names,directions,values);var matrix=new PairwiseComparisonMatrix(a);
        assertThrows(ArithmeticException.class,()->new CoggerYuAdapter().calculate(matrix,table,new WeightedRanking().normalize(table)));
    }

}
