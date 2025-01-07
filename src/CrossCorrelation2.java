import java.util.Arrays;
import org.apache.commons.math3.complex.Complex;
import org.apache.commons.math3.transform.*;

public class CrossCorrelation2 {

    public static double[] crosscorrelation(double[] sig1, double[] sig2) {
        int length = sig1.length;
        int n = 1;
        while (n < length * 2) {
            n <<= 1;
        }

        FastFourierTransformer fft = new FastFourierTransformer(DftNormalization.STANDARD);

        Complex[] fftSig1 = fft.transform(Arrays.copyOf(sig1, n), TransformType.FORWARD);
        Complex[] fftSig2 = fft.transform(Arrays.copyOf(sig2, n), TransformType.FORWARD);

        for (int i = 0; i < fftSig2.length; i++) {
            fftSig2[i] = fftSig2[i].conjugate();
        }

        Complex[] product = new Complex[n];
        for (int i = 0; i < n; i++) {
            product[i] = fftSig1[i].multiply(fftSig2[i]);
        }

        Complex[] ifftProduct = fft.transform(product, TransformType.INVERSE);

        double[] result = new double[length * 2 - 1];
        for (int i = 0; i < result.length; i++) {
            result[i] = ifftProduct[i].getReal();
        }

        return result;
    }
}