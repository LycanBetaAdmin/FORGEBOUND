import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPOutputStream;

/**
 * Builds FORGEBOUND's Runic House (an original design): a rune engraver's lodge with a steep deepslate roof, violet
 * glass, amethyst and a Rune Engraving Table under the back window.
 * Writes src/main/resources/data/forgebound/structure/runic_house.nbt. Layer y = 0 is the floor, level with the ground.
 * The pool places the template with its shapes "known", so every block state here is written out in full.
 * Usage (repo root): java tools/structgen/GenRunicHouse.java [preview.png]
 */
public class GenRunicHouse {
    static final int W = 12, H = 12, D = 11;                // x, y, z; the door faces north (z = 0)
    static final Map<String, String> B = new LinkedHashMap<>();      // "x,y,z" -> block state
    static final Map<String, String> LOOT = new HashMap<>();         // "x,y,z" -> block entity id

    static void set(int x, int y, int z, String s) {
        if (x < 0 || y < 0 || z < 0 || x >= W || y >= H || z >= D) throw new IllegalArgumentException(x + "," + y + "," + z);
        B.put(x + "," + y + "," + z, s.indexOf(':') < 0 ? "minecraft:" + s : s);
    }

    static void fill(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, s);
    }

    /** Height of the roof over column x. */
    static int roof(int x) {
        return 5 + Math.min(x, W - 1 - x);
    }

    static void build() {
        String log = "dark_oak_log[axis=y]", beamX = "dark_oak_log[axis=x]", glass = "purple_stained_glass", stone = "deepslate_bricks";
        // floor and footing
        fill(1, 0, 1, 10, 0, 9, stone);
        fill(2, 0, 2, 9, 0, 8, "dark_oak_planks");
        fill(4, 0, 6, 7, 0, 8, "polished_deepslate");
        fill(4, 0, 0, 7, 0, 0, "polished_deepslate");
        for (int x : new int[]{3, 8}) set(x, 0, 0, stone);
        // the room: cleared up to the roof
        for (int x = 2; x <= 9; x++) fill(x, 1, 2, x, roof(x) - 1, 8, "air");
        fill(4, 1, 0, 7, 3, 0, "air");
        // walls
        for (int z = 1; z <= 9; z++) for (int x : new int[]{1, 10}) {
            set(x, 1, z, stone);
            for (int y = 2; y <= 4; y++) set(x, y, z, "calcite");
            set(x, 5, z, "dark_oak_log[axis=z]");
        }
        for (int z : new int[]{1, 9}) for (int x = 2; x <= 9; x++) {
            set(x, 1, z, stone);
            for (int y = 2; y < roof(x); y++) set(x, y, z, "calcite");
            set(x, 5, z, beamX);
        }
        for (int x : new int[]{1, 10}) for (int z : new int[]{1, 5, 9}) fill(x, 1, z, x, 4, z, log);
        for (int z : new int[]{1, 9}) for (int x : new int[]{4, 7}) fill(x, 1, z, x, 4, z, log);
        // windows: two a side, a tall one behind the table, a light in each gable
        for (int x : new int[]{1, 10}) for (int z : new int[]{3, 7}) fill(x, 2, z, x, 3, z, glass);
        fill(5, 2, 9, 6, 4, 9, glass);
        for (int z : new int[]{1, 9}) {
            fill(5, 7, z, 6, 8, z, glass);
            for (int x : new int[]{4, 7}) set(x, 6, z, "gilded_blackstone");
            for (int x : new int[]{5, 6}) set(x, 6, z, "amethyst_block");
        }
        // double door
        for (int x : new int[]{5, 6}) {
            String p = "facing=south,hinge=" + (x == 6 ? "left" : "right") + ",open=false,powered=false";
            set(x, 1, 1, "dark_oak_door[" + p + ",half=lower]");
            set(x, 2, 1, "dark_oak_door[" + p + ",half=upper]");
            set(x, 3, 1, "gilded_blackstone");
            set(x, 4, 1, "calcite");
        }
        // roof
        for (int z = 0; z < D; z++) for (int x = 0; x < W; x++) {
            boolean ridge = x == 5 || x == 6;
            set(x, roof(x), z, ridge ? "deepslate_tiles"
                    : "deepslate_tile_stairs[facing=" + (x < W / 2 ? "east" : "west") + ",half=bottom,shape=straight,waterlogged=false]");
        }
        for (int z = 2; z <= 8; z += 3) set(z == 5 ? 6 : 5, 11, z, "amethyst_cluster[facing=up,waterlogged=false]");
        // tie beams with lanterns
        for (int z : new int[]{3, 7}) {
            fill(2, 5, z, 9, 5, z, beamX);
            for (int x : new int[]{3, 8}) set(x, 4, z, "soul_lantern[hanging=true,waterlogged=false]");
        }
        // porch posts
        for (int x : new int[]{3, 8}) {
            set(x, 1, 0, log);
            set(x, 2, 0, "soul_lantern[hanging=false,waterlogged=false]");
        }
        // the table: main half at x = 6, side half to its west, front to the door; a runner leads to it
        set(6, 1, 7, "forgebound:rune_engraving_table[facing=north,side=false]");
        set(5, 1, 7, "forgebound:rune_engraving_table[facing=north,side=true]");
        fill(5, 1, 2, 6, 1, 5, "purple_carpet");
        // library
        for (int x : new int[]{2, 3, 8, 9}) fill(x, 1, 8, x, 2, 8, "bookshelf");
        for (int x : new int[]{2, 9}) {
            set(x, 3, 8, "bookshelf");
            set(x, 4, 8, "purple_candle[candles=3,lit=true,waterlogged=false]");
            set(x, 1, 7, "bookshelf");
        }
        for (int x : new int[]{3, 8}) set(x, 3, 8, "amethyst_cluster[facing=up,waterlogged=false]");
        // reading corner, store, crystals by the door
        set(9, 1, 5, "lectern[facing=west,has_book=false,powered=false]");
        set(9, 1, 4, "crafting_table");
        set(2, 1, 5, "chest[facing=east,type=single,waterlogged=false]");
        LOOT.put("2,1,5", "minecraft:chest");
        set(2, 1, 4, "barrel[facing=east,open=false]");
        for (int x : new int[]{2, 9}) {
            set(x, 1, 2, "amethyst_block");
            set(x, 2, 2, "amethyst_cluster[facing=up,waterlogged=false]");
        }
    }

    // ---- NBT
    static void tag(DataOutputStream o, int type, String name) throws IOException {
        o.writeByte(type);
        o.writeUTF(name);
    }

    static void intList(DataOutputStream o, String name, int... v) throws IOException {
        tag(o, 9, name);
        o.writeByte(3);
        o.writeInt(v.length);
        for (int i : v) o.writeInt(i);
    }

    static void write(Path out) throws IOException {
        List<String> palette = new ArrayList<>(new LinkedHashSet<>(B.values()));
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (DataOutputStream o = new DataOutputStream(new GZIPOutputStream(buf))) {
            tag(o, 10, "");
            tag(o, 3, "DataVersion");
            o.writeInt(3955);
            intList(o, "size", W, H, D);
            tag(o, 9, "palette");
            o.writeByte(10);
            o.writeInt(palette.size());
            for (String s : palette) {
                int k = s.indexOf('[');
                tag(o, 8, "Name");
                o.writeUTF(k < 0 ? s : s.substring(0, k));
                if (k > 0) {
                    tag(o, 10, "Properties");
                    for (String p : s.substring(k + 1, s.length() - 1).split(",")) {
                        String[] kv = p.split("=");
                        tag(o, 8, kv[0]);
                        o.writeUTF(kv[1]);
                    }
                    o.writeByte(0);
                }
                o.writeByte(0);
            }
            tag(o, 9, "blocks");
            o.writeByte(10);
            o.writeInt(B.size());
            for (Map.Entry<String, String> e : B.entrySet()) {
                intList(o, "pos", Arrays.stream(e.getKey().split(",")).mapToInt(Integer::parseInt).toArray());
                tag(o, 3, "state");
                o.writeInt(palette.indexOf(e.getValue()));
                if (LOOT.containsKey(e.getKey())) {
                    tag(o, 10, "nbt");
                    tag(o, 8, "id");
                    o.writeUTF(LOOT.get(e.getKey()));
                    tag(o, 8, "LootTable");
                    o.writeUTF("forgebound:chests/runic_house");
                    o.writeByte(0);
                }
                o.writeByte(0);
            }
            tag(o, 9, "entities");
            o.writeByte(10);
            o.writeInt(0);
            o.writeByte(0);
        }
        Files.createDirectories(out.getParent());
        Files.write(out, buf.toByteArray());
        System.out.println(out + ": " + B.size() + " blocks, " + palette.size() + " states");
    }

    // ---- preview: plain coloured cubes; left the house from the front, right cut open to show the room
    static Color colour(String s) {
        Map<String, Integer> c = new LinkedHashMap<>();
        c.put("rune_engraving", 0xC050FF);
        c.put("amethyst_cluster", 0xD9A8FF);
        c.put("amethyst", 0x8A60C8);
        c.put("glass", 0x7A3BB5);
        c.put("carpet", 0x7B2BAF);
        c.put("candle", 0xB070E0);
        c.put("soul_lantern", 0x6FE6EA);
        c.put("calcite", 0xDFE0DC);
        c.put("gilded", 0xC9962E);
        c.put("tile", 0x38383C);
        c.put("deepslate", 0x55555A);
        c.put("bookshelf", 0xB08850);
        c.put("chest", 0xC08A30);
        c.put("barrel", 0x8A6236);
        c.put("lectern", 0xB89058);
        c.put("crafting", 0x9A6A3A);
        c.put("door", 0x4A3018);
        c.put("planks", 0x4E3319);
        c.put("log", 0x3A2814);
        for (Map.Entry<String, Integer> e : c.entrySet()) if (s.contains(e.getKey())) return new Color(e.getValue());
        return Color.PINK;
    }

    static void preview(File f) throws IOException {
        BufferedImage im = new BufferedImage(1000, 560, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setColor(new Color(0x9CC4E8));
        g.fillRect(0, 0, 1000, 560);
        for (int v = 0; v < 2; v++) {
            int ox = v == 0 ? 250 : 750;
            // seen from the north-west, above: far (large x, z) first
            for (int z = D - 1; z >= 0; z--) for (int x = W - 1; x >= 0; x--) for (int y = 0; y < H; y++) {
                String s = B.get(x + "," + y + "," + z);
                if (s == null || s.endsWith(":air")) continue;
                if (v == 1 && (y > 4 || (y > 1 && (z <= 1 || x <= 1)) || s.contains("door"))) continue;
                boolean small = s.contains("cluster") || s.contains("lantern") || s.contains("candle");
                double h = s.contains("carpet") ? 0.1 : small ? 0.6 : 1, in = small ? 0.25 : 0;
                Color c = colour(s);
                double x0 = x + in, x1 = x + 1 - in, z0 = z + in, z1 = z + 1 - in;
                poly(g, ox, c, new double[][]{{x0, y + h, z0}, {x1, y + h, z0}, {x1, y + h, z1}, {x0, y + h, z1}}, 1.0);
                poly(g, ox, c, new double[][]{{x0, y, z0}, {x1, y, z0}, {x1, y + h, z0}, {x0, y + h, z0}}, 0.85);
                poly(g, ox, c, new double[][]{{x0, y, z0}, {x0, y, z1}, {x0, y + h, z1}, {x0, y + h, z0}}, 0.68);
            }
        }
        ImageIO.write(im, "png", f);
    }

    static void poly(Graphics2D g, int ox, Color c, double[][] p, double k) {
        int[] xs = new int[4], ys = new int[4];
        for (int i = 0; i < 4; i++) {
            double x = p[i][0] - W / 2.0, z = p[i][2] - D / 2.0;
            xs[i] = (int) Math.round(ox + (x - z) * -16);
            ys[i] = (int) Math.round(380 - (x + z) * 8 - p[i][1] * 18);
        }
        g.setColor(new Color((int) (c.getRed() * k), (int) (c.getGreen() * k), (int) (c.getBlue() * k)));
        g.fillPolygon(xs, ys, 4);
        g.setColor(new Color(0, 0, 0, 50));
        g.drawPolygon(xs, ys, 4);
    }

    public static void main(String[] a) throws Exception {
        build();
        write(Paths.get("src/main/resources/data/forgebound/structure/runic_house.nbt"));
        if (a.length > 0) preview(new File(a[0]));
    }
}
