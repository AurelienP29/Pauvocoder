import java.util.Arrays;

public class CrossCorrelation1 {

    public static double[] crosscorrelation(double[] sig1, double[] sig2) {
        int length = sig1.length;
        double[] correl = new double[length];
        double[] sumCorrel = new double[length * 2 - 1];
        int slide = length - 1;

        for(int i = 0; i < sumCorrel.length; i++){

            for (int j = 0; j < length; j++) {
                if (slide + j < length && slide + j >= 0){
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
