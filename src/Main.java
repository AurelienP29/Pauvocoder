public class Main {

    public static void main(String[] args) {
        double[] sig1 = new double[10];
        double[] sig2 = new double[10];

        for (int i = 1; i <= 10; i++) {
            sig1[i - 1] = i;
            sig2[i - 1] = i;
        }

        double[] correl = CrossCorrelation1.crosscorrelation(sig1, sig2);

        for (int i = 0; i < correl.length; i++){
            System.out.println(correl[i]);
        }
    }
}
