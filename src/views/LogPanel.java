package views;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import controller.GameController;

/**
 * Read-only scrollable event log panel that auto-scrolls to the newest entry.
 */
@SuppressWarnings("serial")
public class LogPanel extends JPanel {
    private final GameController controller;
    private final JTextArea textArea = new JTextArea();
    private int renderedCount = 0;

    public LogPanel(GameController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 4));
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(6, 12, 8, 12)));
        setPreferredSize(new Dimension(100, 130));
        getAccessibleContext().setAccessibleName("Event log panel");

        JLabel title = new JLabel("EVENT LOG");
        title.setFont(Theme.FONT_SMALL);
        title.setForeground(Theme.MUTED);
        add(title, BorderLayout.NORTH);

        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setFont(Theme.FONT_MONO);
        textArea.setBackground(Theme.BG);
        textArea.setForeground(Theme.TEXT);
        textArea.setCaretColor(Theme.ACCENT);
        textArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        textArea.getAccessibleContext().setAccessibleName("Game event log");

        JScrollPane scroll = new JScrollPane(textArea);
        Theme.styleScrollPane(scroll);
        add(scroll, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        List<String> entries = controller.log();
        if (entries.size() < renderedCount) {
            textArea.setText("");
            renderedCount = 0;
        }
        if (entries.size() > renderedCount) {
            StringBuilder sb = new StringBuilder();
            for (int i = renderedCount; i < entries.size(); i++) {
                if (i > 0) {
                    sb.append('\n');
                }
                sb.append(entries.get(i));
            }
            textArea.append(sb.toString());
            renderedCount = entries.size();
            textArea.setCaretPosition(textArea.getDocument().getLength());
        }
    }
}
