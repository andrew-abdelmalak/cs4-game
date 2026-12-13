package views;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import controller.GameController;

/**
 * Top-level Swing window coordinating start, active gameplay, and end screens via {@link CardLayout}.
 */
@SuppressWarnings("serial")
public class MainFrame extends JFrame implements GameController.Listener {
    private static final String CARD_START = "START";
    private static final String CARD_GAME = "GAME";
    private static final String CARD_END = "END";

    private final GameController controller;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(cardLayout);

    private final StartPanel startPanel;
    private final BoardPanel boardPanel;
    private final HeroPanel heroPanel;
    private final ActionBar actionBar;
    private final LogPanel logPanel;
    private final EndPanel endPanel;

    private GameController.Phase lastPhase;

    public MainFrame(GameController controller) {
        super("The Last of Us: Legacy");
        this.controller = controller;

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 700));
        setPreferredSize(new Dimension(1120, 780));
        getContentPane().setBackground(Theme.BG);
        getAccessibleContext().setAccessibleName("The Last of Us: Legacy");

        this.startPanel = new StartPanel(controller);
        this.boardPanel = new BoardPanel(controller);
        this.heroPanel = new HeroPanel(controller);
        this.actionBar = new ActionBar(controller);
        this.logPanel = new LogPanel(controller);
        this.endPanel = new EndPanel(controller);

        JPanel eastSidebar = new JPanel(new BorderLayout(0, 0));
        eastSidebar.setBackground(Theme.BG);
        eastSidebar.setPreferredSize(new Dimension(340, 560));
        eastSidebar.add(heroPanel, BorderLayout.CENTER);
        eastSidebar.add(actionBar, BorderLayout.SOUTH);

        JPanel gameScreen = new JPanel(new BorderLayout(0, 0));
        gameScreen.setBackground(Theme.BG);
        gameScreen.add(boardPanel, BorderLayout.CENTER);
        gameScreen.add(eastSidebar, BorderLayout.EAST);
        gameScreen.add(logPanel, BorderLayout.SOUTH);

        rootPanel.setBackground(Theme.BG);
        rootPanel.add(startPanel, CARD_START);
        rootPanel.add(gameScreen, CARD_GAME);
        rootPanel.add(endPanel, CARD_END);

        setContentPane(rootPanel);
        controller.addListener(this);
        syncView();
    }

    @Override
    public void changed() {
        if (SwingUtilities.isEventDispatchThread()) {
            syncView();
        } else {
            SwingUtilities.invokeLater(this::syncView);
        }
    }

    private void syncView() {
        GameController.Phase phase = controller.phase();
        boolean phaseChanged = phase != lastPhase;
        lastPhase = phase;

        switch (phase) {
            case PICK_HERO:
                if (phaseChanged) {
                    startPanel.refresh();
                }
                actionBar.refresh();
                logPanel.refresh();
                cardLayout.show(rootPanel, CARD_START);
                break;
            case PLAYING:
                heroPanel.refresh();
                actionBar.refresh();
                logPanel.refresh();
                cardLayout.show(rootPanel, CARD_GAME);
                boardPanel.repaint();
                if (phaseChanged) {
                    SwingUtilities.invokeLater(boardPanel::requestFocusInWindow);
                }
                break;
            case WON:
            case LOST:
                heroPanel.refresh();
                actionBar.refresh();
                logPanel.refresh();
                endPanel.refresh();
                cardLayout.show(rootPanel, CARD_END);
                break;
            default:
                break;
        }
        rootPanel.revalidate();
        rootPanel.repaint();
    }
}
