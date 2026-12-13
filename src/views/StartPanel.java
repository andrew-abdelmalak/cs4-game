package views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import controller.GameController;
import model.characters.Explorer;
import model.characters.Fighter;
import model.characters.Hero;
import model.characters.Medic;

/**
 * Starting screen allowing the player to choose their first survivor before a match begins.
 */
@SuppressWarnings("serial")
public class StartPanel extends JPanel {
    private final GameController controller;
    private final JPanel cardsGrid = new JPanel(new GridLayout(0, 3, 14, 14));

    public StartPanel(GameController controller) {
        this.controller = controller;
        setLayout(new GridBagLayout());
        setBackground(Theme.BG);
        getAccessibleContext().setAccessibleName("Choose starting survivor");

        JPanel container = new JPanel(new BorderLayout(0, 20));
        container.setBackground(Theme.BG);
        container.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        container.setPreferredSize(new Dimension(860, 560));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(Theme.BG);

        JLabel title = new JLabel("The Last of Us: Legacy");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Choose your first survivor");
        subtitle.setFont(Theme.FONT_SUBTITLE);
        subtitle.setForeground(Theme.ACCENT);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hint = new JLabel("Cure zombies until 5 heroes are alive and no vaccines remain.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.MUTED);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(subtitle);
        header.add(Box.createVerticalStrut(4));
        header.add(hint);

        cardsGrid.setBackground(Theme.BG);

        container.add(header, BorderLayout.NORTH);
        container.add(cardsGrid, BorderLayout.CENTER);
        add(container);

        refresh();
    }

    public void refresh() {
        cardsGrid.removeAll();
        List<Hero> choices = controller.startingChoices();
        for (final Hero hero : choices) {
            cardsGrid.add(buildHeroCard(hero));
        }
        cardsGrid.revalidate();
        cardsGrid.repaint();
    }

    private Theme.FlatButton buildHeroCard(final Hero hero) {
        String role = hero.getClass().getSimpleName();
        Color accent = classColor(hero);
        String html = "<html><div style='text-align:left; padding:2px 4px;'>"
                + "<div style='font-size:13px; font-weight:bold; color:#eff6ef;'>"
                + escapeHtml(hero.getName()) + "</div>"
                + "<div style='font-size:11px; color:" + toHex(accent) + "; margin-top:2px;'>"
                + role + "</div>"
                + "<div style='font-family:monospace; font-size:11px; color:#b3c4b6; margin-top:6px;'>"
                + "HP " + hero.getMaxHp()
                + " &nbsp; AP " + hero.getMaxActions()
                + " &nbsp; ATK " + hero.getAttackDmg()
                + "</div></div></html>";

        String accessible = "Start with " + hero.getName() + ", " + role
                + ", HP " + hero.getMaxHp()
                + ", AP " + hero.getMaxActions()
                + ", ATK " + hero.getAttackDmg();

        Theme.FlatButton card = Theme.button(html, accent, accessible);
        card.setIcon(Sprites.icon(Sprites.heroSprite(hero), 40));
        card.setIconTextGap(12);
        card.setHorizontalAlignment(SwingConstants.LEFT);
        card.setPreferredSize(new Dimension(250, 96));
        card.addActionListener(e -> controller.start(hero));
        return card;
    }

    private static Color classColor(Hero hero) {
        if (hero instanceof Fighter) {
            return Theme.RUST;
        }
        if (hero instanceof Medic) {
            return Theme.ACCENT;
        }
        if (hero instanceof Explorer) {
            return Theme.AMBER;
        }
        return Theme.MOSS;
    }

    private static String toHex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
