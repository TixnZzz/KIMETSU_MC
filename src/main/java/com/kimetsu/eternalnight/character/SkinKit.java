package com.kimetsu.eternalnight.character;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds a 64x64 player skin from an {@link Appearance} using only the base and
 * hat/jacket layers (no extra 3D geometry).
 *
 * <p>The pixel art lives in {@code appearance/skinkit.json}, exported from
 * {@code tools/appearance/kit.py}: for every body it holds the hairstyles, eye
 * shapes and outfits as rows of symbols. This class turns the player's picks
 * into a palette, paints the ops in order (body, outfit, hair, face) and
 * finishes with a soft light pass. Pure Java, no Minecraft types, so it is
 * unit tested.</p>
 *
 * <p>Row symbols: {@code .} keeps the pixel, {@code x} makes it transparent,
 * every other symbol is looked up in the palette.</p>
 */
public final class SkinKit {

    private static final String RESOURCE = "assets/kimetsu-eternal-night/appearance/skinkit.json";

    private record Op(String target, int x, int y, String[] rows) {
    }

    private record Face(int x, int y, int w, int h, String part, String layer, String face) {
    }

    private static final class Body {
        final Map<String, Face> faces = new HashMap<>();
        final Map<String, String> base = new HashMap<>();
        final List<Op> body = new ArrayList<>();
        final List<List<Op>> styles = new ArrayList<>();
        final List<List<Op>> eyes = new ArrayList<>();
        final List<List<Op>> outfits = new ArrayList<>();
    }

    private static final class Data {
        final Map<Character, String> symbols = new HashMap<>();
        final Body male = new Body();
        final Body female = new Body();
        final List<String> maleNames = new ArrayList<>();
        final List<String> femaleNames = new ArrayList<>();
    }

    private static final class Holder {
        static final Data DATA = load();
    }

    private SkinKit() {
    }

    /** Hairstyle names for a body, in the order of the style index. */
    public static List<String> hairNames(boolean female) {
        return List.copyOf(female ? Holder.DATA.femaleNames : Holder.DATA.maleNames);
    }

    /**
     * Paints the skin: 64*64 ARGB values, row by row. The appearance is copied and clamped
     * first, so any saved value is safe.
     */
    public static int[] render(Appearance look) {
        Appearance a = look.copy().clamp(true);
        Data data = Holder.DATA;
        Body body = a.female() ? data.female : data.male;
        Map<String, Integer> pal = palette(a);
        int[] px = new int[64 * 64];

        for (Face f : body.faces.values()) {
            if (f.layer().equals("base")) {
                int c = color(pal, body.base.get(f.part()));
                fill(px, f, c);
            }
        }
        List<List<Op>> order = List.of(body.body, body.outfits.get(a.outfit), body.styles.get(a.hair),
                body.eyes.get(a.eyes));
        for (List<Op> ops : order) {
            for (Op op : ops) {
                paint(px, body.faces.get(op.target()), op, data.symbols, pal);
            }
        }
        shade(px, body);
        return px;
    }

    // ---------------------------------------------------------------------
    // Painting
    // ---------------------------------------------------------------------

    private static void fill(int[] px, Face f, int c) {
        for (int y = 0; y < f.h(); y++) {
            for (int x = 0; x < f.w(); x++) {
                px[(f.y() + y) * 64 + f.x() + x] = c;
            }
        }
    }

    private static void paint(int[] px, Face f, Op op, Map<Character, String> symbols, Map<String, Integer> pal) {
        for (int ry = 0; ry < op.rows().length; ry++) {
            String row = op.rows()[ry];
            for (int rx = 0; rx < row.length(); rx++) {
                char ch = row.charAt(rx);
                if (ch == '.') {
                    continue;
                }
                int x = op.x() + rx;
                int y = op.y() + ry;
                if (x >= f.w() || y >= f.h()) {
                    continue;
                }
                String name = symbols.get(ch);
                px[(f.y() + y) * 64 + f.x() + x] = name == null || name.equals("transparent") ? 0 : color(pal, name);
            }
        }
    }

    private static int color(Map<String, Integer> pal, String name) {
        Integer c = pal.get(name);
        return c == null ? 0xFFFF00FF : c;
    }

    // ---------------------------------------------------------------------
    // Soft light pass: top-lit gradient, darker sides and back, rounded limbs
    // ---------------------------------------------------------------------

    private static float side(String face) {
        return switch (face) {
            case "back" -> 0.93F;
            case "right" -> 0.92F;
            case "left" -> 0.95F;
            case "top" -> 1.05F;
            case "bottom" -> 0.78F;
            default -> 1.0F;
        };
    }

