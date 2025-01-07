import java.util.Random;

public class Main {

    public static void main(String[] args1) {
        int size = 5000; // Taille des tableaux
        double[] sig1 = new double[size];
        double[] sig2 = new double[size];

        Random random = new Random();

        for (int i = 0; i < size; i++) {
            sig1[i] = -1 + 2 * random.nextDouble(); // Génère un double entre -1 et 1
            sig2[i] = -1 + 2 * random.nextDouble(); // Génère un double entre -1 et 1
            /*sig1[i] = i +1;
            sig2[i] = i+1;*/

        }

        long startTime = System.nanoTime();

        double[] correl = CrossCorrelation2.crosscorrelation(sig1, sig2);

        long stopTime = System.nanoTime();
        System.out.println((stopTime - startTime) + " ms");

        /*for (int i = 0; i < correl.length; i++){
            System.out.println(correl[i]);
        }*/

    }
}
