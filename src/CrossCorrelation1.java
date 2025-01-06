import java.util.Arrays;

public class CrossCorrelation1 {

    public static double[] crosscorrelation(double[] sig1, double[] sig2) {
        double[] correl = new double[sig1.length];
        double[] sumCorrel = new double[sig1.length * 2 - 1];
        int slide = sig2.length - 1;

        for(int i = 0; i < sumCorrel.length; i++){

            for (int j = 0; j < sig1.length; j++) {
                if (slide + j < sig2.length && slide + j >= 0){
                    correl[j] = sig1[j] * sig2[slide + j];
                } else {
                    correl[j] = 0;
                }
            }

            sumCorrel[i] = Arrays.stream(correl).sum();
            slide--;
        }

        return sumCorrel;
    }

}
