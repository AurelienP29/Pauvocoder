import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;


/**
 * Travail réalisé par PAILLARD Aurélien et ROYER Thomas, groupe n°6
 * Usage : java PauvocoderGUI
 * KNOWN BUGS :
 * - Le fileSelect a du mal si la fenêtre est fermé sans avoir choisi un fichier
 * - La detection de click va se bloquer tant que l'on ne clique pas après la fermeture du file select
 * => Faire attention où passe la souris tant qu'aucun click dans le vide n'est fait
 */
public class PauvocoderGUI {
    // The path file for the WAV
    public static String inputPath;
    public static boolean fileSelected = false;
    public static JFileChooser fileChooser = new JFileChooser();

    public static double[] inputWav;
    public static double[] newPitchWav;
    public static double[] outputWav;

    public static double freqScale = 1.0;
    public static int currentSample = 0;
    public static double delay = 100, attn = 0.5;

    public static boolean simple = false, simpleOver = false,
            simpleOverCross = false, echo = false;
    public static boolean playWav = false;

    public static void main(String[] args) {
        setup();

        while (true) {
            // Gestionnaire de click
            if (StdDraw.isMousePressed()) {

                // Selection de fichier
                if (StdDraw.mouseX() >= 50 && StdDraw.mouseX() <= 200 &&
                        StdDraw.mouseY() >= 345 && StdDraw.mouseY() <= 405 && !fileSelected) {
                    selectFile();
                }

                if (fileSelected) {
                    // - fréquence
                    if (StdDraw.mouseX() >= 50 && StdDraw.mouseX() <= 110 &&
                            StdDraw.mouseY() >= 230 && StdDraw.mouseY() <= 260) {
                        reduceFreq();
                    }
                    // + fréquence
                    if (StdDraw.mouseX() >= 220 && StdDraw.mouseX() <= 280 &&
                            StdDraw.mouseY() >= 230 && StdDraw.mouseY() <= 260) {
                        addFreq();
                    }

                    // Simple
                    if (StdDraw.mouseX() >= 50 && StdDraw.mouseX() <= 200 &&
                            StdDraw.mouseY() >= 120 && StdDraw.mouseY() <= 180) {
                        selectOption(1);
                    }
                    // Simple Over
                    if (StdDraw.mouseX() >= 275 && StdDraw.mouseX() <= 425 &&
                            StdDraw.mouseY() >= 120 && StdDraw.mouseY() <= 180) {
                        selectOption(2);
                    }
                    // Simple Over Cross
                    if (StdDraw.mouseX() >= 500 && StdDraw.mouseX() <= 650 &&
                            StdDraw.mouseY() >= 120 && StdDraw.mouseY() <= 180) {
                        selectOption(3);

                    }
                    // Echo
                    if (StdDraw.mouseX() >= 725 && StdDraw.mouseX() <= 875 &&
                            StdDraw.mouseY() >= 120 && StdDraw.mouseY() <= 180) {
                        selectEcho();
                    }

                    // - delay
                    if (StdDraw.mouseX() >= 50 && StdDraw.mouseX() <= 110 &&
                            StdDraw.mouseY() >= 20 && StdDraw.mouseY() <= 80) {
                        reduceDelay();
                    }
                    // + delay
                    if (StdDraw.mouseX() >= 220 && StdDraw.mouseX() <= 280 &&
                            StdDraw.mouseY() >= 20 && StdDraw.mouseY() <= 80) {
                        addDelay();
                    }
                    // - attenuation
                    if (StdDraw.mouseX() >= 350 && StdDraw.mouseX() <= 410 &&
                            StdDraw.mouseY() >= 20 && StdDraw.mouseY() <= 80) {
                        reduceAttn();
                    }
                    // + attenuation
                    if (StdDraw.mouseX() >= 520 && StdDraw.mouseX() <= 580 &&
                            StdDraw.mouseY() >= 20 && StdDraw.mouseY() <= 80) {
                        addAttn();
                    }

                    // Reset
                    if (StdDraw.mouseX() >= 740 && StdDraw.mouseX() <= 860 &&
                            StdDraw.mouseY() >= 30 && StdDraw.mouseY() <= 70) {
                        reset();
                    }

                    // Play, applique tout les paramètres indiqué
                    if (StdDraw.mouseX() >= 375 && StdDraw.mouseX() <= 525 &&
                            StdDraw.mouseY() >= 230 && StdDraw.mouseY() <= 290 && !playWav) {
                        newPitchWav = Pauvocoder.resample(inputWav, freqScale);
                        if (simple) {
                            outputWav = Pauvocoder.vocodeSimple(newPitchWav, 1.0 / freqScale);
                        } else if (simpleOver) {
                            outputWav = Pauvocoder.vocodeSimpleOver(newPitchWav, 1.0 / freqScale);
                        } else if (simpleOverCross) {
                            outputWav = Pauvocoder.vocodeSimpleOverCross(newPitchWav, 1.0 / freqScale);
                        } else {
                            outputWav = newPitchWav;
                        }

                        if (echo) {
                            outputWav = Pauvocoder.echo(outputWav, delay, attn);
                        }
                        selectPlay();
                    }

                }

                StdDraw.pause(300);
            }

            // Joue l'audio modifié
            while (playWav) {
                if (StdDraw.isMousePressed() && StdDraw.mouseX() >= 575 && StdDraw.mouseX() <= 725 &&
                        StdDraw.mouseY() >= 230 && StdDraw.mouseY() <= 290) {
                    selectPlay();
                }

                if (currentSample < outputWav.length) {
                    StdAudio.play(outputWav[currentSample]);
                    currentSample++;
                } else {
                    currentSample = 0;
                    selectPlay();
                }

            }
        }

    }

