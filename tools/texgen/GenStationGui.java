import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws FORGEBOUND's station screens, each with its own theme and layout (textures/gui/station_*.png):
 * engrave (parchment), transfer (ender gates), enhance (amethyst), reforge (iron smithy), reroll (fate's table): 340 x 340,
 * the screen in the top 340 x 262; sprites below: lit flow at (0, 262), socket rune at (120, 262), tabs (shut, hover, open)
 * 72 x 24 from (0, 294), buttons (off, on, hover) 82 x 20 from (0, 318). crucible (molten blackstone): 212 x 262, screen 212 x
 * 228; cold / lit flame 14 x 14 at (0, 228), (16, 228), melt 36 x 30 at (40, 228).
 * Positions match client/StationUi.java and the menus' slots. Usage (repo root): java tools/texgen/GenStationGui.java
 */
public class GenStationGui {
    static int W, H;
    static BufferedImage IM;

    // ------------------------------------------------------------------ primitives
    static int hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }
    static void px(int x, int y, int rgb) { if (x >= 0 && y >= 0 && x < IM.getWidth() && y < IM.getHeight()) IM.setRGB(x, y, 0xFF000000 | rgb); }
    static int get(int x, int y) { return x >= 0 && y >= 0 && x < IM.getWidth() && y < IM.getHeight() ? IM.getRGB(x, y) & 0xFFFFFF : 0; }
    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), l = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | l;
    }
    static int mul(int c, double k) {
        int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k);
        return r << 16 | g << 8 | b;
    }
    static void glow(int x, int y, int rgb, double t) { if (t > 0) px(x, y, mix(get(x, y), rgb, t)); }
    static void rect(int x, int y, int w, int h, int rgb) { for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) px(x + i, y + j, rgb); }
    static void box(int x, int y, int w, int h, int rgb) { rect(x, y, w, 1, rgb); rect(x, y + h - 1, w, 1, rgb); rect(x, y, 1, h, rgb); rect(x + w - 1, y, 1, h, rgb); }
    static void line(double x0, double y0, double x1, double y1, int rgb) {
        int n = (int) Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= n; i++) px((int) Math.round(x0 + (x1 - x0) * i / n), (int) Math.round(y0 + (y1 - y0) * i / n), rgb);
    }
    static void ring(double cx, double cy, double r, int rgb) { for (int a = 0; a < 2000; a++) px((int) Math.round(cx + Math.cos(a * Math.PI / 1000) * r), (int) Math.round(cy + Math.sin(a * Math.PI / 1000) * r), rgb); }
    static void disc(int cx, int cy, int r, int rgb) { for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) if (i * i + j * j <= r * r + r) px(cx + i, cy + j, rgb); }
    static void halo(int cx, int cy, int r, int rgb, double a) { for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) { double d = Math.hypot(i, j) / r; if (d < 1) glow(cx + i, cy + j, rgb, a * (1 - d)); } }
    static void spark(int x, int y, int r, int rgb) { for (int i = -r; i <= r; i++) { px(x + i, y, rgb); px(x, y + i, rgb); } }
    static void diamond(int x, int y, int r, int rim, int in) { for (int j = -r; j <= r; j++) for (int i = -r; i <= r; i++) { int d = Math.abs(i) + Math.abs(j); if (d == r) px(x + i, y + j, rim); else if (d < r) px(x + i, y + j, in); } }

    interface Paint { int at(int x, int y); }

    static void start(int w, int h, int texH, Paint wall) {
        W = w; H = h;
        IM = new BufferedImage(w, texH, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px(x, y, wall.at(x, y));
    }
    static void rim(int... colours) { for (int i = 0; i < colours.length; i++) box(i, i, W - 2 * i, H - 2 * i, colours[i]); }
    static void save(String name) throws Exception {
        File out = new File("src/main/resources/assets/forgebound/textures/gui/station_" + name + ".png");
        out.getParentFile().mkdirs();
        ImageIO.write(IM, "png", out);
        System.out.println(out);
    }

    /** A socket centred on (cx, cy): half 9 or 13; colours: outline, body, light, dark, well. */
    static void socket(int cx, int cy, int half, int[] c) {
        int x = cx - half, y = cy - half, s = half * 2;
        rect(x - 1, y - 1, s + 2, s + 2, c[0]);
        rect(x, y, s, s, c[1]);
        rect(x, y, s, 1, c[2]); rect(x, y, 1, s, c[2]);
        rect(x, y + s - 1, s, 1, c[3]); rect(x + s - 1, y, 1, s, c[3]);
        rect(cx - 8, cy - 8, 16, 16, c[4]);
        rect(cx - 8, cy - 8, 16, 1, mul(c[4], 0.75)); rect(cx - 8, cy - 8, 1, 16, mul(c[4], 0.75));
        if (half > 10) for (int[] p : new int[][]{{x + 2, y + 2}, {x + s - 4, y + 2}, {x + 2, y + s - 4}, {x + s - 4, y + s - 4}}) { rect(p[0], p[1], 2, 2, c[3]); px(p[0], p[1], c[2]); }
    }
    /** Round socket: a disc rim with a square well. */
    static void roundSocket(int cx, int cy, int r, int[] c) {
        disc(cx, cy, r + 1, c[0]); disc(cx, cy, r, c[1]);
        ring(cx, cy, r - 1, c[2]);
        for (int j = 0; j <= r; j++) for (int i = -r; i <= r; i++) if (Math.abs(Math.hypot(i, j) - (r - 1)) < 0.6) px(cx + i, cy + j, c[3]);
        rect(cx - 8, cy - 8, 16, 16, c[4]);
        rect(cx - 8, cy - 8, 16, 1, mul(c[4], 0.7)); rect(cx - 8, cy - 8, 1, 16, mul(c[4], 0.7));
    }
    static void inventory(int x, int y, int out, int fill, int top, int slot, int dark, int light) {
        rect(x - 6, y - 12, 176, 91, out);
        rect(x - 5, y - 11, 174, 89, fill);
        rect(x - 5, y - 11, 174, 1, top);
        for (int r = 0; r < 4; r++) for (int c = 0; c < 9; c++) {
            int sx = x + c * 18, sy = y + (r == 3 ? 58 : r * 18);
            rect(sx, sy, 18, 18, slot);
            rect(sx, sy, 18, 1, dark); rect(sx, sy, 1, 18, dark);
            rect(sx + 1, sy + 17, 17, 1, light); rect(sx + 17, sy + 1, 1, 17, light);
        }
    }
    static void rune(int rx, int ry, int rgb) { for (int[] l : new int[][]{{8, 2, 8, 13}, {8, 2, 12, 6}, {12, 6, 8, 8}, {8, 8, 4, 5}, {4, 5, 4, 11}, {8, 13, 11, 11}}) line(rx + l[0], ry + l[1], rx + l[2], ry + l[3], rgb); }

    /** Tab sprites: shut, hover, open. {outline, shut, hover, open, light, dark}; cut = clipped corner size. */
    static void tabs(int out, int shut, int hover, int open, double li, double da, int cut) {
        int[] f = {shut, hover, open};
        for (int k = 0; k < 3; k++) {
            int x = k * 72, y = 294, w = k == 2 ? 72 : 62;
            for (int j = 0; j < 24; j++) for (int i = 0; i < w; i++) {
                int l = i + Math.min(j, 23 - j), r = k == 2 ? 99 : (w - 1 - i) + Math.min(j, 23 - j);
                if (l < cut || r < cut) continue;
                boolean edge = i == 0 || j == 0 || j == 23 || l == cut || (k != 2 && (i == w - 1 || r == cut));
                if (k == 2 && i >= 69) { if (i > 70 || j == 0 || j == 23) continue; edge = false; }
                px(x + i, y + j, edge ? out : j == 1 ? mul(f[k], li) : j == 22 ? mul(f[k], da) : f[k]);
            }
        }
    }
    /** Button sprites: off, on, hover. */
    static void buttons(int out, int off, int on, int hover, int cut) {
        int[] f = {off, on, hover};
        for (int k = 0; k < 3; k++) {
            int x = k * 82, y = 318;
            for (int j = 0; j < 20; j++) for (int i = 0; i < 82; i++) {
                int d = Math.min(i, 81 - i) + Math.min(j, 19 - j);
                if (d < cut) continue;
                boolean edge = i == 0 || j == 0 || i == 81 || j == 19 || d == cut;
                int c = mix(mul(f[k], 1.18), mul(f[k], 0.8), j / 19.0);
                px(x + i, y + j, edge ? (k == 0 ? mix(out, off, 0.5) : out) : j == 1 ? mul(f[k], 1.45) : j == 18 ? mul(f[k], 0.6) : c);
            }
        }
    }

    // ------------------------------------------------------------------ engrave: scholar's parchment
    static final int PAGE = 0xE8DEC4, INK = 0x9C937F, INK_2 = 0xB9AF98;
    static final int[] STONE = {0x565049, 0xA8A196, 0xC4BDB1, 0x7D766C, 0x969085};

    static int brick(int x, int y) {
        int row = y / 7, off = row % 2 == 0 ? 0 : 7, bx = (x + off) / 14, lx = (x + off) % 14, ly = y % 7;
        if (lx == 0 || ly == 0) return 0x17131A;
        int c = new int[]{0x352D38, 0x3B323E, 0x302934, 0x3F3540}[hash(bx, row) % 4];
        return ly == 1 || lx == 1 ? mul(c, 1.28) : ly == 6 || lx == 13 ? mul(c, 0.78) : hash(x, y) % 11 == 0 ? mul(c, 0.86) : c;
    }
    static void paper(int x, int y, int w, int h, boolean big) {
        for (int j = -1; j <= h; j++) for (int i = -1; i <= w; i++) {
            int wearX = hash(i / 3, 7 + x) % 9 == 0 ? 1 : 0, wearY = hash(j / 3, 11 + y) % 9 == 0 ? 1 : 0;
            int dx = Math.min(i, w - 1 - i) - wearY, dy = Math.min(j, h - 1 - j) - wearX, d = Math.min(dx, dy), corner = dx + dy;
            if (d < 0 || corner < (big ? 4 : 1)) { if (d >= -1 && corner >= (big ? 1 : -1)) px(x + i, y + j, 0x0C090E); continue; }
            int c = hash((x + i) / 2, (y + j) / 2) % 7 == 0 ? 0xE2D7BA : PAGE;
            if (d == 0 || corner < (big ? 6 : 3)) c = 0xA8966C;
            else if (d == 1) c = 0xC6B68F;
            else if (d == 2 || (big && corner < 18 && hash(x + i, y + j) % 20 > corner)) c = 0xD6C8A4;
            px(x + i, y + j, c);
        }
    }
    static void arrow(int x, int y, int rgb, int inner) {
        for (int k = 0; k < 2; k++) for (int j = -3; j <= 3; j++) for (int i = -3; i <= 3; i++) {
            int d = Math.abs(i) + Math.abs(j);
            if (d == 3) px(x + 3 + k * 7 + i, y + 6 + j, rgb); else if (d <= 1) px(x + 3 + k * 7 + i, y + 6 + j, inner);
        }
        rect(x + 13, y + 5, 6, 3, rgb); rect(x + 13, y + 6, 6, 1, inner);
        for (int i = 0; i < 7; i++) for (int j = -(6 - i); j <= 6 - i; j++) px(x + 18 + i, y + 6 + j, Math.abs(j) == 6 - i || i == 0 ? rgb : inner);
    }
    static void engrave() throws Exception {
        start(340, 262, 340, GenStationGui::brick);
        rim(0x0C090E, 0x4C4150);
        paper(100, 4, 140, 16, false);
        paper(80, 24, 254, 138, true);
        int cx = 128, cy = 72;
        ring(cx, cy, 33, INK); ring(cx, cy, 30, INK_2);
        line(cx, cy - 33, cx + 33, cy, INK_2); line(cx + 33, cy, cx, cy + 33, INK_2); line(cx, cy + 33, cx - 33, cy, INK_2); line(cx - 33, cy, cx, cy - 33, INK_2);
        for (int k = 0; k < 4; k++) {
            double th = Math.PI / 4 + k * Math.PI / 2;
            int sx = (int) Math.round(cx + Math.cos(th) * 32), sy = (int) Math.round(cy + Math.sin(th) * 32);
            disc(sx, sy, 4, PAGE); ring(sx, sy, 5, INK);
            if (k % 2 == 1) ring(sx, sy, 2, INK); else spark(sx, sy, 2, INK);
        }
        spark(92, 38, 3, INK); spark(165, 108, 3, INK); spark(90, 106, 2, INK_2); spark(168, 38, 2, INK_2);
        socket(cx, cy - 23, 9, STONE); socket(cx - 23, cy, 9, STONE); socket(cx + 23, cy, 9, STONE); socket(cx, cy + 23, 9, STONE); socket(cx, cy, 13, STONE);
        arrow(163, 66, INK, INK_2);
        ring(208, cy, 19, INK); ring(208, cy, 17, INK_2);
        socket(208, cy, 13, STONE);
        for (int y = 32; y <= 154; y += 3) rect(232, y, 1, 2, INK_2);
        diamond(232, 93, 3, INK, PAGE);
        inventory(88, 177, 0x0C090E, 0x2A242D, 0x463C49, 0x3E3742, 0x0F0C11, 0x625868);
        arrow(0, 262, 0x5A2E9E, 0xB06BFF);
        rune(120, 262, 0x6E675D);
        tabs(0x0C090E, 0xB3A682, 0xD3C6A0, PAGE, 1.06, 0.82, 0);
        buttons(0x1C1230, 0xC9BEA0, 0x5A2E9E, 0x7A48C4, 0);
        save("engrave");
    }

    // ------------------------------------------------------------------ transfer: twin ender gates
    static int obsidian(int x, int y) {
        int bx = x / 20, by = (y + (bx % 2) * 10) / 20, lx = x % 20, ly = (y + (bx % 2) * 10) % 20;
        int c = new int[]{0x120E1E, 0x171226, 0x0F0C19, 0x1B1530}[hash(bx, by) % 4];
        if (lx == 0 || ly == 0) return 0x07050D;
        if (lx == 1 || ly == 1) c = mul(c, 1.5);
        if (hash(bx, by + 50) % 4 == 0 && Math.abs(lx - 9 - (ly % 5 < 2 ? 1 : 0)) < 1 && ly > 4 && ly < 16) c = 0x1F8F84;    // a tear
        else if (hash(x / 2, y / 2) % 13 == 0) c = mul(c, 1.35);
        return c;
    }
    static void gate(int cx, int cy) {
        halo(cx, cy, 40, 0x2FE0C8, 0.28);
        for (int j = -27; j <= 27; j++) for (int i = -27; i <= 27; i++) {
            double r = Math.hypot(i, j), th = Math.atan2(j, i);
            if (r > 26.5) continue;
            double s = Math.sin(th * 3 + r * 0.34);                                          // swirl
            px(cx + i, cy + j, mix(0x06161C, 0x1B7F78, Math.max(0, s) * (r / 27)));
        }
        for (int k = 0; k < 3; k++) ring(cx, cy, 27 + k, new int[]{0x0A2A2C, 0x3FD6C2, 0x125250}[k]);
        for (int k = 0; k < 8; k++) {                                                          // eyes round the frame
            double th = k * Math.PI / 4 + Math.PI / 8;
            int x = (int) Math.round(cx + Math.cos(th) * 28), y = (int) Math.round(cy + Math.sin(th) * 28);
            disc(x, y, 2, 0x0B3D3B); px(x, y, 0xB8FFF0); px(x + 1, y, 0x3FD6C2);
        }
    }
    static void beam(int x, int y, int w, int a, int b, int c) {
        for (int i = 0; i < w; i++) {
            double wave = Math.sin(i * 0.55);
            int y1 = (int) Math.round(6 + wave * 4), y2 = (int) Math.round(6 - wave * 4);
            px(x + i, y + y1, a); px(x + i, y + y2, a); px(x + i, y + y1 + 1, c); px(x + i, y + y2 + 1, c);
            if (i % 6 < 3) px(x + i, y + 6, b);
        }
        for (int i = 0; i < 4; i++) for (int j = -(3 - i); j <= 3 - i; j++) px(x + w - 4 + i, y + 6 + j, b);
    }
    static void transfer() throws Exception {
        start(340, 262, 340, GenStationGui::obsidian);
        rim(0x05040A, 0x1C5A58, 0x0B2224);
        for (int y = 0; y < 138; y++) for (int x = 0; x < 254; x++) {
            int c = mix(0x0B1A24, 0x0A1119, y / 137.0);
            if (hash(x, y) % 190 == 0) c = 0x6FCFC6; else if (hash(x + 9, y + 3) % 120 == 0) c = 0x234A52;             // stars of the End
            px(80 + x, 24 + y, c);
        }
        box(79, 23, 256, 140, 0x05040A); box(80, 24, 254, 138, 0x2FA79A); box(81, 25, 252, 136, 0x0F3B3C);
        for (int[] c : new int[][]{{80, 24}, {333, 24}, {80, 161}, {333, 161}}) diamond(c[0], c[1], 4, 0x05040A, 0x3FD6C2);
        rect(100, 4, 140, 16, 0x0B1A24); box(100, 4, 140, 16, 0x2FA79A); box(99, 3, 142, 18, 0x05040A); diamond(100, 12, 4, 0x05040A, 0x3FD6C2); diamond(239, 12, 4, 0x05040A, 0x3FD6C2);
        gate(114, 66); gate(198, 66);
        int[] S = {0x05151A, 0x1B4B50, 0x3B8C8A, 0x0E2E33, 0x2C6068};
        roundSocket(114, 66, 14, S); roundSocket(198, 66, 14, S);
        beam(140, 60, 32, 0x1B5A5A, 0x2A7A76, 0x0E3338);
        line(144, 96, 150, 72, 0x1B5A5A); line(168, 96, 162, 72, 0x1B5A5A);
        roundSocket(142, 104, 11, S); roundSocket(170, 104, 11, S);
        rect(234, 28, 96, 130, 0x0A151C); box(234, 28, 96, 130, 0x1C5A58); box(235, 29, 94, 128, 0x0C2A2E);
        inventory(88, 177, 0x05040A, 0x0D151C, 0x1C5A58, 0x13222A, 0x05090D, 0x2A4E52);
        beam(0, 262, 32, 0x5FF5DE, 0xE0FFF8, 0x1B8F84);
        rune(120, 262, 0x2FA79A);
        tabs(0x05040A, 0x123038, 0x1C4A50, 0x0B1A24, 1.7, 0.6, 3);
        for (int k = 0; k < 2; k++) { diamond(k * 72 + 59, 306, 2, 0x05040A, k == 0 ? 0x1C5A58 : 0x3FD6C2); }
        buttons(0x05161A, 0x16252B, 0x14786F, 0x1FA396, 4);
        save("transfer");
    }

    // ------------------------------------------------------------------ enhance: amethyst ascension
    static int amethyst(int x, int y) {
        int cell = hash(x / 11, (y + (x / 11 % 2) * 5) / 11) % 5, u = x % 11, v = (y + (x / 11 % 2) * 5) % 11;
        int c = new int[]{0x4A2B78, 0x563389, 0x412469, 0x623C99, 0x381F5C}[cell];
        if (u + v < 4) c = mul(c, 1.45); else if (u + v > 17) c = mul(c, 0.62); else if (u == v) c = mul(c, 1.2);
        return u == 0 || v == 0 ? mul(c, 0.6) : c;
    }
    static void crystal(int x, int base, int w, int h, int lean) {
        for (int j = 0; j < h; j++) {
            double t = j / (double) h, hw = t > 0.75 ? w * (1 - t) / 0.25 / 2 : w / 2.0;
            int cx = x + (int) Math.round(lean * t);
            for (int i = (int) -Math.ceil(hw); i <= hw; i++) {
                int c = i < -hw * 0.25 ? 0xB98AF0 : i < hw * 0.35 ? 0x8A58CF : 0x5A3296;
                if (i == (int) -Math.ceil(hw)) c = 0xE4C8FF;
                if (i + 1 > hw) c = 0x2C1550;
                px(cx + i, base - j, c);
            }
        }
    }
    static void upArrow(int x, int y, int a, int b) {
        for (int j = 0; j < 8; j++) for (int i = -j; i <= j; i++) px(x + 8 + i, y + j, Math.abs(i) == j || j == 7 ? a : b);
        for (int k = 0; k < 2; k++) for (int i = -4; i <= 4; i++) { px(x + 8 + i, y + 9 + k * 4 + Math.abs(i) / 2, a); px(x + 8 + i, y + 10 + k * 4 + Math.abs(i) / 2, b); }
    }
    static void enhance() throws Exception {
        start(340, 262, 340, GenStationGui::amethyst);
        rim(0x140829, 0xB98AF0, 0x2C1550);
        for (int y = 0; y < 138; y++) for (int x = 0; x < 254; x++) {
            int c = mix(0x2D1657, 0x140A2B, y / 137.0);
            double ray = Math.abs(Math.sin(Math.atan2(y + 20, x - 76.0) * 14));
            if (x < 152) c = mix(c, 0x6A3DB0, 0.16 * ray * (1 - y / 150.0));
            if (hash(x, y) % 230 == 0) c = 0xE4C8FF;
            px(80 + x, 24 + y, c);
        }
        for (int[] c : new int[][]{{84, 10, 34, 3}, {93, 8, 22, 5}, {100, 6, 12, 6}, {226, 10, 30, -3}, {218, 7, 20, -5}, {212, 5, 11, -6}}) crystal(c[0], 160, c[1], c[2], c[3]);
        box(79, 23, 256, 140, 0x140829); box(80, 24, 254, 138, 0x9A66DD); box(81, 25, 252, 136, 0x3A1C6B);
        // title: a faceted slab
        for (int j = 0; j < 16; j++) for (int i = 0; i < 140; i++) { int d = Math.min(i, 139 - i) + Math.min(j, 15 - j); if (d >= 5) px(100 + i, 4 + j, d == 5 || j == 0 || j == 15 ? 0xC79CFF : j < 8 ? 0x5B3592 : 0x4A2A7A); }
        // star of ascension
        int cx = 156, cy = 94;
        halo(cx, 50, 34, 0xFFF0FF, 0.35); halo(cx, cy, 34, 0xA060FF, 0.35);
        for (int k = 0; k < 16; k++) { double th = k * Math.PI / 8; if (Math.sin(th) < 0.75) line(cx + Math.cos(th) * 16, cy + Math.sin(th) * 16, cx + Math.cos(th) * (k % 2 == 0 ? 24 : 20), cy + Math.sin(th) * (k % 2 == 0 ? 20 : 19), 0x9A66DD); }
        line(112, 94, 200, 94, 0x6A3DB0); line(112, 48, 200, 48, 0x6A3DB0); line(112, 48, 112, 94, 0x4F2C88); line(200, 48, 200, 94, 0x4F2C88);
        int[] S = {0x1A0B36, 0x5B3592, 0xA878F0, 0x341A63, 0x6A48A0};
        for (int[] p : new int[][]{{112, 94}, {200, 94}, {112, 48}, {200, 48}}) {
            for (int j = -16; j <= (p[1] > 80 ? 10 : 16); j++) for (int i = -16; i <= 16; i++) { int d = Math.abs(i) + Math.abs(j); if (d <= 16) px(p[0] + i, p[1] + j, d == 16 ? 0x8A58CF : 0x2A1453); }
            socket(p[0], p[1], 9, S);
        }
        socket(cx, cy, 13, S);
        for (int k = 0; k < 8; k++) { double th = k * Math.PI / 4; line(cx + Math.cos(th) * 17, 48 + Math.sin(th) * 17, cx + Math.cos(th) * (k % 2 == 0 ? 24 : 20), 48 + Math.sin(th) * (k % 2 == 0 ? 20 : 18), 0xFFE9A8); }
        int[] G = {0x1A0B36, 0x9C7430, 0xFFE9A8, 0x5E4114, 0x6A48A0};
        socket(cx, 48, 13, G);
        upArrow(148, 63, 0x5A3296, 0x412469);
        for (int j = 0; j < 130; j++) for (int i = 0; i < 96; i++) { int d = Math.min(i, 95 - i) + Math.min(j, 129 - j); if (d >= 6) px(234 + i, 28 + j, d == 6 || i == 0 || j == 0 || i == 95 || j == 129 ? 0x8A58CF : 0x1C0E38); }
        inventory(88, 177, 0x140829, 0x22123F, 0x8A58CF, 0x2F1B55, 0x120724, 0x5E3F96);
        upArrow(0, 262, 0xFFE9A8, 0xE4C8FF);
        rune(120, 262, 0x8A58CF);
        tabs(0x140829, 0x3A2168, 0x55328F, 0x2D1657, 1.6, 0.6, 5);
        buttons(0x1A0B36, 0x37274F, 0x8E4FE0, 0xB277FF, 6);
        save("enhance");
    }

    // ------------------------------------------------------------------ reforge: iron smithy
    static int iron(int x, int y) {
        int lx = x % 34, ly = y % 30, c = mix(0x3C3F46, 0x2A2C32, ly / 30.0);
        if (hash(x / 5, y) % 6 == 0) c = mul(c, 1.07);
        if (lx == 0 || ly == 0) return 0x131419;
        if (lx == 1 || ly == 1) return mul(c, 1.35);
        for (int[] r : new int[][]{{4, 4}, {30, 4}, {4, 26}, {30, 26}}) { int dx = lx - r[0], dy = ly - r[1]; if (dx * dx + dy * dy <= 2) return dx + dy < 0 ? 0x8B909B : dx + dy == 0 ? 0x6A6E78 : 0x23252B; }
        return c;
    }
    static void rivet(int x, int y) { disc(x, y, 2, 0x1A1B20); rect(x - 1, y - 1, 2, 2, 0x9A9FAA); px(x - 1, y - 1, 0xD5D9E2); }
    static void hotArrow(int x, int y, int w, int a, int b, int c) {
        for (int i = 0; i < w - 10; i++) for (int j = 0; j < 5; j++) px(x + i, y + 4 + j, j == 0 || j == 4 ? a : j == 2 ? c : b);
        for (int i = 0; i < 10; i++) { int s = (10 - i) * 6 / 10; for (int j = -s; j <= s; j++) px(x + w - 10 + i, y + 6 + j, Math.abs(j) == s ? a : Math.abs(j) < 2 ? c : b); }
    }
    static void reforge() throws Exception {
        start(340, 262, 340, GenStationGui::iron);
        rim(0x0B0B0E, 0x6A6E78, 0x1A1B20);
        for (int y = 0; y < 138; y++) for (int x = 0; x < 254; x++) {
            int c = mix(0x32343A, 0x212228, y / 137.0);
            if (hash(x / 9, y) % 4 == 0) c = mul(c, 1.06);
            px(80 + x, 24 + y, c);
        }
        for (int y = 100; y < 138; y++) for (int x = 2; x < 152; x++) {                          // ember bed
            double e = (y - 100) / 38.0 * (0.6 + 0.2 * Math.sin(x * 0.11) + 0.2 * Math.sin(x * 0.29 + y * 0.12));
            if (e > 0) glow(80 + x, 24 + y, 0xE0561A, e * 0.55);
            if (y > 128 && hash(x, y) % 9 == 0) px(80 + x, 24 + y, hash(y, x) % 2 == 0 ? 0xFFB04A : 0xFF7A2A);
        }
        box(79, 23, 256, 140, 0x0B0B0E); box(80, 24, 254, 138, 0x7C818C); box(81, 25, 252, 136, 0x15161A); box(82, 26, 250, 134, 0x43464E);
        for (int x = 88; x < 334; x += 34) { rivet(x, 27); rivet(x, 159); }
        rect(100, 4, 140, 16, 0x4A4D55); box(100, 4, 140, 16, 0x9A9FAA); box(99, 3, 142, 18, 0x0B0B0E); rivet(105, 12); rivet(234, 12);
        // the anvil under the item
        rect(90, 74, 46, 6, 0x15161A); rect(91, 74, 44, 5, 0x5A5E68); rect(91, 74, 44, 1, 0x9A9FAA);
        for (int i = 0; i < 12; i++) rect(79 + 4 + i, 74 + (12 - i) / 4, 1, 5 - (12 - i) / 4, 0x4A4D55);
        rect(102, 79, 22, 4, 0x3C3F46); rect(98, 83, 30, 4, 0x4A4D55); rect(98, 83, 30, 1, 0x7C818C);
        // the quench trough under the result
        rect(182, 76, 36, 11, 0x15161A); rect(184, 78, 32, 8, 0x3A2413); rect(185, 77, 30, 4, 0x2F6F9E); rect(187, 77, 10, 1, 0x9FD4F0);
        int[] S = {0x0B0B0E, 0x5A5E68, 0xA7ACB8, 0x2B2D33, 0x70747E};
        int[] F = {0x0B0B0E, 0x8A4A1E, 0xFFB04A, 0x4A2208, 0x9A6840};
        halo(112, 54, 26, 0xFF7A2A, 0.3);
        socket(112, 58, 13, S); socket(200, 58, 13, F);
        hotArrow(131, 52, 48, 0x15161A, 0x3C3F46, 0x4A4D55);
        // a hammer over the arrow
        rect(148, 33, 16, 8, 0x15161A); rect(149, 34, 14, 6, 0x8B909B); rect(149, 34, 14, 1, 0xD5D9E2); rect(155, 41, 3, 10, 0x5A3417);
        for (int i = 0; i < 3; i++) for (int k = 0; k < 10; k++) { int x = 119 + i * 32 + k; px(x, 95 + (k % 4 < 2 ? 0 : 1), 0x8B909B); px(x, 97 - (k % 4 < 2 ? 0 : 1), 0x5A5E68); }   // chain
        for (int i = 0; i < 4; i++) socket(108 + i * 32, 96, 9, S);
        rect(234, 30, 96, 128, 0x1C1D22); box(234, 30, 96, 128, 0x0B0B0E); box(235, 31, 94, 126, 0x5A5E68);
        for (int[] r : new int[][]{{238, 34}, {325, 34}, {238, 153}, {325, 153}}) px(r[0], r[1], 0x9A9FAA);
        inventory(88, 177, 0x0B0B0E, 0x24262B, 0x7C818C, 0x34363D, 0x121317, 0x686C76);
        hotArrow(0, 262, 48, 0x9E2F0A, 0xFF8A2A, 0xFFE9A0);
        rune(120, 262, 0x7C818C);
        tabs(0x0B0B0E, 0x3A3C43, 0x55585F, 0x32343A, 1.7, 0.6, 0);
        for (int k = 0; k < 2; k++) for (int r : new int[]{297, 314}) px(k * 72 + 58, r, 0x9A9FAA);
        buttons(0x140A05, 0x3A3A3E, 0xC4561A, 0xEC7A2C, 0);
        for (int k = 0; k < 3; k++) for (int x : new int[]{4, 77}) for (int y : new int[]{4, 15}) px(k * 82 + x, 318 + y, 0xD5D9E2);
        save("reforge");
    }

    // ------------------------------------------------------------------ reroll: fate's table
    static int wood(int x, int y) {
        int p = y / 11, ly = y % 11, seam = (x + hash(p, 1) % 60) % 74;
        int c = new int[]{0x4A2A16, 0x412412, 0x53301A, 0x3B200F}[hash(p, (x + hash(p, 1) % 60) / 74) % 4];
        if (ly == 0 || seam == 0) return 0x1C0E06;
        if (ly == 1) c = mul(c, 1.25);
        double grain = Math.sin(x * 0.07 + Math.sin(y * 0.9) * 2 + p * 3);
        return grain > 0.8 ? mul(c, 0.82) : c;
    }
    static void reroll() throws Exception {
        start(340, 262, 340, GenStationGui::wood);
        rim(0x140A04, 0xD9A640, 0x5E3F12);
        for (int y = 0; y < 138; y++) for (int x = 0; x < 254; x++) px(80 + x, 24 + y, mul(mix(0x1B5A3C, 0x0F3B27, Math.hypot(x - 127, y - 69) / 150), hash(x, y) % 5 == 0 ? 0.93 : hash(x, y) % 7 == 0 ? 1.06 : 1));
        box(79, 23, 256, 140, 0x140A04); box(80, 24, 254, 138, 0xD9A640); box(81, 25, 252, 136, 0x6B4814); box(83, 27, 248, 132, 0x2C7A52);
        for (int[] c : new int[][]{{83, 27}, {330, 27}, {83, 158}, {330, 158}}) diamond(c[0], c[1], 4, 0x6B4814, 0xF2C14E);
        for (int j = 0; j < 16; j++) for (int i = 0; i < 140; i++) { int in = (int) (Math.abs(j - 7.5) * 0.9); if (i < in || i > 139 - in) continue; boolean e = j == 0 || j == 15 || i == in || i == 139 - in; px(100 + i, 4 + j, e ? 0xF2C14E : 0x7A1F2B); }
        // the wheel
        int cx = 126, cy = 72;
        for (int j = -42; j <= 42; j++) for (int i = -42; i <= 42; i++) {
            double r = Math.hypot(i, j), th = (Math.atan2(j, i) + Math.PI * 2) % (Math.PI * 2);
            if (r > 42) continue;
            int sec = (int) (th / (Math.PI / 8)), c = r > 41 ? 0x5E3F12 : r > 38.5 ? 0xD9A640 : r > 37.5 ? 0x5E3F12 : sec % 2 == 0 ? 0x7A1F2B : 0x231A1E;
            if (r < 37.5 && Math.abs(th / (Math.PI / 8) - Math.round(th / (Math.PI / 8))) * r < 1.6) c = 0x9C7430;
            px(cx + i, cy + j, r < 37.5 ? mul(c, 0.85 + 0.3 * r / 38) : c);
        }
        for (int k = 0; k < 16; k++) { double th = k * Math.PI / 8; px((int) Math.round(cx + Math.cos(th) * 40), (int) Math.round(cy + Math.sin(th) * 40), 0xFFF3C0); }
        for (int j = 0; j < 8; j++) for (int i = -(4 - j / 2); i <= 4 - j / 2; i++) px(cx + i, 28 + j, 0xF2C14E);      // the pointer
        int[] S = {0x140A04, 0x9C7430, 0xFFE08A, 0x5E3F12, 0x7C5A3E};
        for (int[] p : new int[][]{{100, 46}, {152, 46}, {100, 98}, {152, 98}}) roundSocket(p[0], p[1], 11, S);
        roundSocket(cx, cy, 15, S);
        // the dealt card
        rect(181, 43, 40, 56, 0x0A2418); rect(179, 41, 40, 56, 0x140A04); rect(180, 42, 38, 54, 0xF3EBD0); box(182, 44, 34, 50, 0xB02A3A);
        diamond(186, 49, 2, 0xB02A3A, 0xE05A60); diamond(211, 89, 2, 0xB02A3A, 0xE05A60);
        rect(190, 60, 18, 18, 0xB02A3A); rect(191, 61, 16, 16, 0x7A1F2B);
        for (int k = 0; k < 3; k++) { diamond(170 + k * 3, 70, 1, 0x2C7A52, 0x2C7A52); }
        for (int k = 0; k < 2; k++) { int x = 234, y = 43 + k * 37; rect(x + 1, y + 1, 96, 35, 0x0A2418); rect(x, y, 96, 35, 0x123F2A); box(x, y, 96, 35, 0x9C7430); }
        inventory(88, 177, 0x140A04, 0x2A170B, 0xD9A640, 0x3B2413, 0x160B04, 0x7A5326);
        for (int k = 0; k < 3; k++) diamond(1 + k * 3, 263, 1, 0xFFE08A, 0xFFE08A);
        rune(120, 262, 0x9C7430);
        tabs(0x140A04, 0x5E3F1E, 0x7D5628, 0x1B5A3C, 1.5, 0.65, 0);
        for (int k = 0; k < 2; k++) box(k * 72 + 2, 296, 58, 20, 0x9C7430);
        buttons(0x2A0C10, 0x35503F, 0xA82838, 0xD03E4C, 3);
        for (int k = 1; k < 3; k++) { diamond(k * 82 + 8, 327, 3, 0x6B4814, 0xF2C14E); diamond(k * 82 + 73, 327, 3, 0x6B4814, 0xF2C14E); }
        save("reroll");
    }

    // ------------------------------------------------------------------ crucible: molten blackstone
    static int blackstone(int x, int y) {
        int row = y / 12, off = row % 2 == 0 ? 0 : 11, lx = (x + off) % 22, ly = y % 12, bx = (x + off) / 22;
        int c = new int[]{0x221C28, 0x1B161F, 0x29222F, 0x1E1823}[hash(bx, row) % 4];
        if (lx == 0 || ly == 0) return hash(bx, row) % 5 == 0 ? 0x8A3FE0 : 0x0A070D;                 // glowing mortar here and there
        if (lx == 1 || ly == 1) c = mul(c, 1.5);
        return hash(x, y) % 9 == 0 ? mul(c, 0.8) : c;
    }
    static final String[] FLAME = {
            "......#.......", "......##......", ".....###......", "..#..####.....", "..##.####..#..", "..########.#..", ".##########...",
            ".###########..", "######o#####..", "#####ooo#####.", "####oooo#####.", ".###oooooo##..", "..###oooo##...", "....######...."};
    static void flame(int x, int y, int rgb, int inner) { for (int j = 0; j < 14; j++) for (int i = 0; i < 14; i++) { char c = FLAME[j].charAt(i); if (c != '.') px(x + i, y + j, c == 'o' ? inner : rgb); } }
    static boolean bowl(int i, int j) { double hw = 18 - Math.pow(j / 30.0, 3) * 9; return Math.abs(i - 17.5) <= hw; }
    static void crucible() throws Exception {
        start(212, 228, 262, GenStationGui::blackstone);
        rim(0x07050A, 0x5E2BA0, 0x17111C);
        for (int y = 0; y < 104; y++) for (int x = 0; x < 188; x++) {
            int c = mix(0x1A141F, 0x120D16, y / 103.0);
            if (hash(x / 3, y / 3) % 8 == 0) c = mul(c, 1.18);
            px(12 + x, 24 + y, c);
        }
        for (int[] v : new int[][]{{14, 118, 22, 110}, {22, 110, 30, 116}, {184, 126, 190, 116}, {190, 116, 198, 112}, {14, 32, 20, 40}, {20, 40, 18, 50}}) { line(v[0], v[1], v[2], v[3], 0x8A3FE0); line(v[0], v[1] + 1, v[2], v[3] + 1, 0x3A1866); }
        box(11, 23, 190, 106, 0x07050A); box(12, 24, 188, 104, 0x7A48C4); box(13, 25, 186, 102, 0x2C1844);
        for (int j = 0; j < 16; j++) for (int i = 0; i < 140; i++) { int d = Math.min(i, 139 - i) + Math.min(j, 15 - j); if (d >= 3) px(36 + i, 4 + j, d == 3 || j == 0 || j == 15 || i == 0 || i == 139 ? 0x9A5CF0 : 0x221830); }
        int[] S = {0x07050A, 0x3A3044, 0x6E5C82, 0x1C1522, 0x62546F};
        halo(40, 74, 24, 0x8A3FE0, 0.35);
        socket(40, 50, 13, S); socket(40, 94, 9, S);
        rect(37, 78, 6, 6, 0x130E18);
        // channel into the bowl, the bowl, the spout
        rect(54, 48, 22, 5, 0x07050A); rect(54, 49, 22, 3, 0x2C1844); rect(72, 49, 4, 8, 0x2C1844);
        for (int j = -4; j < 36; j++) for (int i = -6; i < 42; i++) {
            boolean in = j >= 0 && j < 30 && bowl(i, j), near = false;
            for (int b = -4; b <= 4 && !near; b++) for (int a = -4; a <= 4; a++) { int jj = Math.max(0, j + b), ii = i + a; if (j + b >= 0 && jj < 30 && bowl(ii, jj) && a * a + b * b <= 16) { near = true; break; } }
            if (in) px(66 + i, 60 + j, 0x0D0911);
            else if (near && j >= -2) px(66 + i, 60 + j, j < 0 ? 0x6E5C82 : i < 18 ? 0x4A3E56 : 0x2C2434);
        }
        rect(62, 57, 44, 1, 0x8F7CA6); rect(70, 94, 6, 6, 0x2C2434); rect(96, 94, 6, 6, 0x2C2434);
        rect(106, 66, 18, 6, 0x07050A); rect(106, 67, 18, 4, 0x2C1844); for (int i = 0; i < 5; i++) rect(120 + i, 64 + i, 1, 10 - 2 * i, 0x5E2BA0);
        // ingot moulds
        rect(126, 44, 66, 48, 0x07050A); rect(127, 45, 64, 46, 0x2C2434); rect(127, 45, 64, 1, 0x6E5C82); rect(127, 90, 64, 1, 0x130E18);
        for (int j = 0; j < 2; j++) for (int i = 0; i < 3; i++) { int x = 132 + i * 18, y = 50 + j * 18; rect(x, y, 18, 18, 0x07050A); rect(x + 1, y + 1, 16, 16, 0x54475F); rect(x + 1, y + 1, 16, 1, 0x332A3B); rect(x + 1, y + 16, 16, 1, 0x5E2BA0); rect(x + 16, y + 1, 1, 16, 0x3A1866); }
        inventory(24, 143, 0x07050A, 0x1A141F, 0x7A48C4, 0x261E2D, 0x0A070D, 0x54456A);
        flame(0, 228, 0x3A3044, 0x4A3E56);
        flame(16, 228, 0x9A4DF0, 0xF0D4FF);
        for (int j = 0; j < 30; j++) for (int i = 0; i < 36; i++) if (bowl(i, j)) {
            int c = mix(0xC784FF, 0x6A22B8, j / 30.0);
            double swirl = Math.sin(i * 0.35 + Math.sin(j * 0.5) * 1.6);
            if (j < 2) c = 0xF0D4FF; else if (swirl > 0.82) c = mix(c, 0xEBCBFF, 0.7); else if (swirl < -0.85) c = mul(c, 0.75);
            px(40 + i, 228 + j, c);
        }
        save("crucible");
    }

    public static void main(String[] a) throws Exception {
        engrave();
        transfer();
        enhance();
        reforge();
        reroll();
        crucible();
    }
}
