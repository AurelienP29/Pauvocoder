import java.util.Arrays;

import static java.lang.System.exit;
import static java.lang.System.in;

public class Pauvocoder {

    // Processing SEQUENCE size (100 msec with 44100Hz samplerate)
    final static int SEQUENCE = StdAudio.SAMPLE_RATE / 10;

    // Overlapping size (20 msec)
    final static int OVERLAP = SEQUENCE / 5;
    // Best OVERLAP offset seeking window (15 msec)
    final static int SEEK_WINDOW = 3 * OVERLAP / 4;

    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("usage: pauvocoder <input.wav> <freqScale>\n");
            exit(1);
        }


        String wavInFile = args[0];
        double freqScale = Double.valueOf(args[1]);
        String outPutFile = wavInFile.split("\\.")[0] + "_" + freqScale + "_";

        // Open input .wev file
        double[] inputWav = StdAudio.read(wavInFile);

        // Resample test
        double[] newPitchWav = resample(inputWav, freqScale);
        StdAudio.save(outPutFile + "Resampled.wav", newPitchWav);

        // Simple dilatation
        double[] outputWav = vocodeSimple(newPitchWav, 1.0 / freqScale);
        StdAudio.save(outPutFile + "Simple.wav", outputWav);

        // Simple dilatation with overlaping
        outputWav = vocodeSimpleOver(newPitchWav, 1.0 / freqScale);
        StdAudio.save(outPutFile + "SimpleOver.wav", outputWav);

        // Simple dilatation with overlaping and maximum cross correlation search
        outputWav = vocodeSimpleOverCross(newPitchWav, 1.0 / freqScale);
        StdAudio.save(outPutFile + "SimpleOverCross.wav", outputWav);

        /*joue(outputWav);*/

        // Some echo above all
        outputWav = echo(outputWav, 100, 0.5);
        StdAudio.save(outPutFile + "SimpleOverCrossEcho.wav", outputWav);


    }

    /**
     * Resample inputWav with freqScale
     *
     * @param inputWav
     * @param freqScale
     * @return resampled wav
     */
    public static double[] resample(double[] inputWav, double freqScale) {
        double[] newWav;

        if (freqScale > 1) {
            double substractSample = (freqScale - 1) / freqScale;
            newWav = new double[(int) (inputWav.length - (inputWav.length * substractSample))]; // Nouveau tableau, de la taille de toutes les sequences sans les sauté

        } else if (freqScale < 1) {
            double addedSample = (1 - freqScale) / freqScale;
            newWav = new double[(int) (inputWav.length + (inputWav.length * addedSample))]; // Nouveau tableau, de la taille de toutes les sequences sans les sauté

        } else {
            newWav = new double[inputWav.length];
        }

        double inputCounter = 0;
        int newCounter = 0;

        while (inputCounter < inputWav.length && newCounter < newWav.length) {
            newWav[newCounter] = inputWav[(int) (inputCounter)];

            newCounter++;
            inputCounter += freqScale;
        }

        return newWav;

    }

    /**
     * Simple dilatation, without any overlapping
     *
     * @param inputWav
     * @param dilatation factor
     * @return dilated wav
     */
    public static double[] vocodeSimple(double[] inputWav, double dilatation) {
        int seqJump = (int) (dilatation * SEQUENCE); // Taille du saut (illustration représentative)
        double[] newWav = new double[(int) (inputWav.length / dilatation)]; // Nouveau tableau de la bonne taille
        int inputCounter = 0, newCounter = 0;

        if (dilatation < 1) {
            int seqAdded = SEQUENCE - seqJump; // Taille de sequence ajouté

            while (inputCounter < inputWav.length && newCounter < newWav.length) {
                // Copie la sequence actuelle
                for (int i = 0; i < SEQUENCE && inputCounter < inputWav.length && newCounter < newWav.length; i++) {
                    newWav[newCounter] = inputWav[inputCounter];
                    inputCounter++;
                    newCounter++;
                }
                // Reviens en arrière
                inputCounter -= seqAdded;
            }
            return newWav;

        } else if (dilatation > 1) {
            int seqRemoved = (seqJump - SEQUENCE); // Taille de sequence supprimé

            while (inputCounter < inputWav.length && newCounter < newWav.length) {
                // Copie la sequence actuelle
                for (int i = 0; i < SEQUENCE && inputCounter < inputWav.length && newCounter < newWav.length; i++) {
                    newWav[newCounter] = inputWav[inputCounter];
                    inputCounter++;
                    newCounter++;
                }
                // Saute l'interval
                inputCounter += seqRemoved;
            }
            return newWav;
        } else {
            return inputWav;
        }
    }

    /**
     * Simple dilatation, with overlapping
     *
     * @param inputWav
     * @param dilatation factor
     * @return dilated wav
     */
    public static double[] vocodeSimpleOver(double[] inputWav, double dilatation) {
        int seqJump = (int) (dilatation * SEQUENCE) - OVERLAP; // Taille du saut (illustration représentative)
        double attenuation = 1.0 / OVERLAP;
        double[] newWav = new double[(int) (inputWav.length / dilatation)]; // Nouveau tableau de la bonne taille

        int inputCounter = 0, newCounter = 0;
        int currentSeq = 0;


        if (dilatation < 1) {
            int seqAdded = SEQUENCE - seqJump; // Taille de sequence ajouté

            while (inputCounter < inputWav.length && newCounter < newWav.length) {
                while (currentSeq < SEQUENCE && inputCounter < inputWav.length && newCounter < newWav.length) {

                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {
                            newWav[newCounter] = inputWav[inputCounter] * (attenuation * currentSeq);
                        } else {
                            double addition = (newWav[newCounter] + (inputWav[inputCounter] * (attenuation * currentSeq)));
                            newWav[newCounter] = addition;
                        }

                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length && newCounter < newWav.length; i--) {
                    newWav[newCounter] = inputWav[inputCounter] * (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }

                if (newCounter >= newWav.length || inputCounter >= inputWav.length) {
                    break;
                }

                newCounter -= OVERLAP;

                inputCounter -= seqAdded;
                currentSeq = 0;
            }
            return newWav;


        } else if (dilatation > 1) {
            int seqRemoved = seqJump - SEQUENCE; // Taille de sequence supprimé

            while (inputCounter < inputWav.length && newCounter < newWav.length) {
                while (currentSeq < SEQUENCE && inputCounter < inputWav.length && newCounter < newWav.length) {

                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {
                            newWav[newCounter] = inputWav[inputCounter] * (attenuation * currentSeq);
                        } else {
                            double addition = (newWav[newCounter] + (inputWav[inputCounter] * (attenuation * currentSeq)));
                            newWav[newCounter] = addition;
                        }

                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length && newCounter < newWav.length; i--) {
                    newWav[newCounter] = inputWav[inputCounter] * (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }


                newCounter -= OVERLAP;


                inputCounter += seqRemoved;
                currentSeq = 0;

            }
            return newWav;

        } else {
            return inputWav;
        }
    }

    /**
     * Simple dilatation, with overlapping and maximum cross correlation search
     *
     * @param inputWav
     * @param dilatation factor
     * @return dilated wav
     */
    public static double[] vocodeSimpleOverCross(double[] inputWav, double dilatation) {
        int seqJump = (int) (dilatation * SEQUENCE) - OVERLAP; // Taille du saut (illustration représentative)
        double attenuation = 1.0 / OVERLAP;
        double[] newWav = new double[(int) (inputWav.length / dilatation)]; // Nouveau tableau de la bonne taille

        int inputCounter = 0, newCounter = 0;
        int currentSeq = 0;
        int decStart = 0, indexMaxCorrel = 0;
        ;

        if (dilatation < 1) {
            int seqAdded = SEQUENCE - seqJump; // Taille de sequence ajouté

            while (inputCounter < inputWav.length && newCounter < newWav.length) {
                while (currentSeq < SEQUENCE && inputCounter < inputWav.length && newCounter < newWav.length) {

                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {
                            newWav[newCounter] = inputWav[inputCounter] * (attenuation * currentSeq);
                        } else {
                            double addition = (newWav[newCounter] + (inputWav[inputCounter] * (attenuation * currentSeq)));
                            newWav[newCounter] = addition;
                        }

                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length && newCounter < newWav.length; i--) {
                    newWav[newCounter] = inputWav[inputCounter] * (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }

                if (newCounter >= newWav.length || inputCounter >= inputWav.length) {
                    break;
                }

                newCounter -= OVERLAP;

                decStart = inputCounter - OVERLAP;

                inputCounter -= indexMaxCorrel;
                inputCounter -= seqAdded;

                double[] seekBestCorrel = new double[SEEK_WINDOW];

                for (int i = 0, offset = inputCounter; offset < inputCounter + SEEK_WINDOW && inputCounter + SEEK_WINDOW < inputWav.length; i++, offset++) {

                    double[] correl = crossCorrel(inputWav, offset, decStart);
                    seekBestCorrel[i] = Arrays.stream(correl).sum();
                }

                // find the index of the maximum correlation in seekBestCorrel => offset
                indexMaxCorrel = 0;
                for (int i = 0; i < seekBestCorrel.length; i++) {
                    if (seekBestCorrel[i] > seekBestCorrel[indexMaxCorrel]) {
                        indexMaxCorrel = i;
                    }
                }
                inputCounter += indexMaxCorrel; //indexMaxCorrel = best offset


                currentSeq = 0;
            }
            return newWav;


        } else if (dilatation > 1) {
            int seqRemoved = seqJump - SEQUENCE; // Taille de sequence supprimé

            while (inputCounter < inputWav.length && newCounter < newWav.length) {
                while (currentSeq < SEQUENCE && inputCounter < inputWav.length && newCounter < newWav.length) {

                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {
                            newWav[newCounter] = inputWav[inputCounter] * (attenuation * currentSeq);
                        } else {
                            double addition = (newWav[newCounter] + (inputWav[inputCounter] * (attenuation * currentSeq)));
                            newWav[newCounter] = addition;
                        }

                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length && newCounter < newWav.length; i--) {
                    newWav[newCounter] = inputWav[inputCounter] * (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }

                newCounter -= OVERLAP;
                decStart = inputCounter - OVERLAP;

                inputCounter -= indexMaxCorrel;
                inputCounter += seqRemoved;

                double[] seekBestCorrel = new double[SEEK_WINDOW];

                for (int i = 0, offset = inputCounter; offset < inputCounter + SEEK_WINDOW && inputCounter + SEEK_WINDOW < inputWav.length; i++, offset++) {

                    double[] correl = crossCorrel(inputWav, offset, decStart);
                    seekBestCorrel[i] = Arrays.stream(correl).sum();
                }

                // find the index of the maximum correlation in seekBestCorrel => offset
                indexMaxCorrel = 0;
                for (int i = 0; i < seekBestCorrel.length; i++) {
                    if (seekBestCorrel[i] > seekBestCorrel[indexMaxCorrel]) {
                        indexMaxCorrel = i;
                    }
                }
                inputCounter += indexMaxCorrel; //indexMaxCorrel = best offset

                currentSeq = 0;

            }
            return newWav;

        } else {
            return inputWav;
        }
    }


    /**
     * Initialize a StdDraw window if none exist
     *
     * @param wav
     * @param offset
     * @param decStart
     */
    public static double[] crossCorrel(double[] wav, int offset, int decStart) {
        double[] corr = new double[OVERLAP]; // list of doubles to save the "scores of each overlap" => make an avg of it to get ttl score of correleation ?
        int incStop = +offset + OVERLAP; // end of increase

        for (int i = decStart, j = 0; i < decStart + OVERLAP && decStart + OVERLAP < wav.length && incStop < wav.length;
             i++, j++) {

            corr[j] = wav[decStart + j] * wav[incStop - j];
        }
        return corr;
    }


    /**
     * Play the wav
     *
     * @param wav
     */
    public static void joue(double[] wav) {
        initWindow(windowSize);

        int current = 0;
        while (current + windowSize < wav.length) {
            double[] wavTemp = new double[windowSize];
            for (int i = 0; i < windowSize; i++) {
                wavTemp[i] = wav[current + i];
                StdAudio.play(wav[current + i]);
            }
            displayWaveform(wavTemp);

            current += windowSize;
        }

        StdDraw.close();
        isWindowInit = false;
//        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Add an echo to the wav
     *
     * @param input
     * @param delayMs in msec
     * @param attn
     * @return wav with echo
     */
    public static double[] echo(double[] input, double delayMs, double attn) {
        int delaySamples = (int) Math.round(delayMs * (SEQUENCE / 100.0));
        double[] echoedWav = new double[input.length + delaySamples];

        // Copy the original wav
        for (int i = 0; i < input.length; i++) {
            echoedWav[i] = input[i];
        }

        // Add the echo
        for (int i = 0; i < input.length && delaySamples + i < echoedWav.length; i++) {

            echoedWav[delaySamples + i] += input[i] * attn;

            // Make sure it stays between -1 and 1
            if (echoedWav[delaySamples + i] > 1.0) {
                echoedWav[delaySamples + i] = 1.0;
            } else if (echoedWav[delaySamples + i] < -1.0) {
                echoedWav[delaySamples + i] = -1.0;
            }

        }

        return echoedWav;
    }

    /**
     * Display the waveform
     *
     * @param wav
     */
    public static void displayWaveform(double[] wav) {
        // TODO : PB, tps de chargement d'un grand tableau wav trop grand !! => div en pls sous tab a afficher ? => condition d'activation de cette division ?
        initWindow(wav.length);
        StdDraw.clear();
        // Ligne de l'abscisse
        StdDraw.setPenColor(StdDraw.GRAY);
        StdDraw.line(0, 0, wav.length, 0);

        StdDraw.setPenColor(StdDraw.BLUE);
        for (int i = 1; i < wav.length; i += 20) {
            StdDraw.line(i, -wav[i], i, wav[i]);
        }
        StdDraw.show();
        // for (int i = 1, j = 1; j < wav.length; i++, j+=2) {
        //            StdDraw.line(i, -wav[j], i, wav[j]);
        //        }
    }

    // TODO : Fix possible pour le pb de création de window si appel displayWaveform individuel (sans joue)
    private static boolean isWindowInit = false;
    private static int windowSize = 5000;

    public static void initWindow(int windowSize) {
        if (!isWindowInit) {
            StdDraw.enableDoubleBuffering();
            StdDraw.setCanvasSize(1700, 750);
            StdDraw.setXscale(0, windowSize);
            StdDraw.setYscale(-1, 1);
            isWindowInit = true;
        }
    }


}