    /**
     * Augmente la valeur de fréquence
     */
    public static void addFreq() {
        if (freqScale < 2.0) {
            freqScale = ((freqScale * 10) + 1) / 10;
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.filledRectangle(165, 260, 50, 25);
            StdDraw.setPenColor(Color.BLACK);
            StdDraw.text(165, 260, "" + freqScale);
            StdDraw.show();

        }

    }

    /**
     * Baisse la valeur de fréquence
     */
    public static void reduceFreq() {
        if (freqScale > 0.5) {
            freqScale = ((freqScale * 10) - 1) / 10;
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.filledRectangle(165, 260, 50, 25);
            StdDraw.setPenColor(Color.BLACK);
            StdDraw.text(165, 260, "" + freqScale);
            StdDraw.show();
        }

    }

    /**
     * Augmente la valeur du délais
     */
    public static void addDelay() {
        if (delay < 1000.0) {
            delay = delay + 50;
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.filledRectangle(165, 50, 50, 25);
            StdDraw.setPenColor(Color.BLACK);
            StdDraw.text(165, 50, "" + delay);
            StdDraw.show();

        }

    }

    /**
     * Baisse la valeur du délais
     */
    public static void reduceDelay() {
        if (delay > 50.0) {
            delay = delay - 50;
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.filledRectangle(165, 50, 50, 25);
            StdDraw.setPenColor(Color.BLACK);
            StdDraw.text(165, 50, "" + delay);
            StdDraw.show();

        }

    }

    /**
     * Augmente la valeur de l'atténuation
     */
    public static void addAttn() {
        if (attn < 1.0) {
            attn = ((attn * 10) + 1) / 10;
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.filledRectangle(465, 50, 50, 25);
            StdDraw.setPenColor(Color.BLACK);
            StdDraw.text(465, 50, "" + attn);
            StdDraw.show();

        }

    }

    /**
     * Baisse la valeur de l'atténuation
     */
    public static void reduceAttn() {
        if (attn > 0.1) {
            attn = ((attn * 10) - 1) / 10;
            StdDraw.setPenColor(Color.WHITE);
            StdDraw.filledRectangle(465, 50, 50, 25);
            StdDraw.setPenColor(Color.BLACK);
            StdDraw.text(465, 50, "" + attn);
            StdDraw.show();
        }
    }

    /**
     * Affiche la fenettre pour selectionner un fichier
     */
    public static void setup() {
        fileChooser.setCurrentDirectory(new File("."));
        fileChooser.setAcceptAllFileFilterUsed(false);
        fileChooser.setFileFilter(new FileNameExtensionFilter("Wav file", "wav"));

        StdDraw.setCanvasSize(900, 500);
        StdDraw.setXscale(0, 900);
        StdDraw.setYscale(0, 500);
        StdDraw.enableDoubleBuffering();
        StdDraw.clear();

        Font font = new Font("Arial", Font.BOLD, 40);
        StdDraw.setFont(font);
        StdDraw.text(450, 460, "Pauvocodeur");

        font = new Font("Arial", Font.PLAIN, 20);
        StdDraw.setFont(font);
        StdDraw.rectangle(125, 375, 75, 30);
        StdDraw.text(125, 375, "Select a file");
        StdDraw.text(250, 375, "File : ");

        StdDraw.show();

    }

