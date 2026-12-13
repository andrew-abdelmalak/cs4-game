package views;

import java.awt.AWTKeyStroke;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import controller.GameController;
import engine.Game;
import model.characters.Character;
import model.characters.Direction;
import model.characters.Hero;
import model.characters.Medic;
import model.characters.Zombie;
import model.collectibles.Supply;
import model.collectibles.Vaccine;
import model.world.Cell;
import model.world.CharacterCell;
import model.world.CollectibleCell;
import model.world.TrapCell;

/**
 * Interactive 15x15 tactical board displaying fog of war, procedural sprites, highlights, and HP bars.
 */
@SuppressWarnings("serial")
public class BoardPanel extends JPanel {
    private static final int PADDING = 12;

    private final GameController controller;
    private int tileSize = 32;
    private int originX = PADDING;
    private int originY = PADDING;

    public BoardPanel(GameController controller) {
        this.controller = controller;
        setBackground(Theme.BG);
        setOpaque(true);
        setFocusable(true);
        setPreferredSize(new Dimension(560, 560));
        getAccessibleContext().setAccessibleName("Game board");

        // Reserve Tab for hero cycling while keeping Ctrl+Tab and Shift+Tab for focus traversal.
        Set<AWTKeyStroke> forward = new HashSet<AWTKeyStroke>();
        forward.add(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.CTRL_DOWN_MASK));
        setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, Collections.unmodifiableSet(forward));

        bindKeys();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                handleClick(e);
            }
        });
    }

    private void bindKeys() {
        InputMap im = getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap am = getActionMap();

        bind(im, am, "moveUp", KeyEvent.VK_UP, () -> controller.move(Direction.UP));
        bind(im, am, "moveUp", KeyEvent.VK_W, () -> controller.move(Direction.UP));
        bind(im, am, "moveDown", KeyEvent.VK_DOWN, () -> controller.move(Direction.DOWN));
        bind(im, am, "moveDown", KeyEvent.VK_S, () -> controller.move(Direction.DOWN));
        bind(im, am, "moveLeft", KeyEvent.VK_LEFT, () -> controller.move(Direction.LEFT));
        bind(im, am, "moveLeft", KeyEvent.VK_A, () -> controller.move(Direction.LEFT));
        bind(im, am, "moveRight", KeyEvent.VK_RIGHT, () -> controller.move(Direction.RIGHT));
        bind(im, am, "moveRight", KeyEvent.VK_D, () -> controller.move(Direction.RIGHT));

        bind(im, am, "attack", KeyEvent.VK_SPACE, () -> controller.attack());
        bind(im, am, "cure", KeyEvent.VK_C, () -> controller.cure());
        bind(im, am, "special", KeyEvent.VK_E, () -> controller.special());
        bind(im, am, "endTurn", KeyEvent.VK_ENTER, () -> controller.endTurn());
        bind(im, am, "cycleHero", KeyEvent.VK_TAB, this::cycleHero);
    }

    private static void bind(InputMap im, ActionMap am, String id, int keyCode, Runnable action) {
        im.put(KeyStroke.getKeyStroke(keyCode, 0), id);
        if (am.get(id) == null) {
            am.put(id, new RunnableAction(action));
        }
    }

    private void cycleHero() {
        List<Hero> living = controller.heroes();
        if (living.isEmpty()) {
            return;
        }
        Hero current = controller.selected();
        int idx = living.indexOf(current);
        int next = (idx < 0) ? 0 : (idx + 1) % living.size();
        controller.select(living.get(next));
    }

    private void handleClick(MouseEvent e) {
        if (controller.phase() != GameController.Phase.PLAYING) {
            return;
        }
        int col = (e.getX() - originX) / tileSize;
        int screenRow = (e.getY() - originY) / tileSize;
        if (e.getX() < originX || e.getY() < originY
                || col < 0 || col >= Game.MAP_SIZE
                || screenRow < 0 || screenRow >= Game.MAP_SIZE) {
            return;
        }
        int row = (Game.MAP_SIZE - 1) - screenRow;
        Cell cell = controller.cell(row, col);
        if (cell == null || !cell.isVisible()) {
            return;
        }
        if (cell instanceof CharacterCell) {
            Character ch = ((CharacterCell) cell).getCharacter();
            if (ch instanceof Hero) {
                boolean healTargetClick = SwingUtilities.isRightMouseButton(e) || e.isShiftDown();
                if (healTargetClick && controller.selected() instanceof Medic) {
                    controller.setTarget(ch);
                } else {
                    controller.select((Hero) ch);
                }
            } else if (ch instanceof Zombie) {
                controller.setTarget(ch);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            int availW = Math.max(Game.MAP_SIZE, getWidth() - PADDING * 2);
            int availH = Math.max(Game.MAP_SIZE, getHeight() - PADDING * 2);
            tileSize = Math.max(16, Math.min(availW / Game.MAP_SIZE, availH / Game.MAP_SIZE));
            int boardPx = tileSize * Game.MAP_SIZE;
            originX = (getWidth() - boardPx) / 2;
            originY = (getHeight() - boardPx) / 2;

            Hero selected = controller.selected();
            Zombie targetedZombie = controller.target();
            Character currentTarget = controller.currentTarget();

            for (int row = Game.MAP_SIZE - 1; row >= 0; row--) {
                int screenRow = (Game.MAP_SIZE - 1) - row;
                int py = originY + screenRow * tileSize;
                for (int col = 0; col < Game.MAP_SIZE; col++) {
                    int px = originX + col * tileSize;
                    int variant = row * 31 + col * 17;
                    Cell cell = controller.cell(row, col);
                    paintCell(g2, cell, px, py, variant, selected, targetedZombie, currentTarget);
                }
            }

            g2.setColor(Theme.LINE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRect(originX - 1, originY - 1, boardPx + 1, boardPx + 1);
        } finally {
            g2.dispose();
        }
    }

    private void paintCell(Graphics2D g2, Cell cell, int px, int py, int variant,
            Hero selected, Zombie targetedZombie, Character currentTarget) {
        if (cell == null || !cell.isVisible()) {
            Sprites.draw(g2, Sprites.fog(variant), px, py, tileSize);
            g2.setColor(new Color(0x0b100d));
            g2.drawRect(px, py, tileSize, tileSize);
            return;
        }

        Sprites.draw(g2, Sprites.ground(variant), px, py, tileSize);
        g2.setColor(new Color(0x5a7d67));
        g2.drawRect(px, py, tileSize, tileSize);

        if (cell instanceof CollectibleCell) {
            CollectibleCell cc = (CollectibleCell) cell;
            if (cc.getCollectible() instanceof Vaccine) {
                Sprites.draw(g2, Sprites.vaccine(), px + 2, py + 2, tileSize - 4);
            } else if (cc.getCollectible() instanceof Supply) {
                Sprites.draw(g2, Sprites.supply(), px + 2, py + 2, tileSize - 4);
            }
            return;
        }

        if (cell instanceof TrapCell) {
            Sprites.draw(g2, Sprites.trap(), px + 2, py + 2, tileSize - 4);
            return;
        }

        if (cell instanceof CharacterCell) {
            Character ch = ((CharacterCell) cell).getCharacter();
            if (ch == null) {
                return;
            }
            int spriteInset = Math.max(2, tileSize / 12);
            int spriteSize = Math.max(10, tileSize - spriteInset * 2 - 4);
            int spriteX = px + (tileSize - spriteSize) / 2;
            int spriteY = py + Math.max(1, spriteInset - 1);

            if (ch instanceof Hero) {
                Hero hero = (Hero) ch;
                Sprites.draw(g2, Sprites.heroSprite(hero), spriteX, spriteY, spriteSize);
                if (hero == selected) {
                    drawRing(g2, px, py, Theme.ACCENT, 2.5f);
                } else if (hero == currentTarget) {
                    drawRing(g2, px, py, Theme.AMBER, 2.0f);
                } else {
                    drawRing(g2, px, py, Theme.MOSS, 1.4f);
                }
                drawHpBar(g2, px, py, hero.getCurrentHp(), hero.getMaxHp());
            } else if (ch instanceof Zombie) {
                Zombie zombie = (Zombie) ch;
                Sprites.draw(g2, Sprites.zombie(), spriteX, spriteY, spriteSize);
                if (zombie == targetedZombie) {
                    drawRing(g2, px, py, Theme.RUST, 2.5f);
                }
                drawHpBar(g2, px, py, zombie.getCurrentHp(), zombie.getMaxHp());
            }
        }
    }

    private void drawRing(Graphics2D g2, int px, int py, Color color, float width) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(width));
        int inset = Math.max(2, Math.round(width));
        g2.drawRoundRect(px + inset, py + inset, tileSize - inset * 2, tileSize - inset * 2, 6, 6);
    }

    private void drawHpBar(Graphics2D g2, int px, int py, int currentHp, int maxHp) {
        int barH = Math.max(3, tileSize / 9);
        int barW = tileSize - 6;
        int bx = px + 3;
        int by = py + tileSize - barH - 2;

        g2.setColor(Theme.FOG);
        g2.fillRect(bx, by, barW, barH);

        double ratio = (maxHp > 0) ? Math.max(0.0, Math.min(1.0, (double) currentHp / (double) maxHp)) : 0.0;
        int fillW = (int) Math.round(barW * ratio);
        g2.setColor(Theme.hpColor(currentHp, maxHp));
        g2.fillRect(bx, by, fillW, barH);
    }

    @SuppressWarnings("serial")
    private static final class RunnableAction extends AbstractAction {
        private final Runnable action;

        RunnableAction(Runnable action) {
            this.action = action;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            action.run();
        }
    }
}
