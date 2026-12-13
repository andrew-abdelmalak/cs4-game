package views;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import javax.swing.ImageIcon;

import model.characters.Explorer;
import model.characters.Fighter;
import model.characters.Hero;
import model.characters.Medic;

/**
 * Procedural 16x16 pixel-art sprites rendered once to buffered images and scaled with nearest-neighbor.
 */
public final class Sprites {
    private static final int SIZE = 16;
    private static final Map<Character, Color> PALETTE = buildPalette();

    private static final BufferedImage FIGHTER = render(new String[] {
            ".....kkkkkk.....",
            "....kbbbbbbk....",
            "...kbbccccbbk...",
            "...kbbkkkkbbk...",
            "....ksskkssk....",
            "....kssssssk....",
            "...kkmmmmmmkk...",
            "..kmmggggggmbk..",
            "..kmggmgggmcck..",
            "..kmggmgggmcbk..",
            "..kkmmggggmcbk..",
            "....kgggggmbk...",
            "....kggkkggk....",
            "....kggkkggk....",
            "...khhhkkhhhk...",
            "...kkkkkkkkkk..."
    });

    private static final BufferedImage MEDIC = render(new String[] {
            ".....kkkkkk.....",
            "....kmmmmmmk....",
            "...kmmwmmwmmk...",
            "...kssssssssk...",
            "...kskssssksk...",
            "....kssssssk....",
            "...kkllllllkk...",
            "..kllmmwwmmllk..",
            "..kllmwwwwmllk..",
            "..kllmmwwmmllk..",
            "..kkllmmmmllkk..",
            "....kggggggk....",
            "....kggkkggk....",
            "....kggkkggk....",
            "...khhhkkhhhk...",
            "...kkkkkkkkkk..."
    });

    private static final BufferedImage EXPLORER = render(new String[] {
            ".....kkkkkk.....",
            "...kkhhhhhhkk...",
            "..khhhyyyyhhhk..",
            ".khhhhhhhhhhhhk.",
            "....kssssssk....",
            "....kskssksk....",
            "..kkokmmmmkk....",
            ".koyokmggmmmk...",
            ".koyokmggmmmk...",
            ".koookmggggmk...",
            "..kkokmggggmk...",
            "....kkgggggk....",
            "....kggkkggk....",
            "....kggkkggk....",
            "...khhhkkhhhk...",
            "...kkkkkkkkkk..."
    });

    private static final BufferedImage ZOMBIE = render(new String[] {
            ".....kkkkkk.....",
            "....kzzzzzzk....",
            "...kzzddddzzk...",
            "...kzekzzkezk...",
            "...kzzzzzzzzk...",
            "....kzkkkkzk....",
            "..kkkddddddkkk..",
            ".kzzkddggddkzzk.",
            ".kzk.kddddk.kzk.",
            ".kk..kddrrk..kk.",
            ".....kddddk.....",
            "....kddkkddk....",
            "....kddkkddk....",
            "...kddk..kddk...",
            "...kzzk..kzzk...",
            "...kkk....kkk..."
    });

    private static final BufferedImage VACCINE = render(new String[] {
            "...........kkk..",
            "..........kccck.",
            "...........kck..",
            ".........kkckk..",
            "........kwwck...",
            ".......kwaawk...",
            "......kwaaawk...",
            ".....kwaaawk....",
            "....kwaaawk.....",
            "...kwaaawk......",
            "...kwwwkk.......",
            "..kkckk.........",
            "..kck...........",
            ".kck............",
            ".kk.............",
            "................"
    });

    private static final BufferedImage SUPPLY = render(new String[] {
            "................",
            "..kkkkkkkkkkkk..",
            ".kkoooooooooook.",
            ".koyyyyyyyyyyok.",
            ".koyoooooooooyk.",
            ".koyyyyyyyyyyok.",
            ".koyyykkkkkyyok.",
            ".koyyykwwwkyyok.",
            ".koyyykkkkkyyok.",
            ".koyyyyyyyyyyok.",
            ".koyoooooooooyk.",
            ".koyyyyyyyyyyok.",
            ".kkoooooooooook.",
            "..kkkkkkkkkkkk..",
            "................",
            "................"
    });

    private static final BufferedImage TRAP = render(new String[] {
            "................",
            "................",
            "....kk....kk....",
            "...krrk..krrk...",
            "..kkrerkrerkk...",
            "..kbbkrrrrkbbk..",
            ".kbkkbrrrrbkkbk.",
            ".kbr.kbbbbk.rbk.",
            ".kbr.kbbbbk.rbk.",
            ".kbkkbrrrrbkkbk.",
            "..kbbkrrrrkbbk..",
            "..kkrerkrerkk...",
            "...krrk..krrk...",
            "....kk....kk....",
            "................",
            "................"
    });

