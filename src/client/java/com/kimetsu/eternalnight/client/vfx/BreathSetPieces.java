package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.ability.breath.BreathElement;
import com.kimetsu.eternalnight.ability.breath.BreathGeometry;
import com.kimetsu.eternalnight.combat.ElementVfx;
import com.kimetsu.eternalnight.combat.FlameVfx;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Signature set pieces of the twelve breaths, drawn on top of a step's own
 * stroke (client only, same element palette and layer stack as every stroke).
 * Tier from the form JSON ({@code s<i>.tier}): 1 accent on every hit,
 * 2 the form's heaviest hit, 3 the ultimate's finisher.
 *
 * <ul>
 * <li>Thunder: bolts out of the sky onto the hit, branches; mega = thunder dragon.</li>
 * <li>Wind: tornado columns; mega = a tall twister throwing giant wind blades.</li>
 * <li>Stone: rock pillars bursting from a cracked ring; mega = falling boulder crater.</li>
 * <li>Mist: clone cuts from every side; mega = a dome of mist rings.</li>
 * <li>Serpent: a serpent head biting along a winding body.</li>
 * <li>Sound: stacked blast rings; mega = a dome of shock rings.</li>
 * <li>Insect: needles converging from all sides, a butterfly swarm.</li>
 * <li>Flower: an eight petal blossom opening on the ground, a petal storm.</li>
 * <li>Love: long whips waving out, a heart drawn in the air.</li>
 * <li>Beast: four huge claw rakes crossing; mega = a beast head pounce.</li>
 * <li>Sun: a sun disc with rays behind the caster; mega = a fire dragon circling.</li>
 * <li>Moon: crescents scattered at every angle; mega = a giant moon in the sky.</li>
 * </ul>
 */
public final class BreathSetPieces {

    private static final double TWO_PI = Math.PI * 2.0D;

    private BreathSetPieces() {
    }

    /**
     * @param at   where the step lands (hit point / centre)
     * @param feet caster feet now
     * @param look caster flat look now
     */
    public static void play(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look, long seed) {
        if (tier <= 0) {
            return;
        }
        Random random = new Random(seed ^ (long) (at.x * 31.0D + at.z * 17.0D));
        switch (el) {
            case THUNDER -> thunder(sink, el, tier, at, feet, look, random);
            case WIND -> wind(sink, el, tier, at, feet, look);
            case STONE -> stone(sink, el, tier, at, random);
            case MIST -> mist(sink, el, tier, at, look);
            case SERPENT -> serpent(sink, el, tier, at, feet, look, seed);
            case SOUND -> sound(sink, el, tier, at, random);
            case INSECT -> insect(sink, el, tier, at, random);
            case FLOWER -> flower(sink, el, tier, at, look);
            case LOVE -> love(sink, el, tier, at, feet, look);
            case BEAST -> beast(sink, el, tier, at, feet, look, seed);
            case SUN -> sun(sink, el, tier, at, feet, look, seed);
            case MOON -> moon(sink, el, tier, at, feet, look, random);
        }
    }

    // ------------------------------------------------------------------ thunder

    private static void thunder(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look, Random random) {
        bolt(sink, el, ground(at, feet), tier == 1 ? 7.0D : 14.0D, tier == 1 ? 0.5D : 1.0D, random);
        if (tier == 1) {
            return;
        }
        ElementVfx.groundRing(sink, el, ground(at, feet), 3.0D);
        ElementVfx.blast(sink, el, at, 2.5D, 24);
        for (int k = 0; k < 3; k++) {
            Vec3 off = at.add((random.nextDouble() - 0.5D) * 6.0D, 0.0D, (random.nextDouble() - 0.5D) * 6.0D);
            final Vec3 p = ground(off, feet);
            AbilityFxClient.later(2 + k * 2, () -> bolt(sink, el, p, 10.0D, 0.6D, random));
        }
        if (tier >= 3) {
            // Thunder dragon: rides the line from the caster through the target and beyond.
            Vec3 from = feet.add(0.0D, 1.6D, 0.0D).subtract(look.scale(3.0D));
            Vec3 to = at.add(look.scale(8.0D)).add(0.0D, 1.0D, 0.0D);
            DragonHeadFx.spawnElement(el, DragonHeadFx.KIND_DRAGON,
                    t -> lerp(from, to, Math.min(1.0D, t / 10.0D)).add(0.0D, Math.sin(t * 0.9D) * 0.8D, 0.0D),
                    2.2D, 16.0D, 8.0D, random.nextLong(), 1.6D);
            for (int k = 1; k <= 5; k++) {
                final Vec3 p = ground(lerp(from, to, k / 5.0D), feet);
                AbilityFxClient.later(k * 2, () -> bolt(sink, el, p, 12.0D, 0.9D, random));
            }
        }
    }