    private static void shade(int[] px, Body body) {
        for (Face f : body.faces.values()) {
            boolean head = f.part().equals("head");
            boolean flat = f.face().equals("top") || f.face().equals("bottom");
            boolean headFront = head && f.layer().equals("base") && f.face().equals("front");
            for (int y = 0; y < f.h(); y++) {
                float t = f.h() > 1 ? (float) y / (f.h() - 1) : 0;
                for (int x = 0; x < f.w(); x++) {
                    int i = (f.y() + y) * 64 + f.x() + x;
                    int c = px[i];
                    if (c >>> 24 == 0) {
                        continue;
                    }
                    float k;
                    if (headFront) {
                        k = y == 4 ? 0.94F : 1.0F;
                    } else if (flat) {
                        k = side(f.face());
                    } else {
                        k = (head ? 1.07F - 0.17F * t : 1.06F - 0.18F * t) * side(f.face());
                        if (!head && f.w() >= 3 && (x == 0 || x == f.w() - 1)) {
                            k *= 0.95F;
                        }
                        if (f.part().equals("body") && f.layer().equals("base") && y == 0
                                && (f.face().equals("front") || f.face().equals("back"))) {
                            k *= 0.9F;
                        }
                    }
                    px[i] = scale(c, k);
                }
            }
        }
    }