    private static final String[] GROUND_BASE = new String[] {
            "tttttttttttttttt",
            "ttuttttttttttttt",
            "ttttttttttuttttt",
            "ttttttvttttttttt",
            "tttttttttttttttt",
            "ttutttttttttuttt",
            "tttttttttttttttt",
            "tttttttutttttttt",
            "tttttttttttttttt",
            "tttvtttttttttttt",
            "ttttttttttuttttt",
            "tttttttttttttttt",
            "ttttutttttttvttt",
            "tttttttttttttttt",
            "ttttttttuttttttt",
            "tttttttttttttttt"
    };

    private static final String[] FOG_BASE = new String[] {
            "ffffffffffffffff",
            "ffnfffffffffffff",
            "fffffffffffpffff",
            "ffffffffffffffff",
            "fffffpffffffffff",
            "ffffffffffffnfff",
            "ffffffffffffffff",
            "ffnfffffffffffff",
            "fffffffffpffffff",
            "ffffffffffffffff",
            "ffffffnfffffffff",
            "ffffffffffffffff",
            "ffpfffffffffnfff",
            "ffffffffffffffff",
            "ffffffffpfffffff",
            "ffffffffffffffff"
    };

    private static final BufferedImage[] GROUND = new BufferedImage[] {
            render(GROUND_BASE),
            renderRotated(GROUND_BASE, 1),
            renderRotated(GROUND_BASE, 2)
    };

    private static final BufferedImage[] FOG = new BufferedImage[] {
            render(FOG_BASE),
            renderRotated(FOG_BASE, 1),
            renderRotated(FOG_BASE, 2)
    };

    private Sprites() {
    }

    public static BufferedImage fighter() { return FIGHTER; }
    public static BufferedImage medic() { return MEDIC; }
    public static BufferedImage explorer() { return EXPLORER; }
    public static BufferedImage zombie() { return ZOMBIE; }
    public static BufferedImage vaccine() { return VACCINE; }
    public static BufferedImage supply() { return SUPPLY; }
    public static BufferedImage trap() { return TRAP; }
    public static BufferedImage ground(int variant) { return GROUND[Math.floorMod(variant, GROUND.length)]; }
    public static BufferedImage fog(int variant) { return FOG[Math.floorMod(variant, FOG.length)]; }

    public static BufferedImage heroSprite(Hero hero) {
        if (hero instanceof Medic) {
            return MEDIC;
        }
        if (hero instanceof Explorer) {
            return EXPLORER;
        }
        return (hero instanceof Fighter) ? FIGHTER : FIGHTER;
    }

    public static void draw(Graphics2D g, BufferedImage sprite, int x, int y, int size) {
        Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(sprite, x, y, size, size, null);
        if (oldHint != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    public static ImageIcon icon(BufferedImage sprite, int size) {
        BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scaled.createGraphics();
        try {
            draw(g2, sprite, 0, 0, size);
        } finally {
            g2.dispose();
        }
        return new ImageIcon(scaled);
    }

    private static BufferedImage render(String[] rows) {
        return renderRotated(rows, 0);
    }

    private static BufferedImage renderRotated(String[] rows, int quarterTurns) {
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE && y < rows.length; y++) {
            String row = rows[y];
            for (int x = 0; x < SIZE && x < row.length(); x++) {
                Color color = PALETTE.get(Character.valueOf(row.charAt(x)));
                if (color != null) {
                    int dx = (quarterTurns == 1) ? (SIZE - 1 - y) : (quarterTurns == 2 ? (SIZE - 1 - x) : x);
                    int dy = (quarterTurns == 1) ? x : (quarterTurns == 2 ? (SIZE - 1 - y) : y);
                    img.setRGB(dx, dy, color.getRGB());
                }
            }
        }
        return img;
    }

    private static Map<Character, Color> buildPalette() {
        Map<Character, Color> map = new HashMap<Character, Color>();
        put(map, 'k', 0x101712); put(map, 'g', 0x2d4a36); put(map, 'l', 0x7db88f);
        put(map, 's', 0xd8b694); put(map, 'h', 0x523b28); put(map, 'b', 0x6c7f7c);
        put(map, 'c', 0xa3b8b4); put(map, 'e', 0xe06d4c); put(map, 'o', 0x8a6121);
        put(map, 'z', 0x6f8270); put(map, 'd', 0x425245); put(map, 't', 0x2e4636);
        put(map, 'u', 0x365040); put(map, 'v', 0x3d5a48); put(map, 'n', 0x050806);
        put(map, 'p', 0x020302);
        map.put('m', Theme.MOSS); map.put('a', Theme.ACCENT); map.put('w', Theme.TEXT);
        map.put('r', Theme.RUST); map.put('y', Theme.AMBER);  map.put('f', Theme.FOG);
        return map;
    }

    private static void put(Map<Character, Color> map, char key, int rgb) {
        map.put(Character.valueOf(key), new Color(rgb));
    }
}