    private static void bolt(ClientVfxSink sink, BreathElement el, Vec3 groundAt, double height, double width, Random random) {
        List<Vec3> line = FlameVfx.line(groundAt.add(0.0D, height, 0.0D), groundAt.add(0.0D, 0.1D, 0.0D), 12);
        ElementVfx.stroke(sink, el, ElementVfx.jag(line, width * 1.4D, random.nextInt(1000)), width, 7, true);
        Vec3 mid = line.get(5);
        Vec3 branchEnd = mid.add((random.nextDouble() - 0.5D) * height * 0.5D, -height * 0.3D,
                (random.nextDouble() - 0.5D) * height * 0.5D);
        ElementVfx.stroke(sink, el, ElementVfx.jag(FlameVfx.line(mid, branchEnd, 6), width, random.nextInt(1000)),
                width * 0.45D, 6, false);
        ElementVfx.sparks(sink, el, groundAt.add(0.0D, 0.3D, 0.0D), 6, 0.6D);
    }

    // ------------------------------------------------------------------ wind

    private static void wind(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look) {
        Vec3 base = ground(at, feet);
        tornado(sink, el, base, tier == 1 ? 1.4D : 2.6D, tier == 1 ? 3.5D : 7.0D, tier == 1 ? 0.5D : 0.9D);
        if (tier == 1) {
            return;
        }
        AbilityFxClient.later(4, () -> tornado(sink, el, base, 2.2D, 8.0D, 0.8D));
        if (tier >= 3) {
            AbilityFxClient.later(8, () -> tornado(sink, el, base, 3.4D, 11.0D, 1.1D));
            // Four giant wind blades thrown outwards from the twister.
            for (int k = 0; k < 4; k++) {
                Vec3 dir = BreathGeometry.yaw(look, k * 90.0D + 45.0D);
                final int index = k;
                for (int step = 0; step < 5; step++) {
                    final double d = 2.0D + step * 2.5D;
                    final boolean head = step == 0;
                    AbilityFxClient.later(6 + step * 2 + index, () -> ElementVfx.stroke(sink, el,
                            FlameVfx.crescent(base.add(dir.scale(d)).add(0.0D, 1.2D, 0.0D), dir, 3.0D, 120.0D, 1, 0.0D, 0.0D),
                            1.2D, 5, head));
                }
            }
        }
    }

    private static void tornado(ClientVfxSink sink, BreathElement el, Vec3 base, double radius, double height, double width) {
        List<Vec3> spiral = new ArrayList<>();
        int samples = 30;
        for (int i = 0; i <= samples; i++) {
            double u = i / (double) samples;
            double a = u * Math.PI * 6.0D;
            double r = radius * (0.45D + 0.75D * u);
            spiral.add(base.add(Math.cos(a) * r, u * height, Math.sin(a) * r));
        }
        ElementVfx.stroke(sink, el, spiral, width, 12, true);
        ElementVfx.groundRing(sink, el, base, radius * 1.2D);
    }

    // ------------------------------------------------------------------ stone

    private static void stone(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Random random) {
        Vec3 base = new Vec3(at.x, Math.floor(at.y - 0.6D) + 0.05D, at.z);
        int pillars = tier == 1 ? 3 : tier == 2 ? 7 : 12;
        double ring = tier == 1 ? 1.6D : tier == 2 ? 3.0D : 4.5D;
        ElementVfx.groundRing(sink, el, base, ring + 0.8D);
        for (int k = 0; k < pillars; k++) {
            double a = TWO_PI * k / pillars + random.nextDouble() * 0.4D;
            double h = (tier == 1 ? 1.6D : 3.0D) + random.nextDouble() * (tier == 3 ? 3.5D : 1.5D);
            Vec3 p = base.add(Math.cos(a) * ring, 0.0D, Math.sin(a) * ring);
            Vec3 tip = p.add(-Math.cos(a) * 0.5D, h, -Math.sin(a) * 0.5D);
            final int delay = k % 3;
            Runnable draw = () -> {
                ElementVfx.stroke(sink, el, FlameVfx.line(p, tip, 5), tier == 1 ? 0.8D : 1.3D, 16, true);
                ElementVfx.shards(sink, el, tip, 3, 0.4D);
            };
            if (delay == 0) {
                draw.run();
            } else {
                AbilityFxClient.later(delay, draw);
            }
        }
        if (tier >= 2) {
            ElementVfx.blast(sink, el, at, ring, 30);
        }
        if (tier >= 3) {
            // A boulder falls on the centre: rings closing down, then the crater.
            for (int k = 0; k < 4; k++) {
                final double y = 12.0D - k * 3.0D;
                AbilityFxClient.later(k, () -> ElementVfx.stroke(sink, el,
                        FlameVfx.circle(base.add(0.0D, y, 0.0D), 1.6D, 0.0D, TWO_PI, 1, 0.0D), 1.4D, 4, false));
            }
            AbilityFxClient.later(5, () -> {
                ElementVfx.groundRing(sink, el, base, 6.5D);
                ElementVfx.blast(sink, el, base.add(0.0D, 0.4D, 0.0D), 5.0D, 40);
            });
        }
    }

