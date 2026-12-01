import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws FORGEBOUND's station screens. Rune Engraving Table and Forge Anvil (textures/gui/rune_table.png, 340 x 290): a dark brick border, a parchment page
 * with a rune circle (item in the middle, four sockets), an arrow and the result socket, the inventory below. The strip
 * under y = 262 holds sprites: the lit arrow at (0, 262) 26 x 13 and the rune for an unused socket at (30, 262) 16 x 16.
 * Ruinforged Crucible (textures/gui/rune_crucible.png, 212 x 246): the same on one page, with a 3 x 2 recovery plate; sprites
 * under y = 228: lit arrow (0), socket rune (30), cold flame (50), violet flame (66).
 * Positions match client/RuneUi.java and the menus' slots. Usage (repo root): java tools/texgen/GenRuneGui.java
 */
public class GenRuneGui {
    static int W = 340, H = 262;
    static BufferedImage IM = new BufferedImage(W, 290, BufferedImage.TYPE_INT_ARGB);
    static final int PAGE = 0xE8DEC4, PAGE_2 = 0xE2D7BA, EDGE = 0xC6B68F, EDGE_2 = 0xA8966C, STAIN = 0xD6C8A4, INK = 0x9C937F, INK_2 = 0xB9AF98;
    static final int ST_OUT = 0x565049, ST = 0xA8A196, ST_LIGHT = 0xC4BDB1, ST_DARK = 0x7D766C, ST_IN = 0x969085;