    private static int scale(int c, float k) {
        int r = Math.min(255, (int) ((c >> 16 & 0xFF) * k));
        int g = Math.min(255, (int) ((c >> 8 & 0xFF) * k));
        int b = Math.min(255, (int) ((c & 0xFF) * k));
        return c & 0xFF000000 | r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------------
    // Palette (same maths as kit.py palette())
    // ---------------------------------------------------------------------

    static Map<String, Integer> palette(Appearance a) {
        int skin = Appearance.SKIN_TONES[a.skin];
        int hair = Appearance.HAIR_COLOURS[a.hairColour];
        int tip = hair; // one hair colour only; the ramp gives light and dark
        int eye = Appearance.EYE_COLOURS[a.eyeColour];
        int cloth = Appearance.OUTFIT_COLOURS[a.outfitColour];
        boolean light = luma(cloth) > 1500;
        int cloth2 = light ? 0xFF4A3442 : 0xFF3E3A4C;
        int obi = light ? 0xFFB85A5A : 0xFFD8B060;
        int motif = light ? 0xFF4A6AB0 : 0xFFF4EEE0;
        int accent = 0xFFC8283A;

        Map<String, Integer> p = new HashMap<>();
        p.put("skin", skin);
        p.put("skin_shadow", rgb(r(skin) * .86, g(skin) * .8, b(skin) * .8));
        p.put("skin_light", rgb(r(skin) + (255 - r(skin)) * .3, g(skin) + (255 - g(skin)) * .3,
                b(skin) + (255 - b(skin)) * .3));
        p.put("blush", rgb(r(skin) * .98, g(skin) * .72, b(skin) * .7));
        p.put("mouth", rgb(r(skin) * .78, g(skin) * .55, b(skin) * .52));

        ramp(p, "hair", hair);
        p.put("fade_dark", rgb(r(hair) * .75 + r(skin) * .25, g(hair) * .75 + g(skin) * .25, b(hair) * .75 + b(skin) * .25));
        p.put("fade_mid", rgb(r(hair) * .5 + r(skin) * .5, g(hair) * .5 + g(skin) * .5, b(hair) * .5 + b(skin) * .5));
        p.put("fade_light", rgb(r(hair) * .25 + r(skin) * .75, g(hair) * .25 + g(skin) * .75, b(hair) * .25 + b(skin) * .75));
        p.put("hair", hair);
        p.put("tip", tip);
        p.put("tip_dark", ramp(tip)[1]);

        int[] e = ramp(eye);
        p.put("eye", eye);
        p.put("eye_dark", e[2]);
        p.put("eye_light", e[4]);
        p.put("eye_glow", e[3]);
        p.put("eye_white", 0xFFF4F1EA);
        p.put("lash", rgb(r(hair) * .25, g(hair) * .25, b(hair) * .25));

        for (Object[] pair : new Object[][]{{"cloth", cloth}, {"cloth2", cloth2}}) {
            String name = (String) pair[0];
            int base = (Integer) pair[1];
            int[] rr = ramp(base);
            p.put(name, base);
            p.put(name + "_dark", rr[1]);
            p.put(name + "_light", rr[3]);
        }
        p.put("obi", obi);
        p.put("obi_dark", ramp(obi)[1]);
        p.put("juban", 0xFFECE6D6);
        p.put("juban_shadow", 0xFFC9C0AE);
        p.put("cord", 0xFFE2B04A);
        p.put("shoe", 0xFF5A3A24);
        p.put("shoe_dark", 0xFF3A2416);
        p.put("tabi", 0xFFF0ECE2);
        p.put("motif", motif);
        p.put("motif2", rgb(r(motif) * .8, g(motif) * .8, b(motif) * .8));
        p.put("accent", accent);
        p.put("accent_dark", rgb(r(accent) * .65, g(accent) * .65, b(accent) * .65));
        p.put("gold", 0xFFE2B04A);
        return p;
    }

    /** Hue-shifted ramp: [base, dark, deep, light, shine]. Shadows cooler, lights warmer. */
    private static int[] ramp(int base) {
        double r = r(base);
        double g = g(base);
        double b = b(base);
        return new int[]{base,
                rgb(r * .74, g * .72, b * .8 + 6),
                rgb(r * .42, g * .4, b * .52 + 6),
                rgb(r + (255 - r) * .16 + 2, g + (255 - g) * .15 + 2, b + (255 - b) * .14 + 1),
                rgb(r + (255 - r) * .32 + 3, g + (255 - g) * .31 + 3, b + (255 - b) * .29 + 2)};
    }

    private static void ramp(Map<String, Integer> p, String prefix, int base) {
        int[] r = ramp(base);
        p.put(prefix + "_dark", r[1]);
        p.put(prefix + "_deep", r[2]);
        p.put(prefix + "_light", r[3]);
        p.put(prefix + "_shine", r[4]);
    }

    private static int luma(int c) {
        return r(c) * 3 + g(c) * 6 + b(c);
    }

    private static int r(int c) {
        return c >> 16 & 0xFF;
    }

    private static int g(int c) {
        return c >> 8 & 0xFF;
    }

    private static int b(int c) {
        return c & 0xFF;
    }

    private static int rgb(double r, double g, double b) {
        return 0xFF000000 | clampByte(r) << 16 | clampByte(g) << 8 | clampByte(b);
    }

    private static int clampByte(double v) {
        return (int) Math.max(0, Math.min(255, Math.round(v)));
    }

    // ---------------------------------------------------------------------
    // Data file
    // ---------------------------------------------------------------------

    private static Data load() {
        try (InputStream in = SkinKit.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + RESOURCE);
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Data d = new Data();
            for (var e : root.getAsJsonObject("symbols").entrySet()) {
                d.symbols.put(e.getKey().charAt(0), e.getValue().getAsString());
            }
            JsonObject hair = root.getAsJsonObject("hair");
            hair.getAsJsonArray("male").forEach(n -> d.maleNames.add(n.getAsString()));
            hair.getAsJsonArray("female").forEach(n -> d.femaleNames.add(n.getAsString()));
            readBody(root.getAsJsonObject("male"), d.male);
            readBody(root.getAsJsonObject("female"), d.female);
            return d;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + RESOURCE, e);
        }
    }

    private static void readBody(JsonObject o, Body b) {
        for (var e : o.getAsJsonObject("faces").entrySet()) {
            JsonArray f = e.getValue().getAsJsonArray();
            b.faces.put(e.getKey(), new Face(f.get(0).getAsInt(), f.get(1).getAsInt(), f.get(2).getAsInt(),
                    f.get(3).getAsInt(), f.get(4).getAsString(), f.get(5).getAsString(), f.get(6).getAsString()));
        }
        for (var e : o.getAsJsonObject("base").entrySet()) {
            b.base.put(e.getKey(), e.getValue().getAsString());
        }
        readOps(o.getAsJsonArray("body"), b.body);
        for (JsonElement s : o.getAsJsonArray("styles")) {
            List<Op> ops = new ArrayList<>();
            readOps(s.getAsJsonArray(), ops);
            b.styles.add(ops);
        }
        for (JsonElement s : o.getAsJsonArray("eyes")) {
            List<Op> ops = new ArrayList<>();
            readOps(s.getAsJsonArray(), ops);
            b.eyes.add(ops);
        }
        for (JsonElement s : o.getAsJsonArray("outfits")) {
            List<Op> ops = new ArrayList<>();
            readOps(s.getAsJsonArray(), ops);
            b.outfits.add(ops);
        }
    }

    private static void readOps(JsonArray arr, List<Op> out) {
        for (JsonElement el : arr) {
            JsonObject o = el.getAsJsonObject();
            JsonArray rows = o.getAsJsonArray("r");
            String[] r = new String[rows.size()];
            for (int i = 0; i < r.length; i++) {
                r[i] = rows.get(i).getAsString();
            }
            out.add(new Op(o.get("t").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), r));
        }
    }
}
