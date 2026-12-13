package views;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.border.Border;

/**
 * Palette, typography, and flat dark-theme Swing component helpers shared across the desktop GUI.
 */
public final class Theme {
    public static final Color BG = new Color(0x0f1712);
    public static final Color SURFACE = new Color(0x17231b);
    public static final Color SURFACE_LIGHT = new Color(0x1f3125);
    public static final Color SURFACE_HOVER = new Color(0x283e2f);
    public static final Color LINE = new Color(0x344a39);
    public static final Color TEXT = new Color(0xeff6ef);
    public static final Color MUTED = new Color(0xb3c4b6);
    public static final Color ACCENT = new Color(0x61d993);
    public static final Color MOSS = new Color(0x3f6b4f);
    public static final Color RUST = new Color(0xb4553a);
    public static final Color AMBER = new Color(0xd9a441);
    public static final Color FOG = new Color(0x0b100d);

    public static final Font FONT_TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 28);
    public static final Font FONT_SUBTITLE = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font FONT_HEADING = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    public static final Font FONT_BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    public static final Font FONT_MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    public static final Font FONT_MONO_BOLD = new Font(Font.MONOSPACED, Font.BOLD, 12);

    private Theme() {
    }

    public static Color hpColor(int currentHp, int maxHp) {
        if (maxHp <= 0) {
            return RUST;
        }
        double ratio = (double) currentHp / (double) maxHp;
        if (ratio > 0.55) {
            return ACCENT;
        }
        if (ratio > 0.25) {
            return AMBER;
        }
        return RUST;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12));
    }

    public static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createLineBorder(LINE, 1));
        scrollPane.getViewport().setBackground(BG);
        scrollPane.setBackground(SURFACE);
        scrollPane.getVerticalScrollBar().setBackground(SURFACE);
        scrollPane.getHorizontalScrollBar().setBackground(SURFACE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
    }

    public static FlatButton button(String label, Color accentColor, String accessibleName) {
        FlatButton btn = new FlatButton(label, accentColor);
        if (accessibleName != null) {
            btn.getAccessibleContext().setAccessibleName(accessibleName);
        }
        return btn;
    }

    /**
     * Flat rounded dark button with custom hover, pressed, disabled, and keyboard focus painting.
     */
    @SuppressWarnings("serial")
    public static class FlatButton extends JButton {
        private Color accentColor;
        private boolean highlighted;

        public FlatButton(String text, Color accentColor) {
            super(text);
            this.accentColor = accentColor;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(TEXT);
            setFont(FONT_BODY);
            setMargin(new Insets(7, 12, 7, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        public void setAccentColor(Color accentColor) {
            this.accentColor = accentColor;
            repaint();
        }

        public void setHighlighted(boolean highlighted) {
            this.highlighted = highlighted;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width + 6, 44), Math.max(d.height + 4, 32));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int arc = 10;

                Color fill;
                Color border;
                if (!isEnabled()) {
                    fill = BG;
                    border = new Color(0x253429);
                } else if (getModel().isPressed()) {
                    fill = mix(SURFACE_LIGHT, accentColor != null ? accentColor : MOSS, 0.30f);
                    border = accentColor != null ? accentColor : ACCENT;
                } else if (getModel().isRollover()) {
                    fill = highlighted
                            ? mix(SURFACE_HOVER, ACCENT, 0.16f)
                            : (accentColor != null ? mix(SURFACE_HOVER, accentColor, 0.14f) : SURFACE_HOVER);
                    border = accentColor != null ? accentColor : ACCENT;
                } else if (highlighted) {
                    fill = mix(SURFACE_LIGHT, ACCENT, 0.12f);
                    border = ACCENT;
                } else {
                    fill = SURFACE_LIGHT;
                    border = accentColor != null ? mix(LINE, accentColor, 0.45f) : LINE;
                }

                g2.setColor(fill);
                g2.fillRoundRect(1, 1, w - 2, h - 2, arc, arc);

                g2.setStroke(new BasicStroke(highlighted || isFocusOwner() ? 2.0f : 1.2f));
                g2.setColor(isFocusOwner() ? ACCENT : border);
                g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);

                if (accentColor != null && isEnabled() && !highlighted) {
                    g2.setColor(accentColor);
                    g2.fillRoundRect(2, 5, 3, Math.max(4, h - 10), 3, 3);
                }
            } finally {
                g2.dispose();
            }

            setForeground(isEnabled() ? TEXT : MUTED);
            super.paintComponent(g);
        }

        private static Color mix(Color base, Color tint, float amount) {
            if (tint == null) {
                return base;
            }
            float inv = 1.0f - amount;
            int r = Math.min(255, Math.round(base.getRed() * inv + tint.getRed() * amount));
            int g = Math.min(255, Math.round(base.getGreen() * inv + tint.getGreen() * amount));
            int b = Math.min(255, Math.round(base.getBlue() * inv + tint.getBlue() * amount));
            return new Color(r, g, b);
        }
    }
}