    // ------------------------------------------------------------------ mist

    private static void mist(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 look) {
        int clones = tier == 1 ? 2 : tier == 2 ? 5 : 8;
        for (int k = 0; k < clones; k++) {
            Vec3 dir = BreathGeometry.yaw(look, 360.0D * k / clones + 20.0D);
            final Vec3 from = at.subtract(dir.scale(2.6D));
            final int side = k % 2 == 0 ? 1 : -1;
            AbilityFxClient.later(k, () -> {
                ElementVfx.afterimage(sink, el, FlameVfx.line(from.subtract(dir.scale(1.5D)), from, 4), 0.9D, 8);
                ElementVfx.stroke(sink, el, FlameVfx.crescent(from, dir, 2.4D, 110.0D, side, 0.4D, -0.4D), 0.9D, 9, true);
            });
        }
        if (tier >= 2) {
            Vec3 base = at.subtract(0.0D, 1.0D, 0.0D);
            double r = tier == 3 ? 7.0D : 4.0D;
            for (int ring = 0; ring < 4; ring++) {
                double y = ring * r * 0.22D;
                double rr = Math.sqrt(Math.max(0.2D, r * r - y * y));
                final List<Vec3> c = FlameVfx.circle(base.add(0.0D, y, 0.0D), rr, ring * 0.7D, TWO_PI, 1, 0.0D);
                AbilityFxClient.later(ring * 2, () -> ElementVfx.afterimage(sink, el, c, 0.8D, 14));
            }
            ElementVfx.motifs(sink, el, at, tier == 3 ? 24 : 12, r * 0.6D);
        }
    }

    // ------------------------------------------------------------------ serpent

    private static void serpent(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look, long seed) {
        if (tier == 1) {
            ElementVfx.stroke(sink, el, coil(at, 1.2D, 1.6D, 2.0D), 0.5D, 9, true);
            return;
        }
        Vec3 from = feet.add(0.0D, 1.0D, 0.0D).subtract(look.scale(1.5D));
        Vec3 right = BreathGeometry.right(look);
        double len = from.distanceTo(at) + 4.0D;
        double scale = tier == 3 ? 1.9D : 1.1D;
        double life = tier == 3 ? 18.0D : 12.0D;
        Vec3 dir = at.subtract(from).normalize();
        DragonHeadFx.spawnElement(el, DragonHeadFx.KIND_DRAGON, t -> {
            double u = Math.min(1.0D, t / (life - 5.0D));
            return from.add(dir.scale(len * u)).add(right.scale(Math.sin(u * Math.PI * 3.0D) * 1.8D))
                    .add(0.0D, Math.sin(u * Math.PI) * 0.8D, 0.0D);
        }, scale, life, life - 5.0D, seed, tier == 3 ? 1.5D : 1.0D);
        if (tier >= 3) {
            AbilityFxClient.later(10, () -> ElementVfx.stroke(sink, el, coil(at.subtract(0.0D, 1.0D, 0.0D), 2.6D, 4.5D, 3.0D),
                    1.2D, 14, true));
        }
    }

