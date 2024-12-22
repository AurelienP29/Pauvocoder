import java.util.Arrays;

import static java.lang.System.exit;

/**
 * Travail réalisé par PAILLARD Aurélien et ROYER Thomas, groupe n°6
 */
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
        double freqScale = Double.parseDouble(args[1]);
        String outPutFile = wavInFile.split("\\.")[0] + "_" + freqScale + "_";

        // Open input .wev file
        double[] inputWav = StdAudio.read(wavInFile);

        // Resample test
        double[] newPitchWav = resample(inputWav, freqScale);
        StdAudio.save(outPutFile + "Resampled.wav", newPitchWav);
        System.out.println("------------------------------------------------");

        // Simple dilatation
        double[] outputWav = vocodeSimple(newPitchWav, 1.0 / freqScale);
        StdAudio.save(outPutFile + "Simple.wav", outputWav);
        System.out.println("------------------------------------------------");

        // Simple dilatation with overlaping
        outputWav = vocodeSimpleOver(newPitchWav, 1.0 / freqScale);
        StdAudio.save(outPutFile + "SimpleOver.wav", outputWav);
        System.out.println("------------------------------------------------");

        // Simple dilatation with overlaping and maximum cross correlation search
        outputWav = vocodeSimpleOverCross(newPitchWav, 1.0 / freqScale);
        StdAudio.save(outPutFile + "SimpleOverCross.wav", outputWav);
        System.out.println("------------------------------------------------");

        joue(outputWav);

        // Some echo above all
        outputWav = echo(outputWav, 100, 0.5);
        StdAudio.save(outPutFile + "SimpleOverCrossEcho.wav", outputWav);


    }

    /**
     * Resample inputWav with freqScale
     *
     * @param inputWav  the wav file to resample
     * @param freqScale the frequency of the resample
     * @return resampled wav
     */
    public static double[] resample(double[] inputWav, double freqScale) {
        System.out.println("\033[1mresample :\033[0m");
        System.out.println("    inputWav Length : " + inputWav.length);
        double[] newWav;

        if (freqScale > 1) {
            double subtractSample = (freqScale - 1) / freqScale;
            // Nouveau tableau de taille réduite
            newWav = new double[(int) (inputWav.length -
                    (inputWav.length * subtractSample))];
        } else if (freqScale < 1) {
            double addedSample = (1 - freqScale) / freqScale;
            // Nouveau tableau de taille augmenté
            newWav = new double[(int) (inputWav.length +
                    (inputWav.length * addedSample))];

        } else {
            newWav = new double[inputWav.length];
        }

        System.out.println("    NewWav Length   : " + newWav.length);

        // Compteur du WAV original
        double inputCounter = 0;
        // Compteur du nouveau WAV
        int newCounter = 0;

        while (inputCounter < inputWav.length && newCounter < newWav.length) {
            newWav[newCounter] = inputWav[(int) (inputCounter)];

            newCounter++;
            // Saut de taille de fréquence pour ajouter / supprimer des samples
            inputCounter += freqScale;
        }

        return newWav;

    }

    /**
     * Simple dilatation, without any overlapping
     *
     * @param inputWav   the wav file
     * @param dilatation factor
     * @return dilated wav
     */
    public static double[] vocodeSimple(double[] inputWav, double dilatation) {
        System.out.println("\033[1mvocodeSimple :\033[0m");
        System.out.println("    inputWav Length : " + inputWav.length);
        // Taille du saut (illustration représentative)
        int seqJump = (int) (dilatation * SEQUENCE);
        double[] newWav = new double[(int) (inputWav.length / dilatation)];

        int inputCounter = 0, newCounter = 0;

        if (dilatation < 1) {
            // Taille de sequence ajouté
            int seqAdded = SEQUENCE - seqJump;

            while (inputCounter < inputWav.length
                    && newCounter < newWav.length) {

                // Copie la sequence actuelle
                for (int i = 0; i < SEQUENCE && inputCounter < inputWav.length &&
                        newCounter < newWav.length; i++) {

                    newWav[newCounter] = inputWav[inputCounter];
                    inputCounter++;
                    newCounter++;
                }

                // Reviens en arrière
                inputCounter -= seqAdded;
            }
            System.out.println("    last input newWav : " +
                    newWav[newWav.length - 1]);
            return newWav;

        } else if (dilatation > 1) {
            // Taille de sequence supprimé
            int seqRemoved = (seqJump - SEQUENCE);

            while (inputCounter < inputWav.length
                    && newCounter < newWav.length) {

                // Copie la sequence actuelle
                for (int i = 0; i < SEQUENCE && inputCounter < inputWav.length &&
                        newCounter < newWav.length; i++) {

                    newWav[newCounter] = inputWav[inputCounter];
                    inputCounter++;
                    newCounter++;
                }

                // Saute l'interval
                inputCounter += seqRemoved;
            }
            System.out.println("    last input newWav : " +
                    newWav[newWav.length - 1]);
            return newWav;


        } else {
            System.out.println("    No dilatation (dilatation = 1), " +
                    "no changes to inputWav");
            return inputWav;
        }
    }

    /**
     * Simple dilatation, with overlapping
     *
     * @param inputWav   the WAV file
     * @param dilatation factor
     * @return dilated wav
     */
    public static double[] vocodeSimpleOver(double[] inputWav, double dilatation) {
        System.out.println("\033[1mvocodeSimpleOver :\033[0m");
        System.out.println("    inputWav Length : " + inputWav.length);
        // Taille du saut (illustration représentative)
        int seqJump = (int) (dilatation * SEQUENCE) - OVERLAP;
        double attenuation = 1.0 / OVERLAP;
        double[] newWav = new double[(int) (inputWav.length / dilatation)];
        System.out.println("    NewWav Length   : " + newWav.length);

        int inputCounter = 0, newCounter = 0;
        int currentSeq = 0;


        if (dilatation < 1) {
            // Taille de sequence ajouté
            int seqAdded = SEQUENCE - seqJump;

            while (inputCounter < inputWav.length &&
                    newCounter < newWav.length) {

                while (currentSeq < SEQUENCE && inputCounter < inputWav.length &&
                        newCounter < newWav.length) {

                    // Copie le premier OVERLAP avec attenuation
                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {

                            newWav[newCounter] = inputWav[inputCounter] *
                                    (attenuation * currentSeq);
                        } else {
                            // Combine si une fréquence existe déjà
                            double addition = newWav[newCounter] +
                                    (inputWav[inputCounter] *
                                            (attenuation * currentSeq));

                            newWav[newCounter] = addition;
                        }

                        // Copie la sequence jusqu'au deuxième OVERLAP
                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                // Copie le deuxième OVERLAP
                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length &&
                        newCounter < newWav.length; i--) {


                    newWav[newCounter] = inputWav[inputCounter] *
                            (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }

                // Sort de la boucle si arrivé a la fin des WAV
                if (newCounter >= newWav.length ||
                        inputCounter >= inputWav.length) {
                    break;
                }

                // Recule pour supperposer les OVERLAP
                newCounter -= OVERLAP;
                // Reviens en arrière
                inputCounter -= seqAdded;
                currentSeq = 0;
            }

            System.out.println("    last input newWav : " +
                    newWav[newWav.length - 1]);
            return newWav;


        } else if (dilatation > 1) {
            // Taille de sequence supprimé
            int seqRemoved = seqJump - SEQUENCE;

            while (inputCounter < inputWav.length &&
                    newCounter < newWav.length) {

                while (currentSeq < SEQUENCE && inputCounter < inputWav.length &&
                        newCounter < newWav.length) {

                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {
                            newWav[newCounter] = inputWav[inputCounter] *
                                    (attenuation * currentSeq);
                        } else {

                            double addition = (newWav[newCounter] +
                                    (inputWav[inputCounter] *
                                            (attenuation * currentSeq)));

                            newWav[newCounter] = addition;
                        }

                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length &&
                        newCounter < newWav.length; i--) {

                    newWav[newCounter] = inputWav[inputCounter] *
                            (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }


                newCounter -= OVERLAP;

                // Saute la séquence supprimé
                inputCounter += seqRemoved;
                currentSeq = 0;

            }

            System.out.println("    last input newWav : " +
                    newWav[newWav.length - 1]);
            return newWav;

        } else {
            System.out.println("    No dilatation (dilatation = 1), " +
                    "no changes to inputWav");
            return inputWav;
        }
    }

    /**
     * Simple dilatation, with overlapping and maximum cross correlation search
     *
     * @param inputWav   the WAV file
     * @param dilatation factor
     * @return dilated wav
     */
    public static double[] vocodeSimpleOverCross(double[] inputWav, double dilatation) {
        System.out.println("\033[1mvocodeSimpleOverCross\033[0m :");
        System.out.println("    inputWav Length : " + inputWav.length);

        // Taille du saut (illustration représentative)
        int seqJump = (int) (dilatation * SEQUENCE) - OVERLAP;
        double attenuation = 1.0 / OVERLAP;
        double[] newWav = new double[(int) (inputWav.length / dilatation)];
        System.out.println("    newWav Length   : " + newWav.length);
        int inputCounter = 0, newCounter = 0;
        int currentSeq = 0;
        int decStart, indexMaxCorrel = 0;

        if (dilatation < 1) {
            int seqAdded = SEQUENCE - seqJump; // Taille de sequence ajouté

            while (inputCounter < inputWav.length &&
                    newCounter < newWav.length) {

                while (currentSeq < SEQUENCE && inputCounter < inputWav.length &&
                        newCounter < newWav.length) {

                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {
                            newWav[newCounter] = inputWav[inputCounter] *
                                    (attenuation * currentSeq);
                        } else {
                            double addition = (newWav[newCounter] +
                                    (inputWav[inputCounter] *
                                            (attenuation * currentSeq)));

                            newWav[newCounter] = addition;
                        }

                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length &&
                        newCounter < newWav.length; i--) {

                    newWav[newCounter] = inputWav[inputCounter] *
                            (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }

                if (newCounter >= newWav.length ||
                        inputCounter >= inputWav.length) {
                    break;
                }

                newCounter -= OVERLAP;

                // Récupère le début du decStart
                decStart = inputCounter - OVERLAP;

                inputCounter -= indexMaxCorrel;
                inputCounter -= seqAdded;

                double[] seekBestCorrel = new double[SEEK_WINDOW];
                int seekLimit = inputCounter + SEEK_WINDOW;
                System.out.println("    CrossCorrelation Search from " +
                        inputCounter + " to " + seekLimit +
                        " :");


                // Crée le tableau de correlation pour chaque OVERLAP possible
                for (int i = 0, offset = inputCounter;
                     offset < inputCounter + SEEK_WINDOW &&
                             inputCounter + SEEK_WINDOW < inputWav.length;
                     i++, offset++) {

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
                System.out.println("            - Best Correlation Index: " +
                        indexMaxCorrel);
                inputCounter += indexMaxCorrel; //indexMaxCorrel = best offset
                System.out.println("            - Updated Input Counter : " +
                        inputCounter);


                currentSeq = 0;
            }
            System.out.println("    last input newWav : " +
                    newWav[newWav.length - 1]);
            return newWav;


        } else if (dilatation > 1) {
            int seqRemoved = seqJump - SEQUENCE; // Taille de sequence supprimé

            while (inputCounter < inputWav.length &&
                    newCounter < newWav.length) {

                while (currentSeq < SEQUENCE && inputCounter < inputWav.length &&
                        newCounter < newWav.length) {

                    if (currentSeq < OVERLAP) {
                        if (newWav[newCounter] == 0) {
                            newWav[newCounter] = inputWav[inputCounter] *
                                    (attenuation * currentSeq);
                        } else {
                            double addition = (newWav[newCounter] +
                                    (inputWav[inputCounter] *
                                            (attenuation * currentSeq)));

                            newWav[newCounter] = addition;
                        }

                    } else {
                        newWav[newCounter] = inputWav[inputCounter];
                    }

                    currentSeq++;
                    newCounter++;
                    inputCounter++;
                }

                for (int i = OVERLAP; i > 0 && inputCounter < inputWav.length &&
                        newCounter < newWav.length; i--) {

                    newWav[newCounter] = inputWav[inputCounter] *
                            (attenuation * i);

                    newCounter++;
                    inputCounter++;
                }

                newCounter -= OVERLAP;
                decStart = inputCounter - OVERLAP;

                inputCounter -= indexMaxCorrel;
                inputCounter += seqRemoved;

                double[] seekBestCorrel = new double[SEEK_WINDOW];
                int seekLimit = inputCounter + SEEK_WINDOW;
                System.out.println("    CrossCorrelation Search from " +
                        inputCounter + " to " + seekLimit +
                        " :");


                for (int i = 0, offset = inputCounter;
                     offset < inputCounter + SEEK_WINDOW &&
                             inputCounter + SEEK_WINDOW < inputWav.length;
                     i++, offset++) {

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
                System.out.println("            - Best Correlation Index: " +
                        indexMaxCorrel);
                inputCounter += indexMaxCorrel; //indexMaxCorrel = best offset
                System.out.println("            - Updated Input Counter : " +
                        inputCounter);

                currentSeq = 0;

            }
            System.out.println("    last input newWav : " +
                    newWav[newWav.length - 1]);
            return newWav;

        } else {
            System.out.println("    No dilatation (dilatation = 1), " +
                    "no changes to inputWav");
            return inputWav;
        }
    }


    /**
     * Fill a double[] with the correlation score for a possible OVERLAP
     *
     * @param wav      the WAV file
     * @param offset   the offset starting point to compare
     * @param decStart the original stating point
     */
    public static double[] crossCorrel(double[] wav, int offset, int decStart) {
        // list of doubles to save the "scores of each overlap" => make an avg of it to get ttl score of correleation ?
        double[] corr = new double[OVERLAP];
        int incStop = +offset + OVERLAP; // end of increase

        for (int i = decStart, j = 0;
             i < decStart + OVERLAP && decStart + OVERLAP < wav.length
                     && incStop < wav.length;
             i++, j++) {

            corr[j] = wav[decStart + j] * wav[incStop - j];
        }
        return corr;
    }


    /**
     * Play the wav and display the current graph
     *
     * @param wav the WAV file
     */
    public static void joue(double[] wav) {
        // Taille de l'affichage maximal de fréquence
        int windowSize = 5000;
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
    }

    /**
     * Add an echo to the wav
     *
     * @param input   the WAV file
     * @param delayMs in msec
     * @param attn    the attenuation, between 0 and 1
     * @return wav with echo
     */
    public static double[] echo(double[] input, double delayMs, double attn) {
        System.out.println("\033[m1echo\033[0m : ");
        System.out.println("    input Length    : " + input.length);
        int delaySamples = (int) Math.round(delayMs * (SEQUENCE / 100.0));
        double[] echoedWav = new double[input.length + delaySamples];
        System.out.println("    echoedWav Length: " + echoedWav.length);

        // Copy the original wav
        System.arraycopy(input, 0, echoedWav, 0, input.length);

        // Add the echo
        for (int i = 0; i < input.length &&
                delaySamples + i < echoedWav.length; i++) {

            echoedWav[delaySamples + i] += input[i] * attn;

            // Make sure it stays between -1 and 1
            if (echoedWav[delaySamples + i] > 1.0) {
                echoedWav[delaySamples + i] = 1.0;
            } else if (echoedWav[delaySamples + i] < -1.0) {
                echoedWav[delaySamples + i] = -1.0;
            }

        }

        System.out.println("    last input echoedWav: " + echoedWav.length);
        return echoedWav;
    }

    /**
     * Display the waveform
     *
     * @param wav the WAV file
     */
    public static void displayWaveform(double[] wav) {

        initWindow(wav.length);
        StdDraw.clear();
        // Ligne de l'abscisse
        StdDraw.setPenColor(StdDraw.GRAY);
        StdDraw.line(0, 0, wav.length, 0);

        // Toute les fréquences actuelles
        StdDraw.setPenColor(StdDraw.BLUE);
        for (int i = 1; i < wav.length; i += 20) {
            StdDraw.line(i, -wav[i], i, wav[i]);
        }
        StdDraw.show();
    }


    private static boolean isWindowInit = false;

    public static void initWindow(int windowSize) {
        // Initialise la fenêtre une seule fois, pour la recréer au besoin
        // Si par exemple l'on cherche a afficher toute les fréquence, pas de manière progressive
        if (!isWindowInit) {
            StdDraw.enableDoubleBuffering();
            StdDraw.setCanvasSize(1700, 750);
            StdDraw.setXscale(0, windowSize);
            StdDraw.setYscale(-1, 1);
            isWindowInit = true;
        }
    }


}
