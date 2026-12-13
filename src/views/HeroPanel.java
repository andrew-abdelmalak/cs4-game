package views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

import controller.GameController;
import model.characters.Character;
import model.characters.Hero;

/**
 * Side HUD displaying match counters, objective, selected survivor stats, and living squad selector.
 */
@SuppressWarnings("serial")
public class HeroPanel extends JPanel {
    private static final String OBJECTIVE_TEXT =
            "Cure zombies until 5 heroes are alive and no vaccines remain";

    private final GameController controller;
    private final JLabel turnLabel = metricLabel(Theme.TEXT);
    private final JLabel zombiesLabel = metricLabel(Theme.RUST);
    private final JLabel vaccinesLabel = metricLabel(Theme.ACCENT);
    private final JLabel spriteLabel = new JLabel();
    private final JLabel nameLabel = new JLabel();
    private final JLabel classLabel = new JLabel();
    private final HpBar hpBar = new HpBar();
    private final ApPips apPips = new ApPips();
    private final JLabel atkLabel = metricLabel(Theme.TEXT);
    private final JLabel supplyLabel = metricLabel(Theme.AMBER);
    private final JLabel vaccineHeldLabel = metricLabel(Theme.ACCENT);
    private final JLabel specialLabel = new JLabel();
    private final JLabel targetLabel = new JLabel();
    private final JLabel squadHeading = new JLabel();
    private final JPanel squadListPanel = new JPanel();

