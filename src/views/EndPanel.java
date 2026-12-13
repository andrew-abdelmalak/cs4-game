package views;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import controller.GameController;

/**
 * End-of-match screen showing win or loss outcome, summary stats, and a Play again button.
 */
@SuppressWarnings("serial")
public class EndPanel extends JPanel {
    private final GameController controller;
    private final JLabel headlineLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel();
    private final JLabel statsLabel = new JLabel();
    private final JLabel lastEventLabel = new JLabel();

    public EndPanel(GameController controller) {
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBackground(Theme.BG);
        getAccessibleContext().setAccessibleName("Match summary");

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.LINE, 1),
                BorderFactory.createEmptyBorder(28, 36, 28, 36)));
        card.setPreferredSize(new Dimension(480, 310));

        headlineLabel.setFont(Theme.FONT_TITLE);
        headlineLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        subtitleLabel.setFont(Theme.FONT_SUBTITLE);
        subtitleLabel.setForeground(Theme.MUTED);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        statsLabel.setFont(Theme.FONT_MONO);
        statsLabel.setForeground(Theme.TEXT);
        statsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        lastEventLabel.setFont(Theme.FONT_SMALL);
        lastEventLabel.setForeground(Theme.MUTED);
        lastEventLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        Theme.FlatButton playAgain = Theme.button("Play again", Theme.ACCENT, "Play again");
        playAgain.setFont(Theme.FONT_HEADING);
        playAgain.setAlignmentX(Component.CENTER_ALIGNMENT);
        playAgain.setPreferredSize(new Dimension(170, 40));
        playAgain.setMaximumSize(new Dimension(170, 40));
        playAgain.addActionListener(e -> {
            try {
                controller.newGame();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "Failed to start a new game: " + ex.getMessage(),
                        "The Last of Us: Legacy",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        card.add(headlineLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(subtitleLabel);
        card.add(Box.createVerticalStrut(20));
        card.add(statsLabel);
        card.add(Box.createVerticalStrut(14));
        card.add(lastEventLabel);
        card.add(Box.createVerticalStrut(24));
        card.add(playAgain);

        add(card);
        refresh();
    }

    public void refresh() {
        boolean won = controller.phase() == GameController.Phase.WON;
        headlineLabel.setText(won ? "You survived" : "Game over");
        headlineLabel.setForeground(won ? Theme.ACCENT : Theme.RUST);
        subtitleLabel.setText(won
                ? "Your squad cured enough survivors and cleared every vaccine."
                : "The outbreak overwhelmed your survivors.");

        statsLabel.setText("<html><div style='text-align:center; line-height:1.6;'>"
                + "Turns played: " + controller.turn() + "<br>"
                + "Living heroes: " + controller.heroes().size() + "<br>"
                + "Zombies remaining: " + controller.zombieCount() + "<br>"
                + "Vaccines left (map / held): " + controller.vaccinesOnMap()
                + " / " + controller.vaccinesHeld()
                + "</div></html>");

        List<String> log = controller.log();
        if (!log.isEmpty()) {
            lastEventLabel.setText(log.get(log.size() - 1));
        } else {
            lastEventLabel.setText("");
        }
    }
}
