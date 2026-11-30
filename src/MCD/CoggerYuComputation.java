package MCD;

/** Snapshot of the existing computation, without interpreting auxiliary matrices as reciprocal PCMs. */
public record CoggerYuComputation(double[][] upperComparisons, double[] criterionWeights,
                                 double[][] criterionUtilities, double[] scores) {
    public CoggerYuComputation {
        upperComparisons=copy(upperComparisons);criterionWeights=criterionWeights.clone();
        criterionUtilities=copy(criterionUtilities);scores=scores.clone();
    }
    private static double[][] copy(double[][] values) {return java.util.Arrays.stream(values).map(double[]::clone).toArray(double[][]::new);}
    @Override public double[][] upperComparisons() {return copy(upperComparisons);}
    @Override public double[] criterionWeights() {return criterionWeights.clone();}
    @Override public double[][] criterionUtilities() {return copy(criterionUtilities);}
    @Override public double[] scores() {return scores.clone();}
}