    public HeroPanel(GameController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 8));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(10, 8, 6, 10));
        getAccessibleContext().setAccessibleName("Survivor status and squad");

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setBackground(Theme.BG);
        topStack.add(buildHeaderCard());
        topStack.add(Box.createVerticalStrut(8));
        topStack.add(buildSelectedCard());

        add(topStack, BorderLayout.NORTH);
        add(buildSquadCard(), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildHeaderCard() {
        JPanel card = surfaceCard();
        JPanel metrics = rowGrid(turnLabel, zombiesLabel, vaccinesLabel);
        JLabel objective = new JLabel("<html><body style='width:220px'>" + OBJECTIVE_TEXT + "</body></html>");
        objective.setFont(Theme.FONT_SMALL);
        objective.setForeground(Theme.MUTED);
        objective.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(metrics);
        card.add(Box.createVerticalStrut(6));
        card.add(objective);
        return card;
    }

    private JPanel buildSelectedCard() {
        JPanel card = surfaceCard();
        JPanel identity = new JPanel(new BorderLayout(10, 0));
        identity.setBackground(Theme.SURFACE);
        identity.setAlignmentX(Component.LEFT_ALIGNMENT);
        spriteLabel.setPreferredSize(new Dimension(36, 36));
        spriteLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel nameBox = new JPanel();
        nameBox.setLayout(new BoxLayout(nameBox, BoxLayout.Y_AXIS));
        nameBox.setBackground(Theme.SURFACE);
        nameLabel.setFont(Theme.FONT_HEADING);
        nameLabel.setForeground(Theme.TEXT);
        classLabel.setFont(Theme.FONT_SMALL);
        classLabel.setForeground(Theme.ACCENT);
        nameBox.add(nameLabel);
        nameBox.add(classLabel);
        identity.add(spriteLabel, BorderLayout.WEST);
        identity.add(nameBox, BorderLayout.CENTER);

        hpBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        apPips.setAlignmentX(Component.LEFT_ALIGNMENT);
        specialLabel.setFont(Theme.FONT_SMALL);
        specialLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        targetLabel.setFont(Theme.FONT_SMALL);
        targetLabel.setForeground(Theme.MUTED);
        targetLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(identity);
        card.add(Box.createVerticalStrut(8));
        card.add(hpBar);
        card.add(Box.createVerticalStrut(6));
        card.add(apPips);
        card.add(Box.createVerticalStrut(8));
        card.add(rowGrid(atkLabel, supplyLabel, vaccineHeldLabel));
        card.add(Box.createVerticalStrut(6));
        card.add(specialLabel);
        card.add(Box.createVerticalStrut(3));
        card.add(targetLabel);
        return card;
    }

    private static JPanel rowGrid(JLabel a, JLabel b, JLabel c) {
        JPanel grid = new JPanel(new GridLayout(1, 3, 6, 0));
        grid.setBackground(Theme.SURFACE);
        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.add(a);
        grid.add(b);
        grid.add(c);
        return grid;
    }

    private JPanel buildSquadCard() {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        squadHeading.setFont(Theme.FONT_SMALL);
        squadHeading.setForeground(Theme.MUTED);
        card.add(squadHeading, BorderLayout.NORTH);

        squadListPanel.setLayout(new BoxLayout(squadListPanel, BoxLayout.Y_AXIS));
        squadListPanel.setBackground(Theme.BG);
        JScrollPane scroll = new JScrollPane(squadListPanel);
        Theme.styleScrollPane(scroll);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private static JPanel surfaceCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private static JLabel metricLabel(Color color) {
        JLabel label = new JLabel();
        label.setFont(Theme.FONT_MONO_BOLD);
        label.setForeground(color);
        return label;
    }

    public void refresh() {
        turnLabel.setText("Turn " + controller.turn());
        zombiesLabel.setText("Zombies " + controller.zombieCount());
        vaccinesLabel.setText("Vac " + controller.vaccinesOnMap() + "/" + controller.vaccinesHeld());

        Hero selected = controller.selected();
        if (selected == null) {
            spriteLabel.setIcon(null);
            nameLabel.setText("No survivor");
            classLabel.setText("");
            hpBar.setValues(0, 1);
            apPips.setValues(0, 0);
            atkLabel.setText("ATK -");
            supplyLabel.setText("Sup -");
            vaccineHeldLabel.setText("Vac -");
            specialLabel.setText("Special: inactive");
            specialLabel.setForeground(Theme.MUTED);
            targetLabel.setText("Target: none");
            targetLabel.setForeground(Theme.MUTED);
        } else {
            spriteLabel.setIcon(Sprites.icon(Sprites.heroSprite(selected), 32));
            nameLabel.setText(selected.getName());
            classLabel.setText(selected.getClass().getSimpleName());
            hpBar.setValues(selected.getCurrentHp(), selected.getMaxHp());
            apPips.setValues(selected.getActionsAvailable(), selected.getMaxActions());
            atkLabel.setText("ATK " + selected.getAttackDmg());
            supplyLabel.setText("Sup " + selected.getSupplyInventory().size());
            vaccineHeldLabel.setText("Vac " + selected.getVaccineInventory().size());
            boolean active = selected.isSpecialAction();
            specialLabel.setText(active ? "Special: ACTIVE" : "Special: inactive");
            specialLabel.setForeground(active ? Theme.ACCENT : Theme.MUTED);
            Character tgt = controller.currentTarget();
            targetLabel.setText(tgt == null ? "Target: none"
                    : "Target: " + tgt.getName() + " (" + tgt.getCurrentHp() + "/" + tgt.getMaxHp() + ")");
            targetLabel.setForeground(tgt == null ? Theme.MUTED : (tgt instanceof Hero ? Theme.AMBER : Theme.RUST));
        }

        rebuildSquadList(selected);
        repaint();
    }

    private void rebuildSquadList(Hero selected) {
        List<Hero> living = controller.heroes();
        squadHeading.setText("SQUAD (" + living.size() + " / 5)");
        squadListPanel.removeAll();
        for (int i = 0; i < living.size(); i++) {
            final Hero hero = living.get(i);
            String label = hero.getName() + "  HP " + hero.getCurrentHp() + "/" + hero.getMaxHp()
                    + "  AP " + hero.getActionsAvailable();
            Theme.FlatButton row = Theme.button(label, hero == selected ? Theme.ACCENT : Theme.MOSS,
                    "Select " + hero.getName());
            row.setIcon(Sprites.icon(Sprites.heroSprite(hero), 18));
            row.setHorizontalAlignment(SwingConstants.LEFT);
            row.setFont(Theme.FONT_SMALL);
            row.setHighlighted(hero == selected);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            row.addActionListener(e -> controller.select(hero));
            squadListPanel.add(row);
            if (i < living.size() - 1) {
                squadListPanel.add(Box.createVerticalStrut(4));
            }
        }
        squadListPanel.revalidate();
        squadListPanel.repaint();
    }

    @SuppressWarnings("serial")
    private static final class HpBar extends JPanel {
        private int current;
        private int max = 1;

        HpBar() { setOpaque(false); setPreferredSize(new Dimension(220, 20)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 20)); }
        void setValues(int current, int max) { this.current = current; this.max = Math.max(1, max); repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setColor(Theme.BG);
                g2.fillRoundRect(0, 0, w, h, 8, 8);
                int fillW = (int) Math.round((w - 2) * Math.max(0.0, Math.min(1.0, (double) current / (double) max)));
                if (fillW > 0) {
                    g2.setColor(Theme.hpColor(current, max));
                    g2.fillRoundRect(1, 1, fillW, h - 2, 7, 7);
                }
                g2.setColor(Theme.LINE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 8, 8);
                g2.setFont(Theme.FONT_MONO_BOLD);
                String text = "HP " + current + " / " + max;
                int tx = (w - g2.getFontMetrics().stringWidth(text)) / 2;
                int ty = (h + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
                g2.setColor(Theme.BG);
                g2.drawString(text, tx + 1, ty + 1);
                g2.setColor(Theme.TEXT);
                g2.drawString(text, tx, ty);
            } finally { g2.dispose(); }
        }
    }

    @SuppressWarnings("serial")
    private static final class ApPips extends JPanel {
        private int available;
        private int max;

        ApPips() { setOpaque(false); setPreferredSize(new Dimension(220, 18)); setMaximumSize(new Dimension(Integer.MAX_VALUE, 18)); }
        void setValues(int available, int max) { this.available = available; this.max = max; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setFont(Theme.FONT_MONO_BOLD);
                g2.setColor(Theme.MUTED);
                g2.drawString("AP ", 0, 13);
                int x = g2.getFontMetrics().stringWidth("AP ") + 2;
                for (int i = 0; i < max; i++) {
                    g2.setColor(i < available ? Theme.ACCENT : Theme.BG);
                    g2.fillRoundRect(x, 3, 11, 11, 4, 4);
                    if (i >= available) {
                        g2.setColor(Theme.LINE);
                        g2.drawRoundRect(x, 3, 11, 11, 4, 4);
                    }
                    x += 16;
                }
                g2.setColor(Theme.TEXT);
                g2.drawString(available + "/" + max, x + 4, 13);
            } finally { g2.dispose(); }
        }
    }
}