    /**
     * Affiche les options dès qu'un fichier est selectionné
     */
    public static void addedSetup() {

        StdDraw.setPenColor(StdDraw.LIGHT_GRAY);
        StdDraw.filledRectangle(125, 375, 75, 30);
        StdDraw.setPenColor(StdDraw.BLACK);
        StdDraw.rectangle(125, 375, 75, 30);
        StdDraw.text(125, 375, "Select a file");

        StdDraw.textLeft(50, 310, "Frequence Scale :");
        StdDraw.square(80, 260, 30);
        StdDraw.text(80, 260, "-");
        StdDraw.square(250, 260, 30);
        StdDraw.text(250, 260, "+");
        StdDraw.rectangle(165, 260, 55, 30);
        StdDraw.text(165, 260, "" + freqScale);

        StdDraw.rectangle(450, 260, 75, 30);
        StdDraw.text(450, 260, "Play");
        StdDraw.rectangle(650, 260, 75, 30);
        StdDraw.text(650, 260, "Pause");

        StdDraw.rectangle(125, 150, 75, 30);
        StdDraw.text(125, 150, "Simple");
        StdDraw.rectangle(350, 150, 75, 30);
        StdDraw.text(350, 150, "Simple Over");
        StdDraw.rectangle(575, 150, 75, 30);
        StdDraw.text(575, 150, "Over Cross");
        StdDraw.rectangle(800, 150, 75, 30);
        StdDraw.text(800, 150, "Echo");

        StdDraw.textLeft(50, 90, "Delay :");
        StdDraw.square(80, 50, 30);
        StdDraw.text(80, 50, "-");
        StdDraw.square(250, 50, 30);
        StdDraw.text(250, 50, "+");
        StdDraw.rectangle(165, 50, 55, 30);
        StdDraw.text(165, 50, "" + delay);

        StdDraw.textLeft(350, 90, "Attenuation :");
        StdDraw.square(380, 50, 30);
        StdDraw.text(380, 50, "-");
        StdDraw.square(550, 50, 30);
        StdDraw.text(550, 50, "+");
        StdDraw.rectangle(465, 50, 55, 30);
        StdDraw.text(465, 50, "" + attn);


        StdDraw.rectangle(800, 50, 60, 20);
        StdDraw.text(800, 50, "Reset");

        StdDraw.show();
    }


    /**
     * Permet de gérer le click sur les options de vocodeur
     *
     * @param option 1 = simple, 2 = simpleOver, 3 = simpleOverCross
     */
    public static void selectOption(int option) {
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.filledRectangle(450, 200, 450, 100);

        StdDraw.setPenColor(StdDraw.LIGHT_GRAY);
        if (option == 1) {
            simple = !simple;
            simpleOver = false;
            simpleOverCross = false;
            if (simple) {
                StdDraw.filledRectangle(125, 150, 75, 30);
            }
        } else if (option == 2) {
            simple = false;
            simpleOver = !simpleOver;
            simpleOverCross = false;
            if (simpleOver) {
                StdDraw.filledRectangle(350, 150, 75, 30);
            }
        } else if (option == 3) {
            simple = false;
            simpleOver = false;
            simpleOverCross = !simpleOverCross;
            if (simpleOverCross) {
                StdDraw.filledRectangle(575, 150, 75, 30);
            }
        }

        addedSetup();
    }


    /**
     * Permet de gérer le click sur ECHO
     */
    public static void selectEcho() {
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.filledRectangle(800, 150, 75, 30);

        echo = !echo;

        StdDraw.setPenColor(StdDraw.LIGHT_GRAY);

        if (echo) {
            StdDraw.filledRectangle(800, 150, 75, 30);
        }

        addedSetup();
    }

    /**
     * Permet de sélectionner un fichier, n'accepte que les fichiers en .wav
     */
    public static void selectFile() {
        int response = fileChooser.showOpenDialog(null);

        if (response == JFileChooser.APPROVE_OPTION) {
            inputPath = fileChooser.getSelectedFile().getAbsolutePath();
            inputWav = StdAudio.read(inputPath);
            outputWav = inputWav;
            fileSelected = true;

            StdDraw.textLeft(300, 375, fileChooser.getSelectedFile().getName());
            addedSetup();
            StdDraw.show();
        }

    }

    /**
     * Permet de gérer le click sur PLAY
     */
    public static void selectPlay() {
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.filledRectangle(450, 260, 75, 30);

        playWav = !playWav;

        StdDraw.setPenColor(Color.LIGHT_GRAY);
        if (playWav) {
            StdDraw.filledRectangle(450, 260, 75, 30);
        }

        addedSetup();
    }

    /**
     * Permet de réinitialiser le programme
     */
    public static void reset() {
        inputPath = "";
        fileSelected = false;
        fileChooser = new JFileChooser();
        inputWav = null;
        freqScale = 1.0;
        newPitchWav = null;
        outputWav = null;
        playWav = false;
        currentSample = 0;

        setup();
    }


}
