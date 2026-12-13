package views;

import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import controller.GameController;
import model.characters.Direction;
import model.characters.Hero;

/**
 * Desktop Swing entry point for The Last of Us: Legacy, supporting an optional {@code --screenshot <path>} flag.
 */
public final class GuiMain {
    private static final String HEROES_FILENAME = "heroes.csv";

    private GuiMain() {
    }

    public static void main(String[] args) {
        final String screenshotPath = parseScreenshotArg(args);
        SwingUtilities.invokeLater(() -> launch(screenshotPath));
    }

    private static String parseScreenshotArg(String[] args) {
        if (args == null) {
            return null;
        }
        for (int i = 0; i < args.length - 1; i++) {
            if ("--screenshot".equals(args[i]) && args[i + 1] != null && !args[i + 1].isEmpty()) {
                return args[i + 1];
            }
        }
        return null;
    }

    private static void launch(String screenshotPath) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Default cross-platform Metal look-and-feel remains active.
        }

        String heroesPath;
        try {
            heroesPath = resolveHeroesCsv();
        } catch (IOException e) {
            showError("Could not locate heroes.csv next to the application or in the JAR resources.\n"
                    + e.getMessage());
            System.exit(1);
            return;
        }

        GameController controller = new GameController(heroesPath);
        try {
            controller.newGame();
        } catch (Exception e) {
            showError("Failed to load heroes from " + heroesPath + ":\n" + e.getMessage());
            System.exit(1);
            return;
        }

        MainFrame frame = new MainFrame(controller);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        if (screenshotPath != null) {
            List<Hero> choices = controller.startingChoices();
            if (!choices.isEmpty()) {
                controller.start(choices.get(0));
                controller.move(Direction.UP);
                controller.move(Direction.RIGHT);
            }
            frame.validate();
            SwingUtilities.invokeLater(() -> captureAndExit(frame, screenshotPath));
        }
    }

    private static String resolveHeroesCsv() throws IOException {
        File localFile = new File(HEROES_FILENAME);
        if (localFile.isFile()) {
            return localFile.getPath();
        }
        try (InputStream resource = GuiMain.class.getResourceAsStream("/" + HEROES_FILENAME)) {
            if (resource == null) {
                throw new IOException("Missing ./" + HEROES_FILENAME + " and classpath resource /" + HEROES_FILENAME);
            }
            File temp = File.createTempFile("last-of-us-heroes-", ".csv");
            temp.deleteOnExit();
            Files.copy(resource, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return temp.getAbsolutePath();
        }
    }

    private static void captureAndExit(MainFrame frame, String screenshotPath) {
        try {
            Container content = frame.getContentPane();
            int w = Math.max(1, content.getWidth());
            int h = Math.max(1, content.getHeight());
            BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            try {
                g2.setColor(Theme.BG);
                g2.fillRect(0, 0, w, h);
                content.paint(g2);
            } finally {
                g2.dispose();
            }

            File outFile = new File(screenshotPath);
            File parent = outFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            ImageIO.write(image, "png", outFile);
            frame.dispose();
            System.exit(0);
        } catch (IOException e) {
            showError("Failed to write screenshot to " + screenshotPath + ":\n" + e.getMessage());
            frame.dispose();
            System.exit(1);
        }
    }

    private static void showError(String message) {
        JOptionPane.showMessageDialog(null, message, "The Last of Us: Legacy", JOptionPane.ERROR_MESSAGE);
    }
}