    private static List<Vec3> coil(Vec3 base, double radius, double height, double turns) {
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i <= 24; i++) {
            double u = i / 24.0D;
            double a = u * TWO_PI * turns;
            out.add(base.add(Math.cos(a) * radius, u * height, Math.sin(a) * radius));
        }
        return out;
    }

    // ------------------------------------------------------------------ sound

    private static void sound(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Random random) {
        int blasts = tier == 1 ? 1 : tier == 2 ? 3 : 6;
        for (int k = 0; k < blasts; k++) {
            Vec3 p = k == 0 ? at : at.add((random.nextDouble() - 0.5D) * 5.0D, random.nextDouble() * 1.5D,
                    (random.nextDouble() - 0.5D) * 5.0D);
            final int index = k;
            AbilityFxClient.later(1 + k * 2, () -> {
                ElementVfx.blast(sink, el, p, tier == 1 ? 1.2D : 2.2D, tier == 1 ? 10 : 20);
                ElementVfx.stroke(sink, el, FlameVfx.circle(p, tier == 1 ? 1.4D : 2.5D + index * 0.5D, 0.0D, TWO_PI, 1, 0.0D),
                        0.7D, 6, false);
            });
        }
        if (tier >= 2) {
            Vec3 base = new Vec3(at.x, Math.floor(at.y - 0.6D) + 0.05D, at.z);
            for (int k = 0; k < 3; k++) {
                final double r = 2.5D + k * 2.2D * (tier == 3 ? 1.5D : 1.0D);
                AbilityFxClient.later(k * 3, () -> ElementVfx.groundRing(sink, el, base, r));
            }
        }
        if (tier >= 3) {
            // Dome of shock rings: vertical rings turned around the blast.
            for (int k = 0; k < 6; k++) {
                double a = Math.PI * k / 6.0D;
                Vec3 axis = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
                List<Vec3> ring = new ArrayList<>();
                for (int i = 0; i <= 20; i++) {
                    double b = Math.PI * i / 20.0D;
                    ring.add(at.add(axis.scale(Math.cos(b) * 5.0D)).add(0.0D, Math.sin(b) * 5.0D - 1.0D, 0.0D));
                }
                final List<Vec3> r = ring;
                AbilityFxClient.later(4 + k, () -> ElementVfx.stroke(sink, el, r, 0.8D, 8, false));
            }
        }
    }

    // ------------------------------------------------------------------ insect

    private static void insect(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Random random) {
        int needles = tier == 1 ? 2 : tier == 2 ? 6 : 12;
        for (int k = 0; k < needles; k++) {
            double yaw = random.nextDouble() * TWO_PI;
            double pitch = (random.nextDouble() - 0.3D) * 1.0D;
            Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
            Vec3 from = at.add(dir.scale(tier == 3 ? 7.0D : 4.5D));
            AbilityFxClient.later(k / 2, () -> ElementVfx.stroke(sink, el, FlameVfx.line(from, at, 6), 0.35D, 6, true));
        }
        ElementVfx.motifs(sink, el, at, tier == 1 ? 4 : tier == 2 ? 14 : 30, tier == 3 ? 3.0D : 1.5D);
        if (tier >= 3) {
            // Butterfly swarm spirals up around the target.
            for (int k = 0; k < 6; k++) {
                final int index = k;
                AbilityFxClient.later(k * 2, () -> ElementVfx.motifs(sink, el,
                        at.add(Math.cos(index) * 2.5D, index * 0.6D, Math.sin(index) * 2.5D), 6, 1.0D));
            }
        }
    }

    // ------------------------------------------------------------------ flower

    private static void flower(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 look) {
        if (tier == 1) {
            ElementVfx.motifs(sink, el, at, 6, 0.8D);
            return;
        }
        Vec3 base = new Vec3(at.x, Math.floor(at.y - 0.6D) + 0.15D, at.z);
        double size = tier == 3 ? 7.0D : 4.0D;
        int petals = 8;
        for (int k = 0; k < petals; k++) {
            double a = TWO_PI * k / petals;
            Vec3 dir = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
            Vec3 side = BreathGeometry.right(dir);
            List<Vec3> petal = new ArrayList<>();
            for (int i = 0; i <= 14; i++) {
                double u = i / 14.0D;
                double w = Math.sin(u * Math.PI) * size * 0.28D;
                double out = Math.sin(u * Math.PI * 0.5D) * size;
                double back = u > 0.5D ? (u - 0.5D) * 2.0D : 0.0D;
                petal.add(base.add(dir.scale(out * (1.0D - back * 0.85D))).add(side.scale(w * (u < 0.5D ? 1 : -1)))
                        .add(0.0D, Math.sin(u * Math.PI) * size * 0.12D, 0.0D));
            }
            final List<Vec3> p = petal;
            AbilityFxClient.later(k / 2, () -> ElementVfx.stroke(sink, el, p, tier == 3 ? 1.1D : 0.75D, 16, true));
        }
        ElementVfx.blast(sink, el, base.add(0.0D, 0.5D, 0.0D), size * 0.35D, 18);
        ElementVfx.motifs(sink, el, base.add(0.0D, 1.5D, 0.0D), tier == 3 ? 36 : 16, size * 0.6D);
    }

    // ------------------------------------------------------------------ love

    private static void love(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look) {
        Vec3 right = BreathGeometry.right(look);
        int whips = tier == 1 ? 1 : tier == 2 ? 3 : 5;
        Vec3 from = feet.add(0.0D, 1.3D, 0.0D);
        for (int k = 0; k < whips; k++) {
            double spread = (k - (whips - 1) / 2.0D) * 18.0D;
            Vec3 dir = BreathGeometry.yaw(look, spread);
            double len = from.distanceTo(at) + 4.0D;
            final int index = k;
            List<Vec3> whip = new ArrayList<>();
            for (int i = 0; i <= 20; i++) {
                double u = i / 20.0D;
                whip.add(from.add(dir.scale(len * u)).add(BreathGeometry.right(dir).scale(Math.sin(u * Math.PI * 4.0D + index) * 0.9D * u))
                        .add(0.0D, Math.sin(u * Math.PI * 3.0D) * 0.5D, 0.0D));
            }
            AbilityFxClient.later(k, () -> ElementVfx.stroke(sink, el, whip, 0.55D, 10, true));
        }
        if (tier >= 2) {
            double size = tier == 3 ? 3.2D : 1.8D;
            Vec3 c = at.add(0.0D, 0.6D, 0.0D);
            List<Vec3> heart = new ArrayList<>();
            for (int i = 0; i <= 28; i++) {
                double t = TWO_PI * i / 28.0D;
                double x = 16.0D * Math.pow(Math.sin(t), 3);
                double y = 13.0D * Math.cos(t) - 5.0D * Math.cos(2 * t) - 2.0D * Math.cos(3 * t) - Math.cos(4 * t);
                heart.add(c.add(right.scale(x / 16.0D * size)).add(0.0D, y / 16.0D * size, 0.0D));
            }
            ElementVfx.stroke(sink, el, heart, tier == 3 ? 0.9D : 0.6D, 16, true);
            ElementVfx.motifs(sink, el, c, tier == 3 ? 20 : 8, size);
        }
    }

    // ------------------------------------------------------------------ beast

    private static void beast(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look, long seed) {
        int rakes = tier == 1 ? 2 : 4;
        double size = tier == 1 ? 1.6D : tier == 2 ? 3.0D : 4.2D;
        Vec3 right = BreathGeometry.right(look);
        for (int set = 0; set < (tier == 1 ? 1 : 2); set++) {
            int side = set == 0 ? 1 : -1;
            for (int k = 0; k < rakes; k++) {
                double off = (k - (rakes - 1) / 2.0D) * 0.55D;
                Vec3 a = at.add(right.scale(-size * side + off)).add(0.0D, size * 0.8D, 0.0D);
                Vec3 b = at.add(right.scale(size * side + off)).add(0.0D, -size * 0.5D, 0.0D);
                final List<Vec3> line = FlameVfx.line(a.subtract(look.scale(0.6D)), b.subtract(look.scale(0.6D)), 8);
                AbilityFxClient.later(set * 3 + k / 2, () -> ElementVfx.stroke(sink, el, line, tier == 1 ? 0.35D : 0.6D, 10, true));
            }
        }
        if (tier >= 2) {
            ElementVfx.blast(sink, el, at, size * 0.6D, 18);
        }
        if (tier >= 3) {
            Vec3 from = feet.add(0.0D, 2.5D, 0.0D).subtract(look.scale(2.0D));
            Vec3 to = at.add(0.0D, 0.8D, 0.0D);
            DragonHeadFx.spawnElement(el, DragonHeadFx.KIND_TIGER, t -> {
                double u = Math.min(1.0D, t / 7.0D);
                return lerp(from, to, u).add(0.0D, Math.sin(u * Math.PI) * 2.0D, 0.0D);
            }, 2.0D, 12.0D, 7.0D, seed, 1.2D);
        }
    }

    // ------------------------------------------------------------------ sun

    private static void sun(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look, long seed) {
        if (tier == 1) {
            ElementVfx.stroke(sink, el, FlameVfx.circle(at, 1.0D, 0.0D, TWO_PI, 1, 0.0D), 0.4D, 7, false);
            ElementVfx.bits(sink, el, at, 4, 0.5D);
            return;
        }
        // Sun disc standing behind the caster with rays.
        double r = tier == 3 ? 4.2D : 2.6D;
        Vec3 c = feet.subtract(look.scale(1.2D)).add(0.0D, r + 1.0D, 0.0D);
        Vec3 right = BreathGeometry.right(look);
        List<Vec3> disc = new ArrayList<>();
        for (int i = 0; i <= 28; i++) {
            double a = TWO_PI * i / 28.0D;
            disc.add(c.add(right.scale(Math.cos(a) * r)).add(0.0D, Math.sin(a) * r, 0.0D));
        }
        ElementVfx.stroke(sink, el, disc, tier == 3 ? 1.2D : 0.8D, 18, true);
        for (int k = 0; k < 12; k++) {
            double a = TWO_PI * k / 12.0D;
            Vec3 d = right.scale(Math.cos(a)).add(0.0D, Math.sin(a), 0.0D);
            final List<Vec3> ray = FlameVfx.line(c.add(d.scale(r * 1.15D)), c.add(d.scale(r * 1.7D)), 3);
            AbilityFxClient.later(k % 3, () -> ElementVfx.stroke(sink, el, ray, 0.5D, 12, false));
        }
        ElementVfx.blast(sink, el, at, r * 0.7D, 24);
        ElementVfx.groundRing(sink, el, ground(at, feet), r);
        if (tier >= 3) {
            Vec3 center = ground(at, feet).add(0.0D, 1.5D, 0.0D);
            DragonHeadFx.spawnElement(el, DragonHeadFx.KIND_DRAGON, t -> {
                double a = t * 0.45D;
                double rr = 6.0D - Math.min(4.5D, t * 0.25D);
                return center.add(Math.cos(a) * rr, Math.sin(t * 0.3D) * 1.2D + t * 0.12D, Math.sin(a) * rr);
            }, 2.4D, 20.0D, 16.0D, seed, 1.8D);
        }
    }

    // ------------------------------------------------------------------ moon

    private static void moon(ClientVfxSink sink, BreathElement el, int tier, Vec3 at, Vec3 feet, Vec3 look, Random random) {
        int count = tier == 1 ? 3 : tier == 2 ? 8 : 16;
        double spread = tier == 1 ? 2.0D : tier == 2 ? 4.0D : 7.0D;
        for (int k = 0; k < count; k++) {
            Vec3 p = at.add((random.nextDouble() - 0.5D) * spread * 2.0D, (random.nextDouble() - 0.3D) * spread * 0.6D,
                    (random.nextDouble() - 0.5D) * spread * 2.0D);
            Vec3 dir = BreathGeometry.yaw(look, random.nextDouble() * 360.0D);
            double roll = (random.nextDouble() - 0.5D) * 140.0D;
            double rad = 0.9D + random.nextDouble() * (tier == 1 ? 0.6D : 1.6D);
            final List<Vec3> arc = FlameVfx.verticalArc(p, dir, rad, -70.0D, 70.0D, roll, 10);
            AbilityFxClient.later(k / 3, () -> ElementVfx.stroke(sink, el, arc, 0.35D + rad * 0.15D, 9, true));
        }
        if (tier >= 3) {
            // A giant moon hangs over the field, then crescents rain from it.
            Vec3 c = ground(at, feet).add(look.scale(2.0D)).add(0.0D, 10.0D, 0.0D);
            Vec3 right = BreathGeometry.right(look);
            List<Vec3> full = new ArrayList<>();
            for (int i = 0; i <= 30; i++) {
                double a = TWO_PI * i / 30.0D;
                full.add(c.add(right.scale(Math.cos(a) * 5.0D)).add(0.0D, Math.sin(a) * 5.0D, 0.0D));
            }
            ElementVfx.stroke(sink, el, full, 1.4D, 24, true);
            for (int k = 0; k < 8; k++) {
                Vec3 from = c.add((random.nextDouble() - 0.5D) * 8.0D, -2.0D, (random.nextDouble() - 0.5D) * 8.0D);
                Vec3 to = ground(from, feet);
                final List<Vec3> fall = FlameVfx.line(from, to, 6);
                AbilityFxClient.later(4 + k, () -> {
                    ElementVfx.stroke(sink, el, fall, 0.5D, 6, true);
                    ElementVfx.groundRing(sink, el, to, 1.2D);
                });
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Vec3 ground(Vec3 at, Vec3 feet) {
        return new Vec3(at.x, Math.min(at.y, feet.y + 0.05D), at.z);
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
        return a.add(b.subtract(a).scale(t));
    }
}
