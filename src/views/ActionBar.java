package views;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import controller.GameController;
import model.characters.Direction;

/**
 * Control panel with a 4-way movement pad and action buttons displaying keyboard shortcuts.
 */
@SuppressWarnings("serial")
public class ActionBar extends JPanel {
    private final GameController controller;
    private final List<JButton> allButtons;

    public ActionBar(GameController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 8));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(4, 8, 10, 10));
        getAccessibleContext().setAccessibleName("Actions and movement controls");

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        JButton upBtn = Theme.button("Up [W]", Theme.MOSS, "Move up (W or Up Arrow)");
        JButton downBtn = Theme.button("Down [S]", Theme.MOSS, "Move down (S or Down Arrow)");
        JButton leftBtn = Theme.button("Left [A]", Theme.MOSS, "Move left (A or Left Arrow)");
        JButton rightBtn = Theme.button("Right [D]", Theme.MOSS, "Move right (D or Right Arrow)");

        upBtn.addActionListener(e -> controller.move(Direction.UP));
        downBtn.addActionListener(e -> controller.move(Direction.DOWN));
        leftBtn.addActionListener(e -> controller.move(Direction.LEFT));
        rightBtn.addActionListener(e -> controller.move(Direction.RIGHT));

        JPanel movePad = new JPanel(new GridLayout(2, 3, 6, 6));
        movePad.setBackground(Theme.SURFACE);
        movePad.add(emptySlot());
        movePad.add(upBtn);
        movePad.add(emptySlot());
        movePad.add(leftBtn);
        movePad.add(downBtn);
        movePad.add(rightBtn);

        JButton attackBtn = Theme.button("Attack [Space]", Theme.RUST, "Attack adjacent zombie (Space)");
        JButton cureBtn = Theme.button("Cure [C]", Theme.ACCENT, "Cure adjacent zombie with vaccine (C)");
        JButton specialBtn = Theme.button("Special [E]", Theme.AMBER, "Use hero special ability (E)");
        JButton endTurnBtn = Theme.button("End Turn [Enter]", Theme.MOSS, "End current turn (Enter)");

        attackBtn.addActionListener(e -> controller.attack());
        cureBtn.addActionListener(e -> controller.cure());
        specialBtn.addActionListener(e -> controller.special());
        endTurnBtn.addActionListener(e -> controller.endTurn());

        JPanel actionGrid = new JPanel(new GridLayout(2, 2, 6, 6));
        actionGrid.setBackground(Theme.SURFACE);
        actionGrid.add(attackBtn);
        actionGrid.add(cureBtn);
        actionGrid.add(specialBtn);
        actionGrid.add(endTurnBtn);

        JLabel shortcutHint = new JLabel("Tab: cycle hero | Click tile: select / target");
        shortcutHint.setFont(Theme.FONT_SMALL);
        shortcutHint.setForeground(Theme.MUTED);

        card.add(movePad, BorderLayout.NORTH);
        card.add(actionGrid, BorderLayout.CENTER);
        card.add(shortcutHint, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        this.allButtons = Arrays.asList(
                upBtn, downBtn, leftBtn, rightBtn,
                attackBtn, cureBtn, specialBtn, endTurnBtn);
        Insets tight = new Insets(6, 6, 6, 6);
        for (JButton btn : allButtons) {
            btn.setFont(Theme.FONT_SMALL);
            btn.setMargin(tight);
        }
        refresh();
    }

    private static JPanel emptySlot() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        return p;
    }

    public void refresh() {
        boolean playing = controller.phase() == GameController.Phase.PLAYING;
        for (JButton btn : allButtons) {
            btn.setEnabled(playing);
        }
    }
}