    static int hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    static void px(int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < IM.getWidth() && y < IM.getHeight()) IM.setRGB(x, y, 0xFF000000 | rgb);
    }

    static void rect(int x, int y, int w, int h, int rgb) {
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) px(x + i, y + j, rgb);
    }

    static int mul(int c, double k) {
        int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k);
        return r << 16 | g << 8 | b;
    }

    static void bricks() {
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int row = y / 7, off = row % 2 == 0 ? 0 : 7, bx = (x + off) / 14, lx = (x + off) % 14, ly = y % 7;
            int c;
            if (lx == 0 || ly == 0) c = 0x17131A;
            else {
                int[] tones = {0x352D38, 0x3B323E, 0x302934, 0x3F3540};
                c = tones[hash(bx, row) % 4];
                if (ly == 1 || lx == 1) c = mul(c, 1.28);
                else if (ly == 6 || lx == 13) c = mul(c, 0.78);
                else if (hash(x, y) % 11 == 0) c = mul(c, 0.86);
            }
            px(x, y, c);
        }
        for (int i = 0; i < 2; i++) {
            int c = i == 0 ? 0x0C090E : 0x4C4150;
            rect(i, i, W - 2 * i, 1, c);
            rect(i, H - 1 - i, W - 2 * i, 1, c);
            rect(i, i, 1, H - 2 * i, c);
            rect(W - 1 - i, i, 1, H - 2 * i, c);
        }
    }

    /** A worn sheet: ragged outline, darker rim, stained corners, faint mottling. */
    static void paper(int x, int y, int w, int h, boolean big) {
        for (int j = -1; j <= h; j++) for (int i = -1; i <= w; i++) {
            int l = i, r = w - 1 - i, t = j, b = h - 1 - j;
            int wearX = hash(i / 3, 7 + x) % 9 == 0 ? 1 : 0, wearY = hash(j / 3, 11 + y) % 9 == 0 ? 1 : 0;
            int dx = Math.min(l, r) - wearY, dy = Math.min(t, b) - wearX, d = Math.min(dx, dy), corner = dx + dy;
            if (d < 0 || corner < (big ? 4 : 1)) {
                if (d >= -1 && corner >= (big ? 1 : -1)) px(x + i, y + j, 0x0C090E);
                continue;
            }
            int c = hash((x + i) / 2, (y + j) / 2) % 7 == 0 ? PAGE_2 : PAGE;
            if (d == 0 || corner < (big ? 6 : 3)) c = EDGE_2;
            else if (d == 1) c = EDGE;
            else if (d == 2) c = STAIN;
            else if (big && corner < 18 && hash(x + i, y + j) % 20 > corner) c = STAIN;
            px(x + i, y + j, c);
        }
    }

    static void ring(double cx, double cy, double r, int rgb) {
        for (int a = 0; a < 2000; a++) {
            double th = a * Math.PI / 1000;
            px((int) Math.round(cx + Math.cos(th) * r), (int) Math.round(cy + Math.sin(th) * r), rgb);
        }
    }

    static void line(int x0, int y0, int x1, int y1, int rgb) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) px((int) Math.round(x0 + (x1 - x0) * i / (double) n), (int) Math.round(y0 + (y1 - y0) * i / (double) n), rgb);
    }

    /** A four-point spark. */
    static void spark(int x, int y, int r, int rgb) {
        for (int i = -r; i <= r; i++) { px(x + i, y, rgb); px(x, y + i, rgb); }
        if (r > 2) { px(x + 1, y + 1, rgb); px(x - 1, y + 1, rgb); px(x + 1, y - 1, rgb); px(x - 1, y - 1, rgb); }
    }

    /** A carved stone socket, centred: half = 9 (18 x 18) or 13 (26 x 26, with a ring cut into the rim). */
    static void socket(int cx, int cy, int half) {
        int x = cx - half, y = cy - half, s = half * 2;
        rect(x - 1, y - 1, s + 2, s + 2, ST_OUT);
        px(x - 1, y - 1, PAGE); px(x + s, y - 1, PAGE); px(x - 1, y + s, PAGE); px(x + s, y + s, PAGE);
        rect(x, y, s, s, ST);
        rect(x, y, s, 1, ST_LIGHT);
        rect(x, y, 1, s, ST_LIGHT);
        rect(x, y + s - 1, s, 1, ST_DARK);
        rect(x + s - 1, y, 1, s, ST_DARK);
        for (int j = 1; j < s - 1; j++) for (int i = 1; i < s - 1; i++) if (hash(x + i, y + j) % 13 == 0) px(x + i, y + j, mul(ST, 0.94));
        int in = half - 8;                                     // the 16 x 16 item well
        rect(cx - 8, cy - 8, 16, 16, ST_IN);
        rect(cx - 8, cy - 8, 16, 1, ST_DARK);
        rect(cx - 8, cy - 8, 1, 16, ST_DARK);
        if (in > 2) for (int[] c : new int[][]{{x + 2, y + 2}, {x + s - 4, y + 2}, {x + 2, y + s - 4}, {x + s - 4, y + s - 4}}) { rect(c[0], c[1], 2, 2, ST_DARK); px(c[0], c[1], ST_OUT); }
    }

    static void arrow(int x, int y, int rgb, int inner) {
        // three linked diamonds and a head
        for (int k = 0; k < 2; k++) for (int j = -3; j <= 3; j++) for (int i = -3; i <= 3; i++) {
            int d = Math.abs(i) + Math.abs(j);
            if (d == 3) px(x + 3 + k * 7 + i, y + 6 + j, rgb);
            else if (d <= 1) px(x + 3 + k * 7 + i, y + 6 + j, inner);
        }
        rect(x + 13, y + 5, 6, 3, rgb);
        rect(x + 13, y + 6, 6, 1, inner);
        for (int i = 0; i < 7; i++) for (int j = -(6 - i); j <= 6 - i; j++) px(x + 18 + i, y + 6 + j, Math.abs(j) == 6 - i || i == 0 ? rgb : inner);
    }

    static void invSlot(int x, int y) {
        rect(x, y, 18, 18, 0x3E3742);
        rect(x, y, 18, 1, 0x0F0C11);
        rect(x, y, 1, 18, 0x0F0C11);
        rect(x + 1, y + 17, 17, 1, 0x625868);
        rect(x + 17, y + 1, 1, 17, 0x625868);
    }

    public static void main(String[] a) throws Exception {
        bricks();
        paper(100, 4, 140, 16, false);                        // title
        paper(80, 24, 254, 138, true);                        // the page
        // rune circle
        int cx = 128, cy = 72;
        ring(cx, cy, 33, INK);
        ring(cx, cy, 30, INK_2);
        line(cx, cy - 33, cx + 33, cy, INK_2); line(cx + 33, cy, cx, cy + 33, INK_2);
        line(cx, cy + 33, cx - 33, cy, INK_2); line(cx - 33, cy, cx, cy - 33, INK_2);
        for (int k = 0; k < 4; k++) {                          // small seals on the diagonals
            double th = Math.PI / 4 + k * Math.PI / 2;
            int sx = (int) Math.round(cx + Math.cos(th) * 32), sy = (int) Math.round(cy + Math.sin(th) * 32);
            for (int j = -5; j <= 5; j++) for (int i = -5; i <= 5; i++) if (i * i + j * j <= 27) px(sx + i, sy + j, PAGE);
            ring(sx, sy, 5, INK);
            if (k % 2 == 1) { ring(sx, sy, 2, INK); } else spark(sx, sy, 2, INK);
        }
        spark(92, 38, 3, INK); spark(165, 108, 3, INK); spark(90, 106, 2, INK_2); spark(168, 38, 2, INK_2);
        socket(cx, cy - 23, 9); socket(cx - 23, cy, 9); socket(cx + 23, cy, 9); socket(cx, cy + 23, 9);
        socket(cx, cy, 13);
        // arrow and result
        arrow(163, 66, INK, INK_2);
        ring(208, cy, 19, INK); ring(208, cy, 17, INK_2);
        for (int[] s : new int[][]{{208, cy - 19}, {208, cy + 19}, {227, cy}, {189, cy}}) { rect(s[0] - 1, s[1] - 1, 3, 3, INK); px(s[0], s[1], PAGE); }
        spark(192, 51, 2, INK_2); spark(224, 93, 2, INK_2);
        socket(208, cy, 13);
        // divider to the list: a dotted ink line with a diamond
        for (int y = 32; y <= 154; y += 3) rect(232, y, 1, 2, INK_2);
        for (int j = -3; j <= 3; j++) for (int i = -3; i <= 3; i++) if (Math.abs(i) + Math.abs(j) <= 3) px(232 + i, 93 + j, Math.abs(i) + Math.abs(j) == 3 ? INK : PAGE);
        // inventory
        rect(82, 165, 176, 91, 0x0C090E);
        rect(83, 166, 174, 89, 0x2A242D);
        rect(83, 166, 174, 1, 0x463C49);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) invSlot(88 + c * 18, 177 + r * 18);
        for (int c = 0; c < 9; c++) invSlot(88 + c * 18, 235);
        // sprites
        arrow(0, 262, 0x5A2E9E, 0xB06BFF);
        runeGlyph(30, 262);
        save("rune_table");
        crucible();
    }

    static void save(String name) throws Exception {
        File out = new File("src/main/resources/assets/forgebound/textures/gui/" + name + ".png");
        out.getParentFile().mkdirs();
        ImageIO.write(IM, "png", out);
        System.out.println(out);
    }

    static final String[] FLAME = {
            "......#.......", "......##......", ".....###......", "..#..####.....", "..##.####..#..", "..########.#..", ".##########...",
            ".###########..", "######o#####..", "#####ooo#####.", "####oooo#####.", ".###oooooo##..", "..###oooo##...", "....######...."};

    static void flame(int x, int y, int rgb, int inner) {
        for (int j = 0; j < 14; j++) for (int i = 0; i < 14; i++) {
            char c = FLAME[j].charAt(i);
            if (c != '.') px(x + i, y + j, c == 'o' ? inner : rgb);
        }
    }

    static void runeGlyph(int rx, int ry) {
        for (int[] l : new int[][]{{8, 2, 8, 13}, {8, 2, 12, 6}, {12, 6, 8, 8}, {8, 8, 4, 5}, {4, 5, 4, 11}, {8, 13, 11, 11}}) line(rx + l[0], ry + l[1], rx + l[2], ry + l[3], 0x6E675D);
    }

    static void crucible() throws Exception {
        W = 212;
        H = 228;
        IM = new BufferedImage(W, 246, BufferedImage.TYPE_INT_ARGB);
        bricks();
        paper(36, 4, 140, 16, false);
        paper(12, 24, 188, 104, true);
        int cx = 58, cy = 66;
        ring(cx, cy, 32, INK);
        ring(cx, cy, 29, INK_2);
        for (int k = 0; k < 4; k++) {
            double th = Math.PI / 4 + k * Math.PI / 2;
            int sx = (int) Math.round(cx + Math.cos(th) * 31), sy = (int) Math.round(cy + Math.sin(th) * 31);
            for (int j = -4; j <= 4; j++) for (int i = -4; i <= 4; i++) if (i * i + j * j <= 18) px(sx + i, sy + j, PAGE);
            ring(sx, sy, 4, INK);
            spark(sx, sy, 1, INK);
        }
        spark(22, 38, 2, INK_2); spark(23, 100, 3, INK); spark(106, 44, 2, INK_2); spark(108, 90, 3, INK);
        socket(cx, cy - 23, 9); socket(cx - 23, cy, 9); socket(cx + 23, cy, 9); socket(cx, cy + 23, 9);
        socket(cx, cy, 13);
        arrow(97, 60, INK, INK_2);
        // the recovery plate
        rect(127, 45, 64, 46, ST_OUT);
        rect(128, 46, 62, 44, ST);
        rect(128, 46, 62, 1, ST_LIGHT); rect(128, 46, 1, 44, ST_LIGHT); rect(128, 89, 62, 1, ST_DARK); rect(189, 46, 1, 44, ST_DARK);
        for (int j = 0; j < 2; j++) for (int i = 0; i < 3; i++) {
            int x = 132 + i * 18, y = 50 + j * 18;
            rect(x, y, 18, 18, ST_OUT);
            rect(x + 1, y + 1, 16, 16, ST_IN);
            rect(x + 1, y + 1, 16, 1, ST_DARK); rect(x + 1, y + 1, 1, 16, ST_DARK);
        }
        rect(18, 131, 176, 91, 0x0C090E);
        rect(19, 132, 174, 89, 0x2A242D);
        rect(19, 132, 174, 1, 0x463C49);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) invSlot(24 + c * 18, 143 + r * 18);
        for (int c = 0; c < 9; c++) invSlot(24 + c * 18, 201);
        arrow(0, 228, 0x5A2E9E, 0xB06BFF);
        runeGlyph(30, 228);
        flame(50, 228, 0x6E675D, 0x7D766C);
        flame(66, 228, 0x8A3FE0, 0xE6C4FF);
        save("rune_crucible");
    }
}
