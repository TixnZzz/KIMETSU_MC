package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.ability.breath.BreathData;
import com.kimetsu.eternalnight.ability.breath.BreathData.Spec;
import com.kimetsu.eternalnight.ability.breath.BreathData.Step;
import com.kimetsu.eternalnight.ability.breath.BreathElement;
import com.kimetsu.eternalnight.ability.breath.BreathGeometry;
import com.kimetsu.eternalnight.client.light.PowerColors;
import com.kimetsu.eternalnight.client.light.SkillLights;
import com.kimetsu.eternalnight.combat.ElementVfx;
import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.client.vfx.SigilFx.Sigil;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Blood Demon Art visuals. The step geometry is the same the server hits with
 * ({@link BreathGeometry}); what is drawn on it is the art's own signature
 * shape, picked by the step's {@code fx} code (written by
 * {@code tools/bda/gen_bda_data.py}). Bare-hand arts: no sword strokes.
 * Colours and particles are the element's ({@link ElementVfx}); cube caps stay.
 */
public final class BdaFx {

    // fx codes, keep in sync with tools/bda/gen_bda_data.py
    static final int PUNCH = 1, RING = 2, NEEDLE = 3, LOTUS = 4, ICICLE = 5, FAN = 6, SICKLE = 7, DOME = 8, OBI = 9,
            WEB = 10, BOLT = 11, GUST = 12, SPEAR = 13, SCREAM = 14, DRAGON = 15, DOOR = 16, PILLAR = 17, LATTICE = 18,
            KICK = 19, CLAW = 20, BLAZE = 21, TEMARI = 22, ARROW = 23, EYE = 24, TENDRIL = 25, STATUE = 26, MINE = 27,
            SLEEP = 28, BLADEFLY = 29, CAGE = 30, FEATHER = 31, BLOOM = 32, COMET = 33, THUNDERBEAST = 34, ROOTS = 35,
            XREAP = 36, VENOM = 37, FLURRY = 38, FROSTBEAM = 39, SHATTER = 40, RUPTURE = 41, HELLPILLAR = 42, AMBUSH = 43,
            WALLS = 44, PHANTOM = 45, DEVOUR = 46;

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final double TWO_PI = Math.PI * 2.0D;

    private BdaFx() {
    }

    public static void draw(ClientVfxSink sink, BreathElement el, Spec spec, Step step, Vec3 feet, Vec3 look, Vec3 mark,
                            LivingEntity focus) {
        Ctx c = new Ctx(sink, el, spec, step, feet, look, focus);
        boolean plainSickle = el == BreathElement.SICKLE && c.slot == 1; // Flying Blood Sickles: no pale decals
        if (step == firstAction(spec) && !spec.ultimate() && (el != BreathElement.COMPASS || c.needle) && !plainSickle
                && !com.kimetsu.eternalnight.ability.SkillIds.isDemonBasic(spec.id())) {
            // Technique development: the art's sigil opens under the caster on every cast.
            double radius = spec.ultimate() ? 9.0D : c.tier >= 2 || spec.steps().size() > 3 ? 4.2D : 3.0D;
            SigilFx.ground(sigilOf(el), feet, radius, spec.ultimate() ? 3.2F : 1.6F,
                    el == BreathElement.COMPASS ? 0.0D : 0.5D, Math.atan2(c.look.z, c.look.x));
        }
        if (c.tier >= 3 && step == firstTier3(spec)) {
            // Once per ultimate: the art's huge sigil and set piece.
            ultimate(c, focus != null && focus.isAlive() ? focus.position() : feet.add(c.look.scale(4.0D)));
        }
        switch (step.kind) {
            case BreathData.CAPSULE -> capsule(c, mark);
            case BreathData.SECTOR -> sector(c);
            case BreathData.SPHERE -> sphere(c);
            case BreathData.PROJECTILE -> projectile(c);
            case BreathData.ZONE -> zone(c);
            case BreathData.COUNTER, BreathData.GUARD -> stance(c);
            case BreathData.BUFF -> buff(c);
            default -> {
            }
        }
    }

    /** Everything a shape needs about the step being drawn. */
    private static final class Ctx {
        final ClientVfxSink sink;
        final BreathElement el;
        final Step step;
        final Vec3 feet;
        final Vec3 look;
        final LivingEntity focus;
        final int fx;
        final int tier;
        final double big;
        final boolean ult;
        /**
         * Akaza's snowflake (Technique Development: Compass Needle) belongs to the Compass
         * Needle forms (4, 9) and the ult only; his other moves leave a shockwave ring.
         */
        final boolean needle;
        /** The form's slot, 1..11 (basics are 95+). */
        final int slot;

        Ctx(ClientVfxSink sink, BreathElement el, Spec spec, Step step, Vec3 feet, Vec3 look, LivingEntity focus) {
            this.sink = sink;
            this.el = el;
            this.step = step;
            this.feet = feet;
            this.look = flat(look, new Vec3(0.0D, 0.0D, 1.0D));
            this.focus = focus;
            this.fx = step.i("fx");
            this.tier = step.i("tier");
            this.ult = spec.ultimate();
            int slot = spec.id() % 100;
            this.slot = slot;
            this.needle = el != BreathElement.COMPASS || slot == 4 || slot == 9 || slot == 11;
            this.big = 1.6D * (spec.ultimate() ? 1.3D : 1.0D) * (tier >= 3 ? 1.25D : 1.0D);
        }

        /** Draws the path in the art's material (ice, fire, wood...), not as a glowing ribbon. */
        void stroke(List<Vec3> path, double width, int life, boolean head) {
            material(this, path, width * big, life, head, matOf(this));
        }

        void stroke(List<Vec3> path, double width, int life, boolean head, M m) {
            material(this, path, width * big, life, head, m);
        }

        long seed() {
            return step.index * 7919L + (long) (feet.x * 13.0D) + (long) (feet.z * 31.0D);
        }
    }

    // ------------------------------------------------------------------ step kinds

    private static void capsule(Ctx c, Vec3 mark) {
        Step s = c.step;
        Vec3 b = BreathGeometry.local(c.feet, c.look, s.d("f1"), s.d("s1"), s.d("h1"));
        boolean fromMark = s.i("mark") == 1 && mark != null;
        Vec3 a = fromMark ? mark.add(0.0D, s.d("h0"), 0.0D) : BreathGeometry.local(c.feet, c.look, s.d("f0"), s.d("s0"), s.d("h0"));
        List<Vec3> path = BreathGeometry.curve(a, b, s.d("bend") * s.side, 14);
        double r = Math.max(0.5D, s.d("r"));
        Vec3 dir = flat(b.subtract(a), c.look);
        switch (c.fx) {
            case PUNCH -> {
                if (c.ult) {
                    // Chaotic Afterglow: thin blue-silver streaks, many at once, not fat ribbons.
                    Vec3 right = BreathGeometry.right(dir);
                    for (int k = -1; k <= 1; k++) {
                        Vec3 off = right.scale(k * 0.7D).add(0.0D, k * 0.35D, 0.0D);
                        int age = Math.abs(k);
                        boolean lead = k == 0;
                        AbilityFxClient.later(Math.max(1, age), () -> c.stroke(shift(path, off),
                                lead ? 0.32D : 0.16D, 6, lead));
                    }
                    if (!c.step.hits()) {
                        burst(c, ground(c, b), 1.6D, 6);
                    }
                } else {
                    // Akaza: a straight air-burst along the fist line, a snowflake where it lands.
                    c.stroke(path, clamp(r * 0.6D, 0.4D, 1.0D), 8, true);
                    c.stroke(path, clamp(r * 1.2D, 0.6D, (1.8D)) * 0.35D, 10, false, M.AIR);
                    for (int k = 1; k <= 2; k++) {
                        Vec3 at = a.add(b.subtract(a).scale(k / 2.0D));
                        double rr = 0.5D + k * 0.3D * r;
                        AbilityFxClient.later(k, () -> c.stroke(faceRing(at, dir, rr, 16), 0.25D, 7, false));
                    }
                    if (!c.step.hits()) {
                        snowflake(c, ground(c, b), 1.2D + r, 8);
                    }
                }
            }
            case NEEDLE -> {
                c.stroke(path, 0.45D, 8, true);
                compass(c, ground(c, b), 1.6D + r);
            }
            case SICKLE -> {
                // Gyutaro: blood sickles thrown spinning along the line.
                for (int k = 0; k <= 3; k++) {
                    Vec3 at = a.add(b.subtract(a).scale(k / 3.0D));
                    int age = k;
                    AbilityFxClient.later(age, () -> spinSickle(c, at, dir, 1.0D + r * 0.6D, age));
                }
                if (c.slot != 1) {
                    // Flying Blood Sickles (form 1) stays pure blood red: no pale pink afterimage band.
                    c.stroke(path, clamp(r * 1.4D, 0.6D, (2.2D)) * 0.35D, 9, false, M.AIR);
                }
            }
            case OBI -> {
                // Daki: a wide wavy sash cutting along the line, a thin edge beside it.
                List<Vec3> band = wave(path, BreathGeometry.right(dir), 0.35D + r * 0.25D, 2.0D, c.step.index);
                c.stroke(band, clamp(r * 1.5D, 0.7D, 2.6D), 12, true);
                c.stroke(shift(band, new Vec3(0.0D, 0.25D, 0.0D)), 0.25D, 10, false);
            }
            case SPEAR -> {
                // Karaku: a straight spear thrust, two shafts beside it.
                c.stroke(path, clamp(r * 1.1D, 0.5D, 1.8D), 9, true);
                Vec3 right = BreathGeometry.right(dir);
                c.stroke(shift(path, right.scale(0.55D)), 0.3D, 7, false);
                c.stroke(shift(path, right.scale(-0.55D)), 0.3D, 7, false);
                ElementVfx.shards(c.sink, c.el, b, 6, 0.4D);
            }
            case DOOR -> {
                door(c, a, dir, 1.6D, 2.4D);
                door(c, b, dir, 1.6D, 2.4D);
                c.stroke(FlameVfx.line(a.add(0.0D, 1.0D, 0.0D), b.add(0.0D, 1.0D, 0.0D), 10), 0.5D, 7, false);
            }
            case PILLAR -> {
                // Nakime: wooden pillars punch up one after another along the line.
                // Sparse (one every ~3 blocks) and waist-to-head high, so the target stays visible.
                int n = Math.max(2, (int) (a.distanceTo(b) / 3.0D));
                for (int k = 0; k <= n; k++) {
                    Vec3 at = ground(c, a.add(b.subtract(a).scale(k / (double) n)));
                    AbilityFxClient.later(k, () -> pillar(c, at, 1.6D + r * 0.6D, 0.5D + r * 0.3D));
                }
            }
            case KICK -> {
                // Yahaba/Susamaru line: a low sweeping kick arc, blood bursts.
                c.stroke(path, clamp(r * 1.2D, 0.6D, 2.0D), 10, true);
                c.stroke(FlameVfx.verticalArc(b.subtract(dir.scale(0.6D)), dir, 1.6D + r * 0.5D, -50.0D, 120.0D,
                        25.0D * c.step.side, 16), clamp(r, 0.6D, 1.8D), 10, true);
                blaze(c, b, 0.8D + r * 0.4D);
            }
            case CLAW -> claw(c, path, dir, r);
            case MINE -> {
                c.stroke(path, 0.4D, 7, false);
                mine(c, ground(c, b), r, 0);
            }
            case TEMARI -> {
                c.stroke(path, clamp(r * 0.9D, 0.4D, 1.4D), 8, true);
                temari(c, b, 0.6D + r * 0.4D, c.step.index);
            }
            case ARROW -> arrows(c, a, b, dir, r);
            case EYE -> {
                // Enmu: an eye opens on the line, its gaze is the cut.
                c.stroke(path, clamp(r, 0.5D, 1.6D), 10, true);
                eye(c, b.add(0.0D, 0.3D, 0.0D), dir, 0.9D + r * 0.4D);
            }
            case TENDRIL -> tendrils(c, a, b, r);
            case BLADEFLY -> bladeFly(c, path, r);
            case COMET -> comet(c, a, b, dir, r);
            case THUNDERBEAST -> thunderBeast(c, path, dir, r);
            case XREAP -> xreapThrow(c, path, r);
            case VENOM -> venomRay(c, a, b, dir, r);
            case FLURRY -> flurryKick(c, a, b, dir, r);
            case FROSTBEAM -> frostBeam(c, a, b, dir, r);
            case AMBUSH -> ambush(c, a, b, dir, path, r);
            case PHANTOM -> phantom(c, a, b, dir, path, r);
            case DEVOUR -> devour(c, a, b, dir, r);
            case SLEEP -> {
                c.stroke(path, 0.4D, 10, false);
                zzz(c, b.add(0.0D, 0.6D, 0.0D), dir);
            }
            default -> {
                c.stroke(path, clamp(r * 1.4D, 0.6D, 2.4D), 11, true);
                c.stroke(path, clamp(r * 2.0D, 0.8D, (2.8D)) * 0.35D, 12, false, M.AIR);
            }
        }
        if (c.step.hits()) {
            ElementVfx.sparks(c.sink, c.el, b, 5, 0.5D);
            impact(c, ground(c, b), 1.2D + r);
        }
    }

    private static void sector(Ctx c) {
        Step s = c.step;
        if (c.fx == 0 && s.i("grab") > 0 && !s.hits()) {
            return; // an invisible pin (holds the foe for a combo): nothing to draw
        }
        Vec3 dir = BreathGeometry.yaw(c.look, s.d("yaw"));
        double r = Math.max(1.0D, s.d("r"));
        double ang = Math.min(360.0D, s.d("ang"));
        double up = s.d("up");
        Vec3 center = c.feet.add(0.0D, up > 0.0D ? up : 1.0D, 0.0D);
        boolean full = ang >= 359.0D;
        switch (c.fx) {
            case FAN -> {
                // Doma: the golden fans sweep a sheet of frozen mist, three layers deep.
                for (int k = 0; k < 3; k++) {
                    double h = 0.4D + k * 0.55D;
                    double rr = r * (0.55D + k * 0.18D);
                    int age = k * 2;
                    AbilityFxClient.later(Math.max(1, age), () -> c.stroke(FlameVfx.crescent(c.feet.add(0.0D, h, 0.0D), dir, rr,
                            Math.max(60.0D, ang), c.step.side, 0.0D, 0.0D), clamp(r * 0.28D, 0.6D, 1.8D), 12, true));
                }
                ElementVfx.shards(c.sink, c.el, c.feet.add(dir.scale(r * 0.6D)).add(0.0D, 1.0D, 0.0D), 10, r * 0.35D);
            }
            case ICICLE -> fieldSpikes(c, c.feet, dir, r, full ? 360.0D : ang, 2.0D);
            case LOTUS -> lotus(c, c.feet.add(dir.scale(full ? 0.0D : r * 0.5D)), full ? r * 0.8D : r * 0.5D);
            case BLOOM -> bloodSplash(c, center, dir, r, ang);
            case SICKLE -> {
                for (int k = 0; k < 2; k++) {
                    int side = k == 0 ? c.step.side : -c.step.side;
                    c.stroke(FlameVfx.crescent(center, dir, r * 0.85D, Math.max(60.0D, ang), side, 0.3D * side, -0.3D * side),
                            clamp(r * 0.3D, 0.7D, 1.8D), 11, k == 0);
                }
            }
            case DOME -> dome(c, c.feet, r, full ? 360.0D : ang, dir);
            case OBI -> {
                for (int k = 0; k < (full ? 4 : 3); k++) {
                    Vec3 d = full ? BreathGeometry.yaw(dir, k * 90.0D) : BreathGeometry.yaw(dir, -ang * 0.5D + ang * k / 2.0D);
                    List<Vec3> line = FlameVfx.line(center.add(d.scale(0.6D)), center.add(d.scale(r)), 12);
                    c.stroke(wave(line, BreathGeometry.right(d), 0.5D, 1.5D, k), 1.0D, 12, k == 0);
                }
            }
            case WEB -> web(c, c.feet.add(dir.scale(full ? 0.0D : r * 0.45D)), full ? r : r * 0.6D);
            case GUST -> {
                // Sekido (joy): the fan gusts in rolling waves.
                for (int k = 0; k < 4; k++) {
                    double rr = r * (0.35D + k * 0.2D);
                    AbilityFxClient.later(Math.max(1, k * 2), () -> c.stroke(FlameVfx.crescent(c.feet.add(0.0D, 0.9D, 0.0D),
                            dir, rr, Math.max(50.0D, ang), 1, 0.4D, 0.1D), 0.7D, 9, true));
                }
                ElementVfx.bits(c.sink, c.el, center.add(dir.scale(r * 0.5D)), 10, r * 0.3D);
            }
            case SCREAM -> scream(c, center, dir, r);
            case DOOR -> {
                door(c, c.feet.add(dir.scale(1.2D)), dir, 2.0D, 3.0D);
                c.stroke(FlameVfx.crescent(center, dir, r * 0.85D, Math.max(60.0D, ang), c.step.side, 0.2D, -0.2D), 1.0D, 10, true);
            }
            case KICK -> {
                double rr = r * 0.85D;
                if (full) {
                    c.stroke(FlameVfx.circle(c.feet.add(0.0D, 0.6D, 0.0D), rr, Math.atan2(dir.z, dir.x), TWO_PI * 1.1D,
                            c.step.side, 0.5D), clamp(r * 0.35D, 0.8D, 2.0D), 11, true);
                    ElementVfx.groundRing(c.sink, c.el, c.feet, rr);
                } else {
                    c.stroke(FlameVfx.crescent(c.feet.add(0.0D, 0.7D, 0.0D), dir, rr, Math.max(60.0D, ang), c.step.side, 0.6D,
                            -0.2D), clamp(r * 0.35D, 0.8D, 2.0D), 11, true);
                }
                blaze(c, c.feet.add(dir.scale(full ? 0.0D : rr * 0.6D)), r * 0.4D);
            }
            case MINE -> {
                for (int k = 0; k < 5; k++) {
                    Vec3 d = BreathGeometry.yaw(dir, full ? k * 72.0D : -ang * 0.5D + ang * k / 4.0D);
                    mine(c, c.feet.add(d.scale(r * 0.7D)), 0.8D, k * 2);
                }
            }
            case ARROW -> {
                int lanes = full ? 8 : 5;
                for (int k = 0; k < lanes; k++) {
                    Vec3 d = full ? BreathGeometry.yaw(dir, k * 360.0D / lanes) : BreathGeometry.yaw(dir, -ang * 0.5D + ang * k / (lanes - 1.0D));
                    chevron(c, center.add(d.scale(r * 0.75D)), d, 0.7D, 9);
                    c.stroke(FlameVfx.line(center.add(d.scale(0.8D)), center.add(d.scale(r * 0.75D)), 6), 0.3D, 7, false);
                }
            }
            case EYE -> {
                eye(c, center.add(dir.scale(1.2D)).add(0.0D, 0.4D, 0.0D), dir, 1.4D);
                c.stroke(FlameVfx.crescent(center, dir, r * 0.85D, Math.max(60.0D, ang), 1, 0.0D, 0.0D), 0.6D, 10, false);
            }
            case TENDRIL -> {
                for (int k = 0; k < 5; k++) {
                    Vec3 d = BreathGeometry.yaw(dir, full ? k * 72.0D : -ang * 0.5D + ang * k / 4.0D);
                    tendril(c, c.feet.add(d.scale(0.8D)), c.feet.add(d.scale(r)).add(0.0D, 1.2D, 0.0D), k);
                }
            }
            default -> {
                if (full) {
                    c.stroke(FlameVfx.circle(center.add(0.0D, -0.2D, 0.0D), r * 0.85D, Math.atan2(dir.z, dir.x), TWO_PI * 1.05D,
                            c.step.side, 0.4D), clamp(r * 0.3D, 0.8D, 2.0D), 12, true);
                    ElementVfx.groundRing(c.sink, c.el, c.feet, r * 0.85D);
                } else {
                    c.stroke(FlameVfx.crescent(center, dir, r * 0.85D, Math.max(40.0D, ang), c.step.side, 0.2D, -0.2D),
                            clamp(r * 0.3D, 0.8D, 2.0D), 12, true);
                }
            }
        }
        if (c.tier >= 2) {
            ElementVfx.motifs(c.sink, c.el, center.add(dir.scale(r * 0.5D)), 2 + c.tier, r * 0.3D);
        }
        if (c.step.hits()) {
            impact(c, full ? c.feet : c.feet.add(dir.scale(r * 0.55D)), full ? r : r * 0.6D);
        }
    }

    private static void sphere(Ctx c) {
        Step s = c.step;
        Vec3 center = BreathGeometry.local(c.feet, c.look, s.d("f"), s.d("s"), s.d("up"));
        double r = Math.max(0.8D, s.d("r"));
        Vec3 g = new Vec3(center.x, c.feet.y, center.z);
        impact(c, g, r);
        switch (c.fx) {
            case CAGE -> cage(c, g, r);
            case BLOOM -> bloom(c, g, r);
            case THUNDERBEAST -> thunderRoar(c, g, r);
            case ROOTS -> roots(c, g, r);
            case XREAP -> xreapCross(c, g, r);
            case VENOM -> venomBurst(c, g, r);
            case FLURRY -> flurryFinish(c, g, r);
            case FROSTBEAM -> frostBloom(c, g, r);
            case SHATTER -> shatter(c, g, r);
            case RUPTURE -> rupture(c, g, r);
            case HELLPILLAR -> hellPillar(c, g, r);
            case WALLS -> walls(c, g, r);
            case RING -> {
                // Destructive Death: Annihilation type, the shockwave rings out from a snowflake.
                snowflake(c, g, r, 12);
                for (int k = 0; k < (c.needle ? 3 : 0); k++) {
                    double rr = r * (0.4D + k * 0.3D);
                    AbilityFxClient.later(Math.max(1, k * 2), () -> ElementVfx.groundRing(c.sink, c.el, g, rr));
                }
                ElementVfx.blast(c.sink, c.el, center.add(0.0D, 0.4D, 0.0D), r, Math.min(32, 10 + (int) (r * 4)));
            }
            case NEEDLE -> {
                compass(c, g, r);
                c.stroke(FlameVfx.line(g, g.add(0.0D, 2.4D, 0.0D), 6), 0.35D, 10, false);
            }
            case LOTUS -> lotus(c, g, r);
            case ICICLE -> fieldSpikes(c, g, c.look, r, 360.0D, 2.4D);
            case STATUE -> statue(c, g, r);
            case WEB -> web(c, g, r);
            case BOLT -> {
                // Sekido (anger): staff lightning slams down from above.
                for (int k = 0; k < 3; k++) {
                    Vec3 at = g.add(Math.cos(k * 2.1D) * r * 0.35D, 0.0D, Math.sin(k * 2.1D) * r * 0.35D);
                    int salt = k + s.index * 3;
                    boolean lead = k == 0;
                    AbilityFxClient.later(Math.max(1, k), () -> c.stroke(ElementVfx.jag(FlameVfx.line(at.add(0.0D, 7.0D, 0.0D),
                            at, 10), 0.6D, salt), 0.45D, 7, lead));
                }
                ElementVfx.blast(c.sink, c.el, g.add(0.0D, 0.4D, 0.0D), r, 14);
                ElementVfx.groundRing(c.sink, c.el, g, r);
            }
            case GUST -> {
                c.stroke(FlameVfx.circle(g.add(0.0D, 0.2D, 0.0D), r * 0.7D, 0.0D, TWO_PI * 1.6D, 1, 3.0D), 0.8D, 12, true);
                c.stroke(FlameVfx.circle(g.add(0.0D, 0.6D, 0.0D), r * 0.45D, Math.PI, TWO_PI * 1.6D, 1, 2.6D), 0.5D, 12, false);
                ElementVfx.bits(c.sink, c.el, g.add(0.0D, 1.5D, 0.0D), 10, r * 0.4D);
            }
            case DRAGON -> woodDragon(c, g);
            case CLAW -> claw(c, FlameVfx.line(center.add(0.0D, 1.4D, 0.0D).subtract(c.look.scale(r * 0.5D)),
                    center.add(0.0D, 0.2D, 0.0D).add(c.look.scale(r * 0.5D)), 10), c.look, r * 0.6D);
            case DOOR -> {
                door(c, g.add(0.0D, Math.max(2.0D, s.d("ht")) + 1.0D, 0.0D), c.look, 1.8D, 1.8D);
                ElementVfx.groundRing(c.sink, c.el, g, r);
            }
            case PILLAR -> {
                pillar(c, g, Math.max(3.0D, s.d("ht") > 0.0D ? s.d("ht") : r + 2.0D), r * 0.6D);
                for (int k = 0; k < 4; k++) {
                    Vec3 at = g.add(Math.cos(k * 1.57D + 0.78D) * r * 0.8D, 0.0D, Math.sin(k * 1.57D + 0.78D) * r * 0.8D);
                    AbilityFxClient.later(k + 1, () -> pillar(c, at, 1.6D + r * 0.4D, 0.4D));
                }
            }
            case LATTICE -> lattice(c, g, r);
            case BLAZE -> {
                blaze(c, center, r);
                if (c.tier >= 2) {
                    AbilityFxClient.later(3, () -> blaze(c, center.add(0.0D, 0.5D, 0.0D), r * 0.7D));
                }
            }
            case TEMARI -> temari(c, center.add(0.0D, 0.6D, 0.0D), r * 0.6D, s.index);
            case ARROW -> {
                for (int k = 0; k < 6; k++) {
                    Vec3 d = BreathGeometry.yaw(c.look, k * 60.0D);
                    chevron(c, g.add(d.scale(r * 0.7D)).add(0.0D, 0.6D, 0.0D), d.scale(-1.0D), 0.6D, 9);
                }
                ElementVfx.blast(c.sink, c.el, g.add(0.0D, 0.6D, 0.0D), r, 12);
            }
            case EYE -> {
                eye(c, g.add(0.0D, 2.4D, 0.0D), c.look, r * 0.5D + 0.6D);
                ElementVfx.groundRing(c.sink, c.el, g, r);
            }
            case TENDRIL -> {
                for (int k = 0; k < 6; k++) {
                    double a = k * TWO_PI / 6.0D + s.index;
                    Vec3 base = g.add(Math.cos(a) * r * 0.8D, 0.0D, Math.sin(a) * r * 0.8D);
                    tendril(c, base, g.add(0.0D, 1.0D + (k % 2) * 0.8D, 0.0D), k);
                }
                ElementVfx.groundRing(c.sink, c.el, g, r);
            }
            default -> {
                ElementVfx.blast(c.sink, c.el, center.add(0.0D, 0.3D, 0.0D), r, Math.min(32, 10 + (int) (r * 4)));
                ElementVfx.groundRing(c.sink, c.el, g, r);
            }
        }
    }

    private static void projectile(Ctx c) {
        Step s = c.step;
        int lanes = Math.max(1, s.i("lanes"));
        double range = s.d("range");
        double speed = s.d("speed");
        double drop = s.d("drop");
        double r = Math.max(0.3D, s.d("r"));
        int ticks = BreathGeometry.laneTicks(range, speed);
        Vec3 start = BreathGeometry.local(c.feet, c.look, s.d("f"), 0.0D, s.d("h"));
        Minecraft mc = Minecraft.getInstance();
        if (c.fx == DRAGON) {
            woodDragonLine(c, start, c.look, range, ticks);
        }
        for (int laneIndex = 0; laneIndex < lanes; laneIndex++) {
            int lane = laneIndex;
            Vec3 dir = BreathGeometry.laneDir(c.look, lane, lanes, s.d("width"), range);
            boolean[] stopped = {false};
            for (int t = 1; t <= ticks; t++) {
                int tick = t;
                AbilityFxClient.later(t, () -> {
                    if (stopped[0] || mc.level == null) {
                        return;
                    }
                    Vec3 head = BreathGeometry.laneAt(start, dir, speed, drop, tick);
                    BlockPos pos = BlockPos.containing(head);
                    if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                        stopped[0] = true;
                        ElementVfx.impact(c.sink, c.el, head);
                        return;
                    }
                    Vec3 tail = BreathGeometry.laneAt(start, dir, speed, drop, Math.max(0.0D, tick - 1.4D));
                    head(c, tail, head, dir, r, tick, lane);
                    if (tick == ticks) {
                        ElementVfx.sparks(c.sink, c.el, head, 4, 0.4D);
                        if (lane == lanes / 2) {
                            impact(c, ground(c, head), 1.0D + r * 1.5D);
                        }
                    }
                });
            }
        }
    }

    /** One tick of a flying shot, in the art's own shape. */
    private static void head(Ctx c, Vec3 tail, Vec3 head, Vec3 dir, double r, int tick, int lane) {
        if (lane == 0 && tick % 3 == 1) SkillLights.spawn(head, PowerColors.of(c.el.art), 6.0F, 1.1F, 10);
        switch (c.fx) {
            case PUNCH -> {
                c.stroke(FlameVfx.line(tail, head, 4), clamp(r * 1.2D, 0.4D, 1.4D), 5, tick == 1);
                if (tick % 2 == 0) {
                    c.stroke(faceRing(head, dir, 0.5D + r * 0.6D, 12), 0.25D, 5, false);
                }
            }
            case ICICLE, LOTUS -> {
                c.stroke(FlameVfx.line(tail, head, 4), clamp(r, 0.35D, 1.0D), 5, tick == 1);
                if (tick % 2 == 0) {
                    ElementVfx.shards(c.sink, c.el, head, 2, 0.2D);
                }
            }
            case SICKLE -> {
                if (tick % 2 == 1) {
                    spinSickle(c, head, dir, 0.8D + r * 0.6D, tick + lane);
                }
            }
            case OBI -> c.stroke(wave(FlameVfx.line(tail, head, 4), BreathGeometry.right(dir), 0.3D, 1.0D, tick),
                    clamp(r * 1.4D, 0.6D, 1.6D), 7, tick == 1);
            case DRAGON -> {
                if (tick % 3 == 0) {
                    ElementVfx.bits(c.sink, c.el, head, 2, 0.4D);
                }
            }
            case LATTICE -> {
                c.stroke(FlameVfx.line(tail, head, 4), 0.4D, 6, tick == 1);
                if (tick % 2 == 0) {
                    door(c, head.subtract(0.0D, 1.0D, 0.0D), dir, 1.0D, 1.6D);
                }
            }
            case PILLAR -> {
                if (tick % 2 == 0) {
                    pillar(c, ground(c, head), 2.0D + r, 0.45D);
                }
            }
            case CLAW -> claw(c, FlameVfx.line(tail, head, 4), dir, r * 0.6D);
            case TEMARI -> {
                c.stroke(FlameVfx.line(tail, head, 4), clamp(r * 0.7D, 0.3D, 0.9D), 5, false);
                temariFlying(c, head, 0.35D + r * 0.4D);
            }
            case ARROW -> {
                c.stroke(FlameVfx.line(tail, head, 4), 0.3D, 6, false);
                if (tick % 2 == 0) {
                    chevron(c, head, dir, 0.45D + r * 0.4D, 6);
                }
            }
            case BLAZE -> {
                c.stroke(FlameVfx.line(tail, head, 4), clamp(r * 1.3D, 0.4D, 1.3D), 6, tick == 1);
                ElementVfx.sparks(c.sink, c.el, head, 2, 0.2D);
            }
            case FEATHER -> feather(c, tail, head, dir, r, tick + lane);
            case SLEEP -> {
                c.stroke(FlameVfx.line(tail, head, 4), clamp(r, 0.35D, 1.0D), 7, tick == 1);
                if (tick % 4 == 0) {
                    zzz(c, head.add(0.0D, 0.4D, 0.0D), dir);
                }
            }
            case EYE, TENDRIL -> {
                c.stroke(ElementVfx.jag(FlameVfx.line(tail, head, 4), 0.25D, tick), clamp(r, 0.35D, 1.0D), 6, tick == 1);
            }
            default -> c.stroke(FlameVfx.line(tail, head, 4), clamp(r * 1.4D, 0.4D, 1.6D), 5, tick == 1);
        }
    }

    private static void zone(Ctx c) {
        Step s = c.step;
        Vec3 center = ground(c, BreathGeometry.local(c.feet, c.look, s.d("f"), 0.0D, 0.0D));
        double r = Math.max(0.8D, s.d("r"));
        int delay = s.i("delay");
        int dur = delay > 0 ? delay : Math.max(1, s.i("dur"));
        int pulses = s.i("pulses");
        int every = pulses > 0 ? Math.max(10, (dur / pulses) / 10 * 10) : 0;
        if (delay > 0) {
            // Delayed blow: a marker ticking on the ground, the art's shape when it goes off.
            for (int t = 0; t < delay; t += 5) {
                int age = t;
                AbilityFxClient.later(Math.max(1, t), () -> ElementVfx.groundRing(c.sink, c.el, center, r * (0.4D + 0.6D * age / delay)));
            }
            AbilityFxClient.later(delay, () -> {
                zoneShape(c, center, r, delay, true);
                impact(c, center, r);
            });
            return;
        }
        zoneShape(c, center, r, 0, true);
        impact(c, center, r);
        for (int t = 5; t < dur; t += 5) {
            int age = t;
            AbilityFxClient.later(t, () -> {
                boolean pulse = every > 0 && age % every == 0 && age / every < pulses;
                if (pulse) {
                    zoneShape(c, center, r, age, false);
                } else if (age % 10 == 0) {
                    ElementVfx.groundRing(c.sink, c.el, center, r);
                }
                ElementVfx.motifs(c.sink, c.el, center.add(0.0D, 0.8D, 0.0D), 1, r * 0.6D);
            });
        }
    }

    /** One pulse of a lasting field. */
    private static void zoneShape(Ctx c, Vec3 g, double r, int age, boolean first) {
        switch (c.fx) {
            case LOTUS -> lotus(c, g, r);
            case FAN -> {
                // Freezing mist: slow rolling layers.
                c.stroke(FlameVfx.circle(g.add(0.0D, 0.4D, 0.0D), r * 0.9D, age * 0.3D, TWO_PI, 1, 0.3D), 0.9D, 12, true);
                c.stroke(FlameVfx.circle(g.add(0.0D, 1.2D, 0.0D), r * 0.6D, -age * 0.3D, TWO_PI, -1, 0.3D), 0.6D, 12, false);
                ElementVfx.shards(c.sink, c.el, g.add(0.0D, 1.0D, 0.0D), 6, r * 0.5D);
            }
            case STATUE -> {
                if (first) {
                    statue(c, g, r);
                } else {
                    fieldSpikes(c, g, c.look, r, 360.0D, 1.8D);
                }
            }
            case WEB -> web(c, g, r);
            case BLAZE -> {
                blaze(c, g.add(0.0D, 0.4D, 0.0D), r * 0.7D);
                ElementVfx.groundRing(c.sink, c.el, g, r);
            }
            case MINE -> mine(c, g, r, 0);
            case ARROW -> {
                for (int k = 0; k < 8; k++) {
                    Vec3 d = BreathGeometry.yaw(c.look, k * 45.0D + age * 3.0D);
                    chevron(c, g.add(d.scale(r * 0.8D)).add(0.0D, 0.7D, 0.0D), BreathGeometry.yaw(d, 90.0D), 0.5D, 8);
                }
                ElementVfx.groundRing(c.sink, c.el, g, r);
            }
            case TENDRIL -> {
                for (int k = 0; k < 5; k++) {
                    double a = k * TWO_PI / 5.0D + age * 0.2D;
                    Vec3 base = g.add(Math.cos(a) * r * 0.7D, 0.0D, Math.sin(a) * r * 0.7D);
                    tendril(c, base, base.add(0.0D, 2.0D, 0.0D).add(g.subtract(base).scale(0.3D)), k + age);
                }
            }
            case SLEEP -> {
                c.stroke(FlameVfx.circle(g.add(0.0D, 0.3D, 0.0D), r * 0.9D, age * 0.2D, TWO_PI, 1, 0.0D), 0.5D, 12, first);
                zzz(c, g.add(0.0D, 1.6D, 0.0D), c.look);
            }
            case LATTICE -> lattice(c, g, r);
            default -> c.stroke(FlameVfx.circle(g.add(0.0D, 0.4D, 0.0D), r * 0.9D, age * 0.3D, TWO_PI, 1, 0.6D),
                    clamp(r * 0.25D, 0.5D, 1.2D), 10, true);
        }
    }

    private static void stance(Ctx c) {
        Vec3 chest = c.feet.add(0.0D, 1.1D, 0.0D);
        int life = Math.max(8, Math.min(20, c.step.i("win")));
        switch (c.fx) {
            case NEEDLE, PUNCH -> {
                // Akaza's guard stance: the compass needle snowflake under his feet.
                compass(c, c.feet, 2.2D);
                c.stroke(FlameVfx.crescent(chest, c.look, 1.0D, 160.0D, 1, 0.2D, -0.2D), 0.4D, life, false);
            }
            case DOME -> dome(c, c.feet, 2.0D, 360.0D, c.look);
            case WEB -> web(c, c.feet, 1.8D);
            case DOOR -> door(c, c.feet.add(c.look.scale(1.0D)), c.look, 1.6D, 2.4D);
            case STATUE -> statue(c, c.feet.add(c.look.scale(1.2D)), 1.4D);
            case DRAGON -> {
                // Aizetsu/Hantengu wood: a lattice of roots in front.
                for (int k = -1; k <= 1; k++) {
                    Vec3 base = c.feet.add(c.look.scale(1.2D)).add(BreathGeometry.right(c.look).scale(k * 0.8D));
                    tendril(c, base, base.add(0.0D, 2.4D, 0.0D), k + 3);
                }
            }
            case EYE -> eye(c, chest.add(c.look.scale(0.9D)), c.look, 0.9D);
            case ARROW -> {
                for (int k = 0; k < 6; k++) {
                    Vec3 d = BreathGeometry.yaw(c.look, k * 60.0D);
                    chevron(c, chest.add(d.scale(1.3D)), BreathGeometry.yaw(d, 90.0D), 0.45D, life);
                }
            }
            case BLAZE -> {
                c.stroke(FlameVfx.circle(c.feet.add(0.0D, 0.2D, 0.0D), 1.3D, 0.0D, TWO_PI * 1.2D, 1, 1.6D), 0.6D, life, true);
                blaze(c, chest, 0.8D);
            }
            default -> c.stroke(FlameVfx.circle(c.feet.add(0.0D, 0.2D, 0.0D), 1.3D, 0.0D, TWO_PI * 1.2D, 1, 1.4D), 0.5D,
                    life, true);
        }
        ElementVfx.motifs(c.sink, c.el, chest, 3, 0.5D);
        if (!c.ult && c.needle) {
            SigilFx.ground(sigilOf(c.el), c.feet, 3.2D, Math.max(0.8F, c.step.i("win") / 20.0F + 0.4F), 0.0D,
                    Math.atan2(c.look.z, c.look.x));
        }
    }

    private static void buff(Ctx c) {
        ElementVfx.groundRing(c.sink, c.el, c.feet, 1.6D);
        switch (c.fx) {
            case NEEDLE -> compass(c, c.feet, 3.0D);
            case FEATHER -> wings(c);
            case DRAGON -> {
                // Zohakuten: the Taiko drums ring the user.
                for (int k = 0; k < 5; k++) {
                    double a = k * TWO_PI / 5.0D;
                    Vec3 at = c.feet.add(Math.cos(a) * 1.8D, 1.6D, Math.sin(a) * 1.8D);
                    c.stroke(faceRing(at, flat(at.subtract(c.feet), c.look), 0.45D, 12), 0.3D, 16, false);
                }
            }
            case BLAZE -> blaze(c, c.feet.add(0.0D, 0.8D, 0.0D), 1.0D);
            case EYE -> eye(c, c.feet.add(0.0D, 2.6D, 0.0D), c.look, 0.8D);
            default -> {
            }
        }
        c.stroke(FlameVfx.circle(c.feet.add(0.0D, 0.1D, 0.0D), 0.9D, 0.0D, TWO_PI * 1.5D, 1, 2.0D), 0.45D, 14, true);
        ElementVfx.motifs(c.sink, c.el, c.feet.add(0.0D, 1.0D, 0.0D), 6, 0.6D);
    }

    // ------------------------------------------------------------------ signature shapes

    /** Akaza's ground snowflake: six spokes with side barbs. */
    private static void snowflake(Ctx c, Vec3 g, double r, int life) {
        // Akaza's Compass Needle: the textured snowflake (SigilFx); a blocky air burst on other forms.
        if (!c.needle) {
            burst(c, g, r, life);
            return;
        }
        SigilFx.ground(Sigil.COMPASS, g, r, life / 20.0F + 0.5F, 0.0D, Math.atan2(c.look.z, c.look.x));
        ElementVfx.motifs(c.sink, c.el, g.add(0.0D, 0.5D, 0.0D), 2, 0.4D);
    }

    /** Compass needle: the snowflake sigil plus one needle pointing at the enemy. */
    private static void compass(Ctx c, Vec3 g, double r) {
        if (c.needle) {
            SigilFx.ground(Sigil.COMPASS, g, r, 0.9F, 0.0D, Math.atan2(c.look.z, c.look.x));
        } else {
            burst(c, g, r, 9);
        }
        Vec3 base = g.add(0.0D, 0.15D, 0.0D);
        c.stroke(FlameVfx.line(base, base.add(c.look.scale(r * 0.9D)), 4), 0.3D, 12, true);
    }

    /**
     * Akaza's air burst (no ground decal): a white-hot cube pop, a star of jagged
     * pressure lines across the ground, shards and sparks thrown up.
     */
    private static void burst(Ctx c, Vec3 g, double r, int life) {
        double rr = clamp(r, 1.2D, 6.0D);
        Vec3 base = g.add(0.0D, 0.2D, 0.0D);
        Vec3 mid = g.add(0.0D, 0.9D, 0.0D);
        ElementVfx.impact(c.sink, c.el, mid);
        int spokes = rr >= 3.0D ? 8 : 6;
        for (int k = 0; k < spokes; k++) {
            int salt = k;
            boolean lng = k % 2 == 0;
            Vec3 d = BreathGeometry.yaw(c.look, k * 360.0D / spokes + 15.0D);
            Vec3 from = base.add(d.scale(0.35D));
            Vec3 to = base.add(d.scale(rr * (lng ? 1.0D : 0.6D))).add(0.0D, lng ? 0.0D : 0.5D, 0.0D);
            AbilityFxClient.later(lng ? 1 : 2, () -> c.stroke(ElementVfx.jag(FlameVfx.line(from, to, 5), 0.12D, salt),
                    lng ? 0.32D : 0.22D, Math.max(6, life), lng));
        }
        ElementVfx.shards(c.sink, c.el, mid, 6 + (int) (rr * 2.0D), rr * 0.35D);
        ElementVfx.sparks(c.sink, c.el, base, 6, rr * 0.4D);
    }

    /** Doma's ice lotus: petals curling up out of a ring. */
    private static void lotus(Ctx c, Vec3 g, double r) {
        int petals = 8;
        for (int k = 0; k < petals; k++) {
            Vec3 d = BreathGeometry.yaw(c.look, k * 360.0D / petals);
            Vec3 root = g.add(d.scale(r * 0.25D)).add(0.0D, 0.1D, 0.0D);
            int age = k % 2;
            AbilityFxClient.later(1 + age, () -> c.stroke(FlameVfx.verticalArc(root, d, r * 0.55D, -80.0D, 70.0D, 0.0D, 10),
                    clamp(r * 0.18D, 0.35D, 1.0D), 14, false));
        }
        ElementVfx.groundRing(c.sink, c.el, g, r * 0.6D);
        ElementVfx.shards(c.sink, c.el, g.add(0.0D, 1.0D, 0.0D), 8, r * 0.4D);
    }

    /** Ice spikes standing up across a field (cone / full circle). */
    private static void fieldSpikes(Ctx c, Vec3 g, Vec3 dir, double r, double ang, double height) {
        int n = Math.min(14, 4 + (int) (r * 1.6D));
        for (int k = 0; k < n; k++) {
            double u = (k * 0.618D) % 1.0D;
            double yaw = ang >= 359.0D ? u * 360.0D : -ang * 0.5D + ang * u;
            double dist = r * (0.3D + 0.7D * ((k * 0.381D) % 1.0D));
            Vec3 base = g.add(BreathGeometry.yaw(dir, yaw).scale(dist));
            double h = height * (0.6D + 0.6D * ((k * 0.73D) % 1.0D));
            Vec3 tip = base.add(BreathGeometry.yaw(dir, yaw).scale(0.3D)).add(0.0D, h, 0.0D);
            AbilityFxClient.later(1 + k / 3, () -> c.stroke(FlameVfx.line(base, tip, 4), 0.32D, 12, false));
        }
        ElementVfx.shards(c.sink, c.el, g.add(dir.scale(r * 0.5D)).add(0.0D, 0.8D, 0.0D), 8, r * 0.4D);
    }

    /** Doma's ice Bodhisattva: a tall frozen figure, wide arms closing in. */
    private static void statue(Ctx c, Vec3 g, double r) {
        double h = 3.0D + r * 0.6D;
        c.stroke(FlameVfx.circle(g.add(0.0D, 0.1D, 0.0D), r * 0.45D, 0.0D, TWO_PI * 2.5D, 1, h), clamp(r * 0.2D, 0.6D, 1.4D), 18, true);
        Vec3 chest = g.add(0.0D, h * 0.75D, 0.0D);
        for (int side = -1; side <= 1; side += 2) {
            c.stroke(FlameVfx.crescent(chest, c.look, r * 0.9D, 150.0D, side, 0.5D, -0.8D), clamp(r * 0.2D, 0.6D, 1.2D), 16, false);
        }
        c.stroke(faceRing(g.add(0.0D, h + 0.6D, 0.0D), c.look, 0.9D, 14), 0.35D, 18, false);
        ElementVfx.groundRing(c.sink, c.el, g, r);
        ElementVfx.shards(c.sink, c.el, chest, 10, r * 0.4D);
    }

    /** Gyutaro's sickle: a hooked blade spinning in place. */
    private static void spinSickle(Ctx c, Vec3 at, Vec3 dir, double r, int phase) {
        Vec3 right = BreathGeometry.right(dir);
        List<Vec3> pts = new ArrayList<>();
        double start = phase * 1.3D;
        for (int i = 0; i <= 10; i++) {
            double a = start + i / 10.0D * Math.PI * 1.2D;
            double rr = r * (0.6D + 0.4D * i / 10.0D);
            pts.add(at.add(right.scale(Math.cos(a) * rr)).add(UP.scale(Math.sin(a) * rr * 0.55D)));
        }
        c.stroke(pts, 0.45D, 6, true);
    }

    /** Gyutaro's flying blood dome: tilted rings of sickles around. */
    private static void dome(Ctx c, Vec3 g, double r, double ang, Vec3 dir) {
        for (int k = 0; k < 3; k++) {
            double h = 0.3D + k * 0.8D;
            double rr = r * (0.95D - k * 0.2D);
            int age = k;
            AbilityFxClient.later(Math.max(1, age), () -> {
                if (ang >= 359.0D) {
                    c.stroke(FlameVfx.circle(g.add(0.0D, h, 0.0D), rr, age * 1.1D, TWO_PI * 1.05D, age % 2 == 0 ? 1 : -1, 0.3D),
                            clamp(r * 0.2D, 0.5D, 1.4D), 12, age == 0);
                } else {
                    c.stroke(FlameVfx.crescent(g.add(0.0D, h, 0.0D), dir, rr, ang, age % 2 == 0 ? 1 : -1, 0.2D, -0.2D),
                            clamp(r * 0.2D, 0.5D, 1.4D), 12, age == 0);
                }
            });
        }
        ElementVfx.groundRing(c.sink, c.el, g, r);
    }

    /** Daki's sash web: spokes and rings. */
    private static void web(Ctx c, Vec3 g, double r) {
        Vec3 base = g.add(0.0D, 0.7D, 0.0D);
        for (int k = 0; k < 6; k++) {
            Vec3 d = BreathGeometry.yaw(c.look, k * 60.0D);
            c.stroke(wave(FlameVfx.line(base, base.add(d.scale(r)), 8), BreathGeometry.right(d), 0.2D, 1.0D, k), 0.6D, 14, k == 0);
        }
        c.stroke(FlameVfx.circle(base, r * 0.5D, 0.0D, TWO_PI, 1, 0.0D), 0.3D, 14, false);
        c.stroke(FlameVfx.circle(base, r * 0.9D, 0.3D, TWO_PI, -1, 0.0D), 0.3D, 14, false);
    }

    /** Urogi/Karaku/Sekido's sonic scream: rings marching out. */
    private static void scream(Ctx c, Vec3 center, Vec3 dir, double r) {
        for (int k = 0; k < 5; k++) {
            double d = 0.8D + k * r / 5.0D;
            double rr = 0.6D + k * 0.45D;
            AbilityFxClient.later(Math.max(1, k), () -> c.stroke(faceRing(center.add(dir.scale(d)), dir, rr, 16), 0.35D, 7, false));
        }
    }

    /** Hantengu's Urami: the wood dragons of Zohakuten, toward the focus. */
    private static void woodDragon(Ctx c, Vec3 g) {
        Vec3 from = c.feet.add(0.0D, 1.0D, 0.0D).subtract(c.look.scale(1.0D));
        Vec3 to = c.focus != null && c.focus.isAlive() ? c.focus.position().add(0.0D, 1.0D, 0.0D) : g.add(0.0D, 1.0D, 0.0D);
        dragonTo(c, from, to, 0);
        if (c.tier >= 3) {
            Vec3 right = BreathGeometry.right(c.look);
            dragonTo(c, from.add(right.scale(2.0D)).add(0.0D, 1.5D, 0.0D), to, 1);
            dragonTo(c, from.add(right.scale(-2.0D)).add(0.0D, 1.5D, 0.0D), to, 2);
        }
        ElementVfx.groundRing(c.sink, c.el, g, 2.0D);
    }

    private static void woodDragonLine(Ctx c, Vec3 start, Vec3 dir, double range, int ticks) {
        dragonTo(c, start, start.add(dir.scale(range)), 0);
    }

    private static void dragonTo(Ctx c, Vec3 from, Vec3 to, int salt) {
        Vec3 right = BreathGeometry.right(flat(to.subtract(from), c.look));
        double len = from.distanceTo(to) + 2.0D;
        Vec3 dir = to.subtract(from).normalize();
        double scale = c.tier >= 3 ? 1.6D : 1.0D;
        double life = c.tier >= 3 ? 18.0D : 13.0D;
        DragonHeadFx.spawnElement(c.el, DragonHeadFx.KIND_DRAGON, t -> {
            double u = Math.min(1.0D, t / (life - 5.0D));
            return from.add(dir.scale(len * u)).add(right.scale(Math.sin(u * Math.PI * 2.0D + salt) * 1.2D))
                    .add(0.0D, Math.sin(u * Math.PI) * 1.0D, 0.0D);
        }, scale, life, life - 5.0D, c.seed() + salt, scale);
    }

    /** Nakime's sliding door: a frame with a lattice. */
    private static void door(Ctx c, Vec3 g, Vec3 dir, double w, double h) {
        Vec3 right = BreathGeometry.right(dir).scale(w * 0.5D);
        Vec3 bl = g.subtract(right);
        Vec3 br = g.add(right);
        Vec3 tl = bl.add(0.0D, h, 0.0D);
        Vec3 tr = br.add(0.0D, h, 0.0D);
        List<Vec3> frame = new ArrayList<>();
        frame.addAll(FlameVfx.line(bl, tl, 4));
        frame.addAll(FlameVfx.line(tl, tr, 4));
        frame.addAll(FlameVfx.line(tr, br, 4));
        c.stroke(frame, 0.3D, 14, false);
        c.stroke(FlameVfx.line(g, g.add(0.0D, h, 0.0D), 4), 0.15D, 14, false);
        c.stroke(FlameVfx.line(bl.add(0.0D, h * 0.5D, 0.0D), br.add(0.0D, h * 0.5D, 0.0D), 4), 0.15D, 14, false);
        ElementVfx.motifs(c.sink, c.el, g.add(0.0D, h * 0.5D, 0.0D), 1, 0.3D);
    }

    /** A wooden pillar punching up from the floor. */
    private static void pillar(Ctx c, Vec3 g, double h, double w) {
        // Never raise a pillar on top of the camera: it would wall off the whole view.
        Vec3 cam = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (Math.hypot(cam.x - g.x, cam.z - g.z) < 3.5D) {
            return;
        }
        c.stroke(FlameVfx.line(g.subtract(0.0D, 0.3D, 0.0D), g.add(0.0D, h, 0.0D), 6), clamp(w * 1.6D, 0.5D, 1.6D), 12, true);
        ElementVfx.bits(c.sink, c.el, g.add(0.0D, 0.2D, 0.0D), 4, w);
    }

    /** Nakime's floor of tatami lines folding up. */
    private static void lattice(Ctx c, Vec3 g, double r) {
        Vec3 f = c.look;
        Vec3 right = BreathGeometry.right(f);
        for (int k = -2; k <= 2; k++) {
            double off = k * r * 0.4D;
            int age = Math.abs(k);
            Vec3 a1 = g.add(right.scale(off)).add(f.scale(-r)).add(0.0D, 0.1D, 0.0D);
            Vec3 b1 = g.add(right.scale(off)).add(f.scale(r)).add(0.0D, 0.1D, 0.0D);
            Vec3 a2 = g.add(f.scale(off)).add(right.scale(-r)).add(0.0D, 0.1D, 0.0D);
            Vec3 b2 = g.add(f.scale(off)).add(right.scale(r)).add(0.0D, 0.1D, 0.0D);
            AbilityFxClient.later(Math.max(1, age), () -> {
                c.stroke(FlameVfx.line(a1, b1, 8), 0.25D, 12, false);
                c.stroke(FlameVfx.line(a2, b2, 8), 0.25D, 12, false);
            });
        }
        for (int k = 0; k < 4; k++) {
            Vec3 d = BreathGeometry.yaw(f, 45.0D + k * 90.0D);
            Vec3 at = g.add(d.scale(r * 0.9D));
            AbilityFxClient.later(3, () -> pillar(c, at, 2.4D, 0.4D));
        }
    }

    /** Exploding blood: a pink-flame burst with rising tongues. */
    private static void blaze(Ctx c, Vec3 at, double r) {
        SkillLights.spawn(at, PowerColors.of(c.el.art), (float) Math.max(8.0D, r * 3.0D), 1.6F, 22);
        ElementVfx.blast(c.sink, c.el, at, Math.max(0.8D, r), Math.min(28, 10 + (int) (r * 5)));
        for (int k = 0; k < 4; k++) {
            double a = k * TWO_PI / 4.0D + at.x;
            Vec3 base = at.add(Math.cos(a) * r * 0.5D, -0.2D, Math.sin(a) * r * 0.5D);
            c.stroke(ElementVfx.jag(FlameVfx.line(base, base.add(0.0D, 1.2D + r * 0.6D, 0.0D), 5), 0.2D, k), 0.4D, 9, false);
        }
        ElementVfx.sparks(c.sink, c.el, at, 6, r * 0.5D);
    }

    /** Ground mine: a ticking ring, then the burst. */
    private static void mine(Ctx c, Vec3 g, double r, int wait) {
        ElementVfx.groundRing(c.sink, c.el, g, Math.max(0.6D, r * 0.5D));
        AbilityFxClient.later(Math.max(1, wait + 3), () -> blaze(c, g.add(0.0D, 0.4D, 0.0D), Math.max(0.8D, r)));
    }

    /** Three parallel claw rakes along a line. */
    private static void claw(Ctx c, List<Vec3> path, Vec3 dir, double r) {
        Vec3 right = BreathGeometry.right(dir);
        for (int k = -1; k <= 1; k++) {
            Vec3 off = right.scale(k * (0.35D + r * 0.15D)).add(0.0D, k * 0.12D, 0.0D);
            c.stroke(shift(path, off), clamp(r * 0.5D, 0.3D, 0.9D), 10, k == 0);
        }
    }

    /** Susamaru's temari: a real patterned ball (MatFx.ball) that pops in, spins and breaks. */
    private static void temari(Ctx c, Vec3 at, double r, int phase) {
        MatFx.ball(c.el, at, clamp(r * 0.7D, 0.35D, 1.3D), 12, 2);
    }

    /** A temari in flight: redrawn every tick for a few ticks, so it reads as one moving ball. */
    private static void temariFlying(Ctx c, Vec3 at, double r) {
        MatFx.ball(c.el, at, clamp(r * 0.7D, 0.3D, 1.0D), 2, 1);
    }

    /** Yahaba's vector arrows marching along a line. */
    private static void arrows(Ctx c, Vec3 a, Vec3 b, Vec3 dir, double r) {
        c.stroke(FlameVfx.line(a, b, 10), 0.3D, 9, false);
        int n = Math.max(2, (int) (a.distanceTo(b) / 1.8D));
        for (int k = 1; k <= n; k++) {
            Vec3 at = a.add(b.subtract(a).scale(k / (double) n));
            AbilityFxClient.later(k, () -> chevron(c, at, dir, 0.5D + r * 0.3D, 8));
        }
    }

    private static void chevron(Ctx c, Vec3 at, Vec3 dir, double size, int life) {
        Vec3 back = dir.scale(-size);
        Vec3 right = BreathGeometry.right(flat(dir, c.look)).scale(size * 0.7D);
        List<Vec3> pts = new ArrayList<>();
        pts.addAll(FlameVfx.line(at.add(back).add(right), at, 3));
        pts.addAll(FlameVfx.line(at, at.add(back).subtract(right), 3));
        c.stroke(pts, 0.3D, life, false);
    }

    /** Enmu's eye: an almond with a pupil, facing the way it looks. */
    private static void eye(Ctx c, Vec3 at, Vec3 dir, double r) {
        Vec3 right = BreathGeometry.right(dir).scale(r);
        List<Vec3> top = new ArrayList<>();
        List<Vec3> bottom = new ArrayList<>();
        for (int i = 0; i <= 10; i++) {
            double u = i / 10.0D;
            double s = -1.0D + 2.0D * u;
            double h = Math.sin(u * Math.PI) * r * 0.45D;
            top.add(at.add(right.scale(s)).add(0.0D, h, 0.0D));
            bottom.add(at.add(right.scale(s)).add(0.0D, -h, 0.0D));
        }
        c.stroke(top, 0.25D, 14, false);
        c.stroke(bottom, 0.25D, 14, false);
        c.stroke(faceRing(at.add(dir.scale(0.05D)), dir, r * 0.28D, 10), 0.3D, 14, true);
        ElementVfx.motifs(c.sink, c.el, at, 1, 0.1D);
    }

    /** Fleshy tendrils (Enmu's train flesh, Doma-style vines): writhing jagged curves. */
    private static void tendrils(Ctx c, Vec3 a, Vec3 b, double r) {
        Vec3 dir = flat(b.subtract(a), c.look);
        Vec3 right = BreathGeometry.right(dir);
        for (int k = -1; k <= 1; k++) {
            Vec3 from = ground(c, a).add(right.scale(k * 0.8D));
            Vec3 to = b.add(right.scale(k * 0.4D));
            int salt = k + 5;
            AbilityFxClient.later(Math.abs(k) + 1, () -> tendril(c, from, to, salt));
        }
        ElementVfx.sparks(c.sink, c.el, b, 4, r * 0.4D);
    }

    private static void tendril(Ctx c, Vec3 from, Vec3 to, int salt) {
        List<Vec3> curve = BreathGeometry.curve(from, to, 1.2D * (salt % 2 == 0 ? 1 : -1), 10);
        c.stroke(ElementVfx.jag(curve, 0.25D, salt), 0.5D, 12, true);
    }

    /** Sleep runes: a stack of three small Z glyphs drifting up. */
    private static void zzz(Ctx c, Vec3 at, Vec3 dir) {
        Vec3 right = BreathGeometry.right(dir);
        for (int k = 0; k < 3; k++) {
            double s = 0.25D + k * 0.12D;
            Vec3 o = at.add(right.scale(k * 0.35D)).add(0.0D, k * 0.55D, 0.0D);
            List<Vec3> z = new ArrayList<>();
            z.add(o.add(right.scale(-s)).add(0.0D, s, 0.0D));
            z.add(o.add(right.scale(s)).add(0.0D, s, 0.0D));
            z.add(o.add(right.scale(-s)).add(0.0D, -s, 0.0D));
            z.add(o.add(right.scale(s)).add(0.0D, -s, 0.0D));
            int age = k * 2;
            AbilityFxClient.later(Math.max(1, age), () -> c.stroke(z, 0.18D, 12, false));
        }
    }

    // ------------------------------------------------------------------ sigils (SigilFx)

    private static Step firstTier3(Spec spec) {
        for (Step st : spec.steps()) {
            if (st.i("tier") >= 3) {
                return st;
            }
        }
        return null;
    }

    private static Step firstAction(Spec spec) {
        for (Step st : spec.steps()) {
            if (st.kind != BreathData.MOVE) {
                return st;
            }
        }
        return null;
    }

    static Sigil sigilOf(BreathElement el) {
        return switch (el.art) {
            case "compass" -> Sigil.COMPASS;
            case "cryo" -> Sigil.CRYO;
            case "sickle" -> Sigil.SICKLE;
            case "obi" -> Sigil.OBI;
            case "emotion" -> Sigil.EMOTION;
            case "spatial" -> Sigil.SPATIAL;
            case "bloodfire" -> Sigil.BLOODFIRE;
            case "vector" -> Sigil.VECTOR;
            default -> Sigil.DREAM;
        };
    }

    /** The big textured mark a hit leaves, by the step's signature (ground at {@code g}, radius {@code r}). */
    private static void impact(Ctx c, Vec3 g, double r) {
        SkillLights.spawn(g.add(0.0D, 1.0D, 0.0D), PowerColors.of(c.el.art), c.tier >= 2 ? 9.0F : 7.0F, 1.4F, 18);
        double yaw = Math.atan2(c.look.z, c.look.x);
        float life = c.tier >= 2 ? 1.1F : 0.7F;
        double rr = Math.min(12.0D, Math.max(1.4D, r) * (c.tier >= 2 ? 1.3D : 1.1D));
        // Contact: one short white star on the hit point, bigger for heavy tiers.
        MatFx.flash(c.el, g.add(0.0D, 1.0D, 0.0D), clamp(rr * 0.45D, 1.0D, 3.6D), c.tier >= 2 ? 4 : 3);
        switch (c.fx) {
            case PUNCH, KICK -> {
                if (c.el != BreathElement.COMPASS) {
                    SigilFx.ground(Sigil.BLOODFIRE, g, rr, life, 3.0D, yaw);
                } else if (c.tier >= 2 && c.needle) {
                    SigilFx.ground(Sigil.COMPASS, g, rr * 1.4D, life + 0.4F, 0.0D, yaw);
                } else {
                    burst(c, g, rr, (int) (life * 20.0F));
                }
            }
            case RING, NEEDLE -> {
                if (c.tier < 3 && c.needle) {
                    SigilFx.ground(Sigil.COMPASS, g, rr, life + 0.5F, 0.0D, yaw);
                } else {
                    burst(c, g, rr, (int) (life * 20.0F));
                }
            }
            case LOTUS -> {
                SigilFx.ground(Sigil.CRYO_LOTUS, g, rr, life + 0.8F, 0.4D, yaw);
                for (int k = 0; k < 3; k++) {
                    Vec3 at = g.add(BreathGeometry.yaw(c.look, k * 120.0D + 60.0D).scale(rr * 0.8D));
                    SigilFx.ground(Sigil.CRYO_LOTUS, at, rr * 0.45D, life + 0.6F, -0.6D, yaw + k);
                }
            }
            case ICICLE, FAN -> SigilFx.ground(Sigil.CRYO, g, rr, life + 0.4F, 0.3D, yaw);
            case STATUE -> {
                SigilFx.ground(Sigil.CRYO, g, rr * 1.2D, 2.2F, 0.2D, yaw);
                SigilFx.stand(Sigil.CRYO_STATUE, g.add(c.look.scale(-0.5D)), c.look.scale(-1.0D), c.tier >= 3 ? 11.0D : 5.5D,
                        2.4F, 0.0D);
            }
            case SICKLE, DOME -> {
                if (!(c.el == BreathElement.SICKLE && c.slot == 1)) {
                    SigilFx.ground(Sigil.SICKLE, g, rr, life, 9.0D * c.step.side, yaw);
                }
            }
            case OBI, WEB -> SigilFx.ground(Sigil.OBI, g, rr, life + 0.3F, 1.2D, yaw);
            case BOLT, GUST, SPEAR, SCREAM, DRAGON -> SigilFx.ground(Sigil.EMOTION, g, rr, life + 0.3F, 0.8D, yaw);
            case DOOR -> {
                SigilFx.stand(Sigil.SPATIAL_DOOR, g.add(c.look.scale(-0.6D)), c.look.scale(-1.0D), 3.4D, 1.4F, 0.0D);
                SigilFx.ground(Sigil.SPATIAL, g, rr, life, 0.0D, yaw);
            }
            case PILLAR, LATTICE -> SigilFx.ground(Sigil.SPATIAL, g, rr, life + 0.3F, 0.0D, yaw);
            case CLAW, BLAZE, MINE -> {
                if (c.el != BreathElement.SICKLE) {     // Nezuko's pink blood flower only, not Gyutaro's claw slam
                    SigilFx.ground(Sigil.BLOODFIRE, g, rr, life, 2.0D, yaw);
                }
            }
            case TEMARI -> SigilFx.ground(Sigil.VECTOR, g, rr, life, 4.0D, yaw);
            case ARROW -> {
                SigilFx.ground(Sigil.VECTOR, g, rr, life, 0.0D, yaw);
                if (c.tier >= 2) {
                    for (int k = 0; k < 4; k++) {
                        Vec3 at = g.add(BreathGeometry.yaw(c.look, k * 90.0D + 45.0D).scale(rr * 0.7D));
                        SigilFx.stand(Sigil.VECTOR_ARROW, at, BreathGeometry.yaw(c.look, k * 90.0D), 3.0D, 0.9F, 4.0D);
                    }
                }
            }
            case EYE -> {
                SigilFx.ground(Sigil.DREAM, g, rr, life + 0.4F, 0.8D, yaw);
                SigilFx.stand(Sigil.DREAM_EYE, g.add(0.0D, 2.2D, 0.0D), c.look.scale(-1.0D), 2.4D, 1.2F, 0.0D);
            }
            case TENDRIL, SLEEP -> SigilFx.ground(Sigil.DREAM, g, rr, life + 0.4F, -1.0D, yaw);
            case BLADEFLY, CAGE, FEATHER, BLOOM, COMET, THUNDERBEAST, ROOTS, XREAP, VENOM, FLURRY, FROSTBEAM, SHATTER,
                 RUPTURE, HELLPILLAR, AMBUSH, WALLS, PHANTOM, DEVOUR -> {
                // Reworked forms draw their own hit (no ground decal).
            }
            default -> SigilFx.ground(sigilOf(c.el), g, rr, life, 1.0D, yaw);
        }
    }

    /** Ultimate finisher: a huge sigil and the art's set piece towering over the target. */
    private static void ultimate(Ctx c, Vec3 at) {
        Vec3 g = new Vec3(at.x, c.feet.y, at.z);
        SkillLights.spawn(g.add(0.0D, 1.5D, 0.0D), PowerColors.of(c.el.art), 14.0F, 2.0F, 40);
        Vec3 back = c.look.scale(-1.0D);
        double yaw = Math.atan2(c.look.z, c.look.x);
        if (c.el != BreathElement.COMPASS) {
            SigilFx.ground(sigilOf(c.el), g, 10.0D, 3.0F, 0.4D, yaw);
        }
        switch (c.el.art) {
            case "compass" -> {
                // Technique Development: Compass Needle. One huge snowflake opens under Akaza
                // and stays for the whole ult; snow falls on it; shockwaves bloom on the points.
                Vec3 home = c.feet;
                SigilFx.ground(Sigil.COMPASS, home, 11.0D, 4.0F, 0.0D, yaw);
                burst(c, home, 4.0D, 14);
                for (int k = 0; k < 12; k++) {
                    Vec3 p = home.add(BreathGeometry.yaw(c.look, k * 30.0D).scale(8.6D));
                    int age = 4 + k;
                    AbilityFxClient.later(age, () -> {
                        ElementVfx.impact(c.sink, c.el, p.add(0.0D, 0.6D, 0.0D));
                        c.stroke(FlameVfx.line(p.add(0.0D, 0.1D, 0.0D), p.add(0.0D, 2.2D, 0.0D), 5), 0.3D, 8, true);
                    });
                }
                snowfall(c, home, 11.0D, 70);
            }
            case "cryo" -> SigilFx.stand(Sigil.CRYO_STATUE, g.add(c.look.scale(3.0D)), back, 14.0D, 3.0F, 0.0D);
            case "sickle" -> SigilFx.ground(Sigil.SICKLE, g.add(0.0D, 1.2D, 0.0D), 7.0D, 1.8F, -10.0D, yaw);
            case "obi" -> SigilFx.ground(Sigil.OBI, g.add(0.0D, 0.8D, 0.0D), 7.0D, 2.2F, -1.5D, yaw);
            case "emotion" -> SigilFx.ground(Sigil.EMOTION, g.add(0.0D, 1.0D, 0.0D), 6.0D, 2.4F, 1.5D, yaw);
            case "spatial" -> {
                // Four smaller doors on the diagonals, none straight in front of or behind the camera.
                for (int k = 0; k < 4; k++) {
                    Vec3 d = BreathGeometry.yaw(c.look, k * 90.0D + 45.0D);
                    SigilFx.stand(Sigil.SPATIAL_DOOR, g.add(d.scale(7.0D)), d.scale(-1.0D), 3.4D, 2.4F, 0.0D);
                }
            }
            case "bloodfire" -> SigilFx.ground(Sigil.BLOODFIRE, g.add(0.0D, 0.6D, 0.0D), 7.0D, 1.8F, 2.5D, yaw);
            case "vector" -> {
                for (int k = 0; k < 8; k++) {
                    Vec3 d = BreathGeometry.yaw(c.look, k * 45.0D);
                    SigilFx.stand(Sigil.VECTOR_ARROW, g.add(d.scale(6.0D)), BreathGeometry.yaw(d, 90.0D), 5.0D, 1.6F, 5.0D);
                }
            }
            default -> SigilFx.stand(Sigil.DREAM_EYE, g.add(0.0D, 5.0D, 0.0D).add(c.look.scale(4.0D)), back, 7.0D, 3.0F, 0.0D);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Big soft snowflakes drifting down over the area (Akaza's ult, the ref scene). */
    private static void snowfall(Ctx c, Vec3 g, double r, int ticks) {
        java.util.Random rnd = new java.util.Random(c.seed());
        for (int t = 0; t < ticks; t += 2) {
            double[] xs = new double[10];
            double[] zs = new double[10];
            for (int k = 0; k < xs.length; k++) {
                double a = rnd.nextDouble() * TWO_PI;
                double d = Math.sqrt(rnd.nextDouble()) * r;
                xs[k] = g.x + Math.cos(a) * d;
                zs[k] = g.z + Math.sin(a) * d;
            }
            AbilityFxClient.later(Math.max(1, t), () -> {
                for (int k = 0; k < xs.length; k++) {
                    c.sink.particles(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, xs[k], g.y + 5.0D + (k % 3),
                            zs[k], 0, 0.02D, -1.0D, 0.01D, 0.12D);
                }
            });
        }
    }

    /** Ring in the plane facing {@code dir} (a shockwave seen head on). */
    private static List<Vec3> faceRing(Vec3 center, Vec3 dir, double r, int samples) {
        Vec3 right = BreathGeometry.right(flat(dir, new Vec3(0.0D, 0.0D, 1.0D)));
        List<Vec3> pts = new ArrayList<>();
        for (int i = 0; i <= samples; i++) {
            double a = i * TWO_PI / samples;
            pts.add(center.add(right.scale(Math.cos(a) * r)).add(UP.scale(Math.sin(a) * r)));
        }
        return pts;
    }

    /** A path that sways side to side (a sash in the air). */
    private static List<Vec3> wave(List<Vec3> path, Vec3 side, double amp, double turns, int salt) {
        List<Vec3> out = new ArrayList<>(path.size());
        int n = Math.max(1, path.size() - 1);
        for (int i = 0; i < path.size(); i++) {
            double u = i / (double) n;
            double w = Math.sin(u * Math.PI * 2.0D * turns + salt) * amp * Math.sin(u * Math.PI);
            out.add(path.get(i).add(side.scale(w)).add(0.0D, w * 0.3D, 0.0D));
        }
        return out;
    }

    private static Vec3 ground(Ctx c, Vec3 p) {
        return new Vec3(p.x, c.feet.y, p.z);
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static Vec3 flat(Vec3 v, Vec3 fallback) {
        Vec3 f = new Vec3(v.x, 0.0D, v.z);
        return f.lengthSqr() < 1.0E-4D ? fallback : f.normalize();
    }

    private static List<Vec3> shift(List<Vec3> path, Vec3 off) {
        List<Vec3> out = new ArrayList<>(path.size());
        for (Vec3 p : path) {
            out.add(p.add(off));
        }
        return out;
    }

    // ------------------------------------------------------------------ rework round (2026-12-04)

    /**
     * Gyutaro, Flying Blood Sickles: one big crescent sickle that actually flies the path,
     * spinning flat like a buzz-saw, a thin blood thread trailing it, drops flung off the teeth.
     */
    private static void bladeFly(Ctx c, List<Vec3> path, double r) {
        int steps = 7;
        double size = clamp(0.9D + r * 0.45D, 1.0D, 2.2D);
        for (int i = 0; i <= steps; i++) {
            int k = i;
            AbilityFxClient.later(Math.max(1, k), () -> {
                int idx = Math.min(path.size() - 1, k * (path.size() - 1) / steps);
                Vec3 at = path.get(idx);
                Vec3 ahead = path.get(Math.min(path.size() - 1, idx + 1));
                Vec3 dir = flat(ahead.subtract(at), c.look);
                crescentBlade(c, at, dir, size, k * 1.9D);
                c.stroke(path.subList(Math.max(0, idx - 4), idx + 1), 0.12D, 5, false);
                if (k % 2 == 0) {
                    ElementVfx.bits(c.sink, c.el, at, 3, 0.4D);
                }
            });
        }
    }

    /** A blood sickle blade seen flat: a toothed crescent spun {@code spin} radians about the vertical. */
    private static void crescentBlade(Ctx c, Vec3 at, Vec3 dir, double size, double spin) {
        Vec3 right = BreathGeometry.right(dir);
        List<Vec3> edge = new ArrayList<>();
        List<Vec3> back = new ArrayList<>();
        for (int j = 0; j <= 12; j++) {
            double u = j / 12.0D;
            double a = spin + u * Math.toRadians(230.0D);
            double rr = size * (0.62D + 0.38D * Math.sin(u * Math.PI));
            Vec3 d = right.scale(Math.cos(a)).add(dir.scale(Math.sin(a)));
            edge.add(at.add(d.scale(rr)).add(0.0D, Math.sin(a) * size * 0.18D, 0.0D));
            back.add(at.add(d.scale(rr * 0.72D)).add(0.0D, Math.sin(a) * size * 0.18D, 0.0D));
        }
        c.stroke(edge, 0.42D, 3, true);
        c.stroke(back, 0.22D, 3, false);
        // Teeth on the back of the blade.
        for (int j = 2; j <= 10; j += 4) {
            Vec3 p = back.get(j);
            c.stroke(FlameVfx.line(p, at.add(p.subtract(at).scale(0.45D)), 3), 0.16D, 3, false);
        }
    }

    /**
     * Gyutaro, Blood Sickle Cage: a blood pool spreads under the foe, eight hooked sickle
     * blades burst up round it, then they all snap shut through the middle.
     */
    private static void cage(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 1.6D, 5.0D);
        if (!c.step.hits()) {
            // The pool: dark blood spreading in a ring, drops seeping.
            for (int k = 0; k < 3; k++) {
                double ring = rr * (0.35D + k * 0.3D);
                AbilityFxClient.later(1 + k, () -> c.stroke(FlameVfx.circle(g.add(0.0D, 0.08D, 0.0D), ring, 0.0D, TWO_PI, 1,
                        0.0D), 0.3D, 14, false));
            }
            ElementVfx.bits(c.sink, c.el, g.add(0.0D, 0.2D, 0.0D), 14, rr * 0.5D);
            return;
        }
        boolean shut = c.tier >= 2;
        for (int k = 0; k < 8; k++) {
            Vec3 d = BreathGeometry.yaw(c.look, k * 45.0D + 22.5D);
            Vec3 base = g.add(d.scale(rr)).add(0.0D, 0.05D, 0.0D);
            List<Vec3> blade = new ArrayList<>();
            for (int j = 0; j <= 8; j++) {
                double u = j / 8.0D;
                double h = 3.0D * Math.sin(u * Math.PI * 0.6D);
                double in = shut ? rr * u * 0.95D : rr * u * u * 0.45D;
                blade.add(base.add(d.scale(-in)).add(0.0D, h, 0.0D));
            }
            int age = shut ? 1 : 1 + (k % 4);
            AbilityFxClient.later(age, () -> {
                c.stroke(ElementVfx.jag(blade, 0.08D, age), shut ? 0.5D : 0.42D, 9, true);
                ElementVfx.shards(c.sink, c.el, base.add(0.0D, 0.4D, 0.0D), 3, 0.3D);
            });
        }
        if (shut) {
            ElementVfx.blast(c.sink, c.el, g.add(0.0D, 1.3D, 0.0D), rr * 0.6D, 26);
            for (int k = 0; k < 2; k++) {
                Vec3 d = BreathGeometry.yaw(c.look, 45.0D + k * 90.0D);
                c.stroke(FlameVfx.line(g.add(d.scale(-rr * 0.8D)).add(0.0D, 2.2D, 0.0D),
                        g.add(d.scale(rr * 0.8D)).add(0.0D, 0.4D, 0.0D), 6), 0.55D, 10, true);
            }
        }
    }

    /** Urogi's wings: two great feathered wings open behind the shoulders and beat once. */
    private static void wings(Ctx c) {
        Vec3 back = c.feet.add(c.look.scale(-0.35D)).add(0.0D, 1.5D, 0.0D);
        Vec3 right = BreathGeometry.right(c.look);
        for (int beat = 0; beat < 3; beat++) {
            int b = beat;
            AbilityFxClient.later(1 + b * 3, () -> {
                double spread = 0.35D + 0.3D * b;
                for (int side = -1; side <= 1; side += 2) {
                    Vec3 root = back.add(right.scale(side * 0.35D));
                    for (int f = 0; f < 6; f++) {
                        double a = Math.toRadians(-20.0D + f * 22.0D);
                        double len = 2.6D - f * 0.25D;
                        Vec3 out = right.scale(side * Math.cos(a) * len).add(UP.scale(Math.sin(a) * len * (0.6D + spread)))
                                .add(c.look.scale(-0.6D - spread * 0.6D));
                        c.stroke(FlameVfx.line(root, root.add(out), 5), 0.34D - f * 0.03D, 7, f == 0);
                    }
                }
            });
        }
    }

    /** One tick of a feather blade in flight: spine, barbs, a glint. */
    private static void feather(Ctx c, Vec3 tail, Vec3 head, Vec3 dir, double r, int salt) {
        Vec3 right = BreathGeometry.right(dir);
        Vec3 back = head.subtract(dir.scale(1.4D));
        c.stroke(FlameVfx.line(back, head, 4), 0.26D, 4, true);
        for (int k = 1; k <= 3; k++) {
            Vec3 p = back.add(head.subtract(back).scale(k / 4.0D));
            double w = 0.45D * (1.0D - k / 5.0D);
            c.stroke(FlameVfx.line(p, p.add(right.scale(w)).subtract(dir.scale(0.35D)), 2), 0.14D, 4, false);
            c.stroke(FlameVfx.line(p, p.add(right.scale(-w)).subtract(dir.scale(0.35D)), 2), 0.14D, 4, false);
        }
        if (salt % 3 == 0) {
            ElementVfx.sparks(c.sink, c.el, head, 1, 0.1D);
        }
    }

    /** Nezuko's blood splash: a fan of droplets flung at the foe (they ignite on the kick). */
    private static void bloodSplash(Ctx c, Vec3 center, Vec3 dir, double r, double ang) {
        Vec3 from = c.feet.add(0.0D, 1.1D, 0.0D).add(dir.scale(0.5D));
        for (int k = 0; k < 9; k++) {
            double a = -ang * 0.5D + ang * k / 8.0D;
            Vec3 d = BreathGeometry.yaw(dir, a);
            double len = r * (0.6D + 0.4D * ((k * 7) % 5) / 4.0D);
            List<Vec3> arc = new ArrayList<>();
            for (int j = 0; j <= 5; j++) {
                double u = j / 5.0D;
                arc.add(from.add(d.scale(len * u)).add(0.0D, 0.4D * Math.sin(u * Math.PI) - 0.9D * u * u, 0.0D));
            }
            int age = k % 3;
            AbilityFxClient.later(Math.max(1, age), () -> c.stroke(arc, 0.18D, 8, true));
            ElementVfx.bits(c.sink, c.el, arc.get(5), 2, 0.2D);
        }
    }

    /** Exploding Blood: the splashed blood ignites as a pink fire flower opening on the foe. */
    private static void bloom(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 1.2D, 4.0D);
        Vec3 core = g.add(0.0D, 1.0D, 0.0D);
        ElementVfx.blast(c.sink, c.el, core, rr * 0.5D, 22);
        for (int layer = 0; layer < 2; layer++) {
            int L = layer;
            AbilityFxClient.later(1 + L * 2, () -> {
                for (int k = 0; k < 6; k++) {
                    Vec3 d = BreathGeometry.yaw(c.look, k * 60.0D + L * 30.0D);
                    List<Vec3> petal = new ArrayList<>();
                    for (int j = 0; j <= 8; j++) {
                        double u = j / 8.0D;
                        double out = rr * (0.9D - 0.3D * L) * Math.sin(u * Math.PI * 0.75D);
                        petal.add(core.add(d.scale(out)).add(0.0D, (1.4D + L * 0.6D) * u - 0.3D, 0.0D));
                    }
                    c.stroke(ElementVfx.jag(petal, 0.12D, k + L * 6), 0.5D - L * 0.12D, 10, true);
                }
            });
        }
        // The stem of fire shooting straight up from the heart of the flower.
        c.stroke(ElementVfx.jag(FlameVfx.line(core, core.add(0.0D, 2.6D + rr * 0.4D, 0.0D), 6), 0.15D, 3), 0.4D, 9, true);
        ElementVfx.sparks(c.sink, c.el, core, 10, rr * 0.4D);
    }

    /**
     * Nezuko, Crimson Comet: she arrives feet first as a burning comet, a long pink tail
     * streaming back the way she came, and the kick lands in a burst.
     */
    private static void comet(Ctx c, Vec3 a, Vec3 b, Vec3 dir, double r) {
        Vec3 right = BreathGeometry.right(dir);
        Vec3 head = b;
        for (int k = 0; k < 5; k++) {
            double off = (k - 2) * 0.35D;
            Vec3 tailEnd = head.subtract(dir.scale(7.0D + Math.abs(k - 2) * -1.2D)).add(right.scale(off * 2.2D))
                    .add(0.0D, 0.6D + Math.abs(off), 0.0D);
            List<Vec3> tail = BreathGeometry.curve(tailEnd, head.add(right.scale(off * 0.3D)), 0.6D * (k - 2), 10);
            int age = Math.abs(k - 2);
            boolean core = k == 2;
            AbilityFxClient.later(Math.max(1, age), () -> c.stroke(ElementVfx.jag(tail, 0.18D, age),
                    core ? 0.75D : 0.35D, 10, core));
        }
        ElementVfx.blast(c.sink, c.el, head, 1.2D + r * 0.5D, 24);
        c.stroke(faceRing(head, dir, 1.2D + r * 0.4D, 16), 0.35D, 7, false);
        for (int k = 1; k <= 4; k++) {
            ElementVfx.sparks(c.sink, c.el, head.subtract(dir.scale(k * 1.4D)), 3, 0.4D);
        }
    }

    // ------------------------------------------------------------------ brutal round (2026-12-04)

    /** Sekido's lightning beast: a jagged bolt-body leaps the arc, jaws open at the head, and bites. */
    private static void thunderBeast(Ctx c, List<Vec3> flatPath, Vec3 dir, double r) {
        // The beast leaps: the thrown line gets a high pounce arc.
        int n = flatPath.size();
        List<Vec3> path = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double u = i / (double) Math.max(1, n - 1);
            path.add(flatPath.get(i).add(0.0D, 4.0D * u * (1.0D - u) * 2.4D, 0.0D));
        }
        for (int i = 1; i <= 4; i++) {
            int k = i;
            AbilityFxClient.later(k, () -> {
                int end = Math.min(n - 1, k * (n - 1) / 4);
                List<Vec3> body = path.subList(Math.max(0, end - n / 2), end + 1);
                if (body.size() >= 2) {
                    c.stroke(ElementVfx.jag(body, 0.3D, k), k == 4 ? 0.62D : 0.48D, 4, true);
                    c.stroke(ElementVfx.jag(body, 0.55D, k + 7), 0.14D, 3, false);
                }
                Vec3 hd = path.get(end);
                Vec3 fwd = end + 1 < n ? flat(path.get(end + 1).subtract(hd), dir) : dir;
                beastHead(c, hd, fwd, k == 4 ? 1.1D : 0.8D, k == 4);
            });
        }
        Vec3 b = path.get(n - 1);
        AbilityFxClient.later(5, () -> {
            for (int k = 0; k < 4; k++) {
                Vec3 d = BreathGeometry.yaw(dir, k * 90.0D + 45.0D);
                c.stroke(ElementVfx.jag(FlameVfx.line(b, b.add(d.scale(1.6D)).add(0.0D, -0.6D + k * 0.4D, 0.0D), 5), 0.25D, k),
                        0.18D, 5, false);
            }
            ElementVfx.impact(c.sink, c.el, b);
            ElementVfx.sparks(c.sink, c.el, b, 8, 0.6D);
        });
    }

    /** A beast head of lightning: upper and lower jaw, fangs, a mane streaming back. */
    private static void beastHead(Ctx c, Vec3 hd, Vec3 dir, double size, boolean bite) {
        double gape = bite ? 0.15D : 0.55D;
        Vec3 up = UP.scale(size);
        Vec3 tipU = hd.add(dir.scale(size * 1.3D)).add(up.scale(gape));
        Vec3 tipL = hd.add(dir.scale(size * 1.1D)).add(up.scale(-gape));
        c.stroke(FlameVfx.line(hd.add(up.scale(0.35D)), tipU, 4), 0.3D, 3, false);
        c.stroke(FlameVfx.line(hd.add(up.scale(-0.25D)), tipL, 4), 0.24D, 3, false);
        for (int k = 0; k < 2; k++) {
            Vec3 p = hd.add(dir.scale(size * (0.6D + k * 0.4D))).add(up.scale(gape * 0.9D));
            c.stroke(FlameVfx.line(p, p.add(up.scale(-0.4D)), 2), 0.1D, 3, false);
        }
        Vec3 right = BreathGeometry.right(dir);
        for (int k = -1; k <= 1; k++) {
            Vec3 root = hd.add(up.scale(0.4D));
            Vec3 tip = root.subtract(dir.scale(size * 1.4D)).add(right.scale(k * 0.5D * size)).add(up.scale(0.6D));
            c.stroke(ElementVfx.jag(FlameVfx.line(root, tip, 4), 0.2D, k + 3), 0.14D, 3, false);
        }
    }

    /** The crazed cry: bolts crash on the foe, the roar rings out in walls of sound. */
    private static void thunderRoar(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 2.0D, 5.0D);
        for (int k = 0; k < 4; k++) {
            Vec3 at = k == 0 ? g : g.add(BreathGeometry.yaw(c.look, k * 120.0D).scale(rr * 0.55D));
            int salt = k + 11;
            boolean lead = k == 0;
            AbilityFxClient.later(Math.max(1, k), () -> {
                c.stroke(ElementVfx.jag(FlameVfx.line(at.add(0.0D, 9.0D, 0.0D), at, 12), 0.7D, salt), lead ? 0.8D : 0.4D, 7, lead);
                ElementVfx.impact(c.sink, c.el, at.add(0.0D, 0.4D, 0.0D));
            });
        }
        Vec3 mid = g.add(0.0D, 1.3D, 0.0D);
        Vec3 face = c.feet.add(0.0D, 1.3D, 0.0D);
        for (int k = 0; k < 3; k++) {
            double ring = 1.0D + k * 1.1D;
            Vec3 at = face.add(mid.subtract(face).scale(0.4D + k * 0.3D));
            AbilityFxClient.later(1 + k * 2, () -> c.stroke(ElementVfx.jag(faceRing(at, c.look, ring, 18), 0.15D, 2),
                    0.28D, 7, false));
        }
        beastHead(c, mid.subtract(c.look.scale(2.2D)).add(0.0D, 0.6D, 0.0D), c.look, 2.0D, false);
        ElementVfx.blast(c.sink, c.el, mid, rr * 0.7D, 28);
        ElementVfx.groundRing(c.sink, c.el, g, rr);
        ElementVfx.sparks(c.sink, c.el, mid, 14, rr * 0.5D);
    }

    /** Countless Striking Trees: roots burst from the floor round the foe, arch over and stab down. */
    private static void roots(Ctx c, Vec3 g, double r) {
        Vec3 hit = g.add(0.0D, 0.6D, 0.0D);
        if (c.tier >= 2) {
            // The whole forest: roots spear up all round and through the foe.
            for (int k = 0; k < 9; k++) {
                Vec3 d = BreathGeometry.yaw(c.look, k * 40.0D + 10.0D);
                Vec3 base = g.add(d.scale(clamp(r, 1.8D, 4.0D) * (k % 2 == 0 ? 0.9D : 0.55D)));
                Vec3 tip = g.add(d.scale(0.4D)).add(0.0D, 3.4D + (k % 3) * 0.9D, 0.0D);
                int age = 1 + k % 3;
                int salt = k;
                AbilityFxClient.later(age, () -> {
                    c.stroke(ElementVfx.jag(FlameVfx.line(base, tip, 8), 0.18D, salt), 0.6D, 12, true);
                    ElementVfx.bits(c.sink, c.el, base.add(0.0D, 0.2D, 0.0D), 3, 0.4D);
                });
            }
            c.stroke(ElementVfx.jag(FlameVfx.line(g.subtract(0.0D, 0.3D, 0.0D), g.add(0.0D, 5.0D, 0.0D), 10), 0.2D, 5),
                    0.9D, 12, true);
            ElementVfx.blast(c.sink, c.el, hit, 2.2D, 26);
            ElementVfx.groundRing(c.sink, c.el, g, clamp(r, 1.8D, 4.0D));
            return;
        }
        // Two roots from opposite sides, arching up then driving down into the foe.
        double base0 = c.step.index * 73.0D;
        for (int k = 0; k < 2; k++) {
            Vec3 d = BreathGeometry.yaw(c.look, base0 + k * 180.0D);
            Vec3 from = g.add(d.scale(3.6D));
            List<Vec3> arc = new ArrayList<>();
            for (int j = 0; j <= 12; j++) {
                double u = j / 12.0D;
                Vec3 p = from.add(hit.subtract(from).scale(u));
                arc.add(p.add(0.0D, 4.0D * u * (1.0D - u) * 3.2D, 0.0D));
            }
            int age = 1 + k;
            int salt = k + c.step.index;
            AbilityFxClient.later(age, () -> {
                c.stroke(ElementVfx.jag(arc, 0.14D, salt), 0.55D, 10, true);
                c.stroke(ElementVfx.jag(arc.subList(0, 7), 0.35D, salt + 3), 0.16D, 8, false);
                ElementVfx.bits(c.sink, c.el, from, 4, 0.5D);
            });
        }
        AbilityFxClient.later(3, () -> {
            ElementVfx.impact(c.sink, c.el, hit);
            ElementVfx.shards(c.sink, c.el, hit, 6, 0.5D);
        });
    }

    /** Onslaught: a blood sickle hurled spinning down the line, fast. */
    private static void xreapThrow(Ctx c, List<Vec3> path, double r) {
        double size = clamp(0.8D + r * 0.35D, 0.9D, 1.6D);
        int steps = 4;
        for (int i = 0; i <= steps; i++) {
            int k = i;
            AbilityFxClient.later(Math.max(1, k), () -> {
                int idx = Math.min(path.size() - 1, k * (path.size() - 1) / steps);
                Vec3 at = path.get(idx);
                Vec3 ahead = path.get(Math.min(path.size() - 1, idx + 1));
                crescentBlade(c, at, flat(ahead.subtract(at), c.look), size, k * 2.3D + c.step.index);
                c.stroke(path.subList(Math.max(0, idx - 5), idx + 1), 0.16D, 4, false);
            });
        }
        Vec3 b = path.get(path.size() - 1);
        AbilityFxClient.later(steps + 1, () -> {
            ElementVfx.bits(c.sink, c.el, b, 6, 0.5D);
            ElementVfx.sparks(c.sink, c.el, b, 4, 0.4D);
        });
    }

    /** Onslaught finisher: two giant sickles cross through the foe in an X, blood sprays. */
    private static void xreapCross(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 2.0D, 4.0D);
        Vec3 mid = g.add(0.0D, 1.2D, 0.0D);
        Vec3 right = BreathGeometry.right(c.look);
        for (int k = 0; k < 2; k++) {
            int sd = k == 0 ? 1 : -1;
            Vec3 from = mid.add(right.scale(-sd * rr * 1.2D)).add(0.0D, rr * 1.1D, 0.0D);
            Vec3 to = mid.add(right.scale(sd * rr * 1.2D)).add(0.0D, -rr * 0.9D, 0.0D);
            List<Vec3> cut = BreathGeometry.curve(from, to, 1.2D * sd, 16);
            int age = 1 + k * 2;
            AbilityFxClient.later(age, () -> {
                c.stroke(cut, 0.85D, 10, true);
                c.stroke(shift(cut, c.look.scale(-0.3D)), 0.3D, 8, false);
                c.stroke(cut, (1.6D) * 0.35D, 10, false, M.AIR);
            });
        }
        AbilityFxClient.later(4, () -> {
            crescentBlade(c, mid, c.look, rr * 0.7D, 0.0D);
            ElementVfx.blast(c.sink, c.el, mid, rr * 0.6D, 26);
            for (int k = 0; k < 8; k++) {
                Vec3 d = BreathGeometry.yaw(c.look, k * 45.0D);
                List<Vec3> arc = new ArrayList<>();
                for (int j = 0; j <= 5; j++) {
                    double u = j / 5.0D;
                    arc.add(mid.add(d.scale(rr * 1.1D * u)).add(0.0D, 0.6D * Math.sin(u * Math.PI) - 1.2D * u * u, 0.0D));
                }
                c.stroke(arc, 0.16D, 9, false);
            }
            ElementVfx.bits(c.sink, c.el, mid, 12, rr * 0.4D);
        });
    }

    /** Poisoned Blood Mark: a thin blood-poison ray, blood marks seeded along its whole line. */
    private static void venomRay(Ctx c, Vec3 a, Vec3 b, Vec3 dir, double r) {
        List<Vec3> line = FlameVfx.line(a, b, 16);
        c.stroke(line, 0.32D, 12, true);
        c.stroke(ElementVfx.jag(line, 0.22D, 4), 0.12D, 10, false);
        double len = a.distanceTo(b);
        int marks = Math.max(3, (int) (len / 2.2D));
        for (int k = 1; k <= marks; k++) {
            Vec3 at = ground(c, a.add(b.subtract(a).scale(k / (double) marks)));
            int age = k;
            AbilityFxClient.later(age, () -> {
                c.stroke(FlameVfx.circle(at.add(0.0D, 0.08D, 0.0D), 0.55D, age, TWO_PI, 1, 0.0D), 0.18D, 14, false);
                Vec3 right = BreathGeometry.right(dir).scale(0.45D);
                c.stroke(FlameVfx.line(at.add(right).add(0.0D, 0.08D, 0.0D), at.subtract(right).add(0.0D, 0.08D, 0.0D), 3),
                        0.14D, 14, false);
                ElementVfx.bits(c.sink, c.el, at.add(0.0D, 0.3D, 0.0D), 2, 0.3D);
            });
        }
    }

    /** One mark of the poison line going off: a geyser of blood and spinning shards. */
    private static void venomBurst(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 1.2D, 3.0D);
        ElementVfx.blast(c.sink, c.el, g.add(0.0D, 0.8D, 0.0D), rr * 0.7D, 18);
        for (int k = 0; k < 3; k++) {
            double a = k * TWO_PI / 3.0D + c.step.index;
            Vec3 base = g.add(Math.cos(a) * 0.35D, 0.0D, Math.sin(a) * 0.35D);
            int salt = k + c.step.index * 3;
            c.stroke(ElementVfx.jag(FlameVfx.line(base, base.add(Math.cos(a) * 0.5D, 2.4D + k * 0.5D, Math.sin(a) * 0.5D), 6),
                    0.2D, salt), k == 0 ? 0.5D : 0.3D, 8, k == 0);
        }
        AbilityFxClient.later(1, () -> spinSickle(c, g.add(0.0D, 1.0D, 0.0D), c.look, 0.9D, c.step.index));
        ElementVfx.groundRing(c.sink, c.el, g, rr);
        ElementVfx.bits(c.sink, c.el, g.add(0.0D, 0.6D, 0.0D), 6, rr * 0.4D);
    }

    /** Explosive Flurry: one kick, the leg arc and an air burst under the planted foot. */
    private static void flurryKick(Ctx c, Vec3 a, Vec3 b, Vec3 dir, double r) {
        int sd = c.step.side;
        c.stroke(FlameVfx.verticalArc(a.add(dir.scale(0.4D)), dir, 1.4D, -60.0D, 80.0D, 30.0D * sd, 10), 0.42D, 6, true);
        c.stroke(FlameVfx.line(a, b, 6), 0.22D, 5, false);
        c.stroke(faceRing(b, dir, 0.7D, 12), 0.2D, 5, false);
        ElementVfx.impact(c.sink, c.el, b);
        Vec3 foot = c.feet.add(BreathGeometry.right(dir).scale(-0.3D * sd));
        burst(c, foot, 1.3D, 5);
    }

    /** Explosive Flurry finisher: a spinning kick that detonates the air around the foe. */
    private static void flurryFinish(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 2.0D, 4.5D);
        Vec3 mid = g.add(0.0D, 1.1D, 0.0D);
        c.stroke(FlameVfx.circle(c.feet.add(0.0D, 1.0D, 0.0D), 1.6D, 0.0D, TWO_PI * 1.1D, 1, 0.6D), 0.5D, 8, true);
        burst(c, g, rr + 1.0D, 10);
        for (int k = 0; k < 3; k++) {
            double ring = 0.8D + k * 0.9D;
            Vec3 at = mid.add(c.look.scale(k * 0.6D));
            boolean lead = k == 0;
            AbilityFxClient.later(1 + k, () -> c.stroke(faceRing(at, c.look, ring, 16), 0.3D, 7, lead));
        }
        AbilityFxClient.later(2, () -> burst(c, g.add(c.look.scale(1.5D)), rr, 8));
        ElementVfx.blast(c.sink, c.el, mid, rr * 0.6D, 22);
    }

    /** Cold White Princess breath: a frost stream from the statue's lips into the meeting point. */
    private static void frostBeam(Ctx c, Vec3 a, Vec3 b, Vec3 dir, double r) {
        List<Vec3> line = BreathGeometry.curve(a, b, 0.6D * c.step.side, 14);
        for (int k = 0; k < 3; k++) {
            int seg = k;
            AbilityFxClient.later(1 + k, () -> {
                int end = Math.min(line.size() - 1, (seg + 1) * (line.size() - 1) / 3);
                List<Vec3> part = line.subList(0, end + 1);
                c.stroke(part, 0.6D, 9, seg == 2);
                c.stroke(ElementVfx.jag(part, 0.35D, seg + c.step.index), 0.2D, 8, false);
            });
        }
        for (int k = 2; k < line.size(); k += 4) {
            ElementVfx.shards(c.sink, c.el, line.get(k), 2, 0.3D);
        }
        AbilityFxClient.later(4, () -> {
            ElementVfx.impact(c.sink, c.el, b);
            fieldSpikes(c, ground(c, b), dir, 1.2D, 360.0D, 1.2D);
        });
    }

    /** Where the two streams meet: an ice flower bursts open, spikes all round. */
    private static void frostBloom(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 2.0D, 5.0D);
        Vec3 mid = g.add(0.0D, 1.0D, 0.0D);
        lotus(c, g, rr);
        fieldSpikes(c, g, c.look, rr, 360.0D, 3.0D);
        ElementVfx.blast(c.sink, c.el, mid, rr * 0.6D, 26);
        for (int k = 0; k < 2; k++) {
            double ring = 1.2D + k * 1.2D;
            AbilityFxClient.later(1 + k * 2, () -> ElementVfx.groundRing(c.sink, c.el, g, ring + rr * 0.3D));
        }
        ElementVfx.shards(c.sink, c.el, mid, 16, rr * 0.5D);
    }

    /** Winter Shatter: a cluster of ice spikes rams up out of the floor; the last is a giant that bursts. */
    private static void shatter(Ctx c, Vec3 g, double r) {
        boolean big = c.tier >= 2;
        double ht = Math.max(2.0D, c.step.d("ht"));
        int n = big ? 7 : 3;
        for (int k = 0; k < n; k++) {
            Vec3 d = BreathGeometry.yaw(c.look, k * 360.0D / n + c.step.index * 37.0D);
            double lean = k == 0 && big ? 0.0D : (big ? 1.2D : 0.6D);
            Vec3 base = g.add(d.scale(k == 0 && big ? 0.0D : (big ? 0.9D : 0.4D)));
            Vec3 tip = base.add(d.scale(lean)).add(0.0D, ht * (k == 0 ? 1.0D : 0.6D + (k % 3) * 0.15D), 0.0D);
            double w = big ? (k == 0 ? 1.1D : 0.6D) : (k == 0 ? 0.55D : 0.38D);
            int salt = k;
            boolean lead = k == 0;
            AbilityFxClient.later(Math.max(1, k % 3), () -> c.stroke(ElementVfx.jag(FlameVfx.line(base.subtract(0.0D, 0.3D, 0.0D),
                    tip, 6), 0.06D, salt), w, big ? 14 : 9, lead));
        }
        ElementVfx.shards(c.sink, c.el, g.add(0.0D, 0.5D, 0.0D), big ? 10 : 5, 0.6D);
        ElementVfx.groundRing(c.sink, c.el, g, big ? 2.6D : 1.4D);
        if (big) {
            // The giant crystal cracks and blows apart.
            AbilityFxClient.later(7, () -> {
                Vec3 mid = g.add(0.0D, ht * 0.5D, 0.0D);
                ElementVfx.blast(c.sink, c.el, mid, 2.4D, 30);
                for (int k = 0; k < 8; k++) {
                    Vec3 d = BreathGeometry.yaw(c.look, k * 45.0D);
                    Vec3 from = mid.add(d.scale(0.6D)).add(0.0D, (k % 3 - 1) * 0.8D, 0.0D);
                    c.stroke(FlameVfx.line(from, from.add(d.scale(2.2D)).add(0.0D, 0.5D, 0.0D), 3), 0.3D, 7, false);
                }
                ElementVfx.shards(c.sink, c.el, mid, 20, 1.6D);
            });
        }
    }

    /** Rupture: a blood mark burns into the floor, then goes off in a chain. */
    private static void rupture(Ctx c, Vec3 g, double r) {
        if (c.tier < 2) {
            Vec3 at = g.add(0.0D, 0.08D, 0.0D);
            c.stroke(FlameVfx.circle(at, 0.9D, 0.0D, TWO_PI, 1, 0.0D), 0.22D, 20, false);
            c.stroke(FlameVfx.circle(at, 0.45D, 1.0D, TWO_PI, -1, 0.0D), 0.16D, 20, false);
            for (int k = 0; k < 4; k++) {
                Vec3 d = BreathGeometry.yaw(c.look, k * 90.0D + 45.0D);
                c.stroke(FlameVfx.line(at.add(d.scale(0.45D)), at.add(d.scale(1.3D)), 3), 0.14D, 20, false);
            }
            ElementVfx.bits(c.sink, c.el, g.add(0.0D, 0.3D, 0.0D), 5, 0.5D);
            return;
        }
        double rr = clamp(r, 1.6D, 5.0D);
        boolean finale = r >= 3.0D;
        Vec3 core = g.add(0.0D, 0.7D, 0.0D);
        blaze(c, core, rr * 0.7D);
        for (int k = 0; k < (finale ? 8 : 5); k++) {
            double a = k * TWO_PI / (finale ? 8 : 5) + c.step.index;
            Vec3 base = g.add(Math.cos(a) * rr * 0.4D, 0.0D, Math.sin(a) * rr * 0.4D);
            int salt = k;
            AbilityFxClient.later(1 + k % 2, () -> c.stroke(ElementVfx.jag(FlameVfx.line(base, base.add(Math.cos(a) * rr * 0.3D,
                    2.0D + rr * 0.6D, Math.sin(a) * rr * 0.3D), 6), 0.22D, salt), 0.42D, 10, false));
        }
        c.stroke(faceRing(core, c.look, rr * 0.6D, 16), 0.3D, 7, false);
        ElementVfx.groundRing(c.sink, c.el, g, rr);
        if (finale) {
            AbilityFxClient.later(2, () -> bloom(c, g, rr));
            ElementVfx.blast(c.sink, c.el, core.add(0.0D, 0.6D, 0.0D), rr * 0.8D, 30);
        }
    }

    /** Hellfire Column: the floor boils pink, then a towering pillar of fire roars up. */
    private static void hellPillar(Ctx c, Vec3 g, double r) {
        double rr = clamp(r, 1.6D, 4.0D);
        if (c.tier < 2) {
            for (int k = 0; k < 2; k++) {
                double ring = rr * (1.0D - k * 0.45D);
                int salt = k;
                c.stroke(ElementVfx.jag(FlameVfx.circle(g.add(0.0D, 0.1D, 0.0D), ring, k, TWO_PI, k == 0 ? 1 : -1, 0.0D),
                        0.15D, salt), 0.3D, 18, false);
            }
            for (int t = 0; t < 4; t++) {
                AbilityFxClient.later(1 + t, () -> ElementVfx.bits(c.sink, c.el, g.add(0.0D, 0.3D, 0.0D), 3, rr * 0.6D));
            }
            return;
        }
        double ht = Math.max(6.0D, c.step.d("ht"));
        Vec3 top = g.add(0.0D, ht, 0.0D);
        c.stroke(ElementVfx.jag(FlameVfx.line(g.subtract(0.0D, 0.3D, 0.0D), top, 14), 0.25D, c.step.index), 1.2D, 10, true);
        for (int k = 0; k < 6; k++) {
            double a = k * TWO_PI / 6.0D + c.step.index * 0.5D;
            Vec3 base = g.add(Math.cos(a) * rr * 0.5D, 0.0D, Math.sin(a) * rr * 0.5D);
            Vec3 tip = base.add(Math.cos(a) * 0.4D, ht * (0.6D + (k % 3) * 0.15D), Math.sin(a) * 0.4D);
            int salt = k + 20;
            AbilityFxClient.later(Math.max(1, k % 3), () -> c.stroke(ElementVfx.jag(FlameVfx.line(base, tip, 10), 0.3D, salt),
                    0.5D, 10, false));
        }
        for (int k = 0; k < 5; k++) {
            double h = 0.6D + k * ht / 5.0D;
            double ring = rr * (0.75D - k * 0.08D);
            AbilityFxClient.later(1 + k, () -> c.stroke(FlameVfx.circle(g.add(0.0D, h, 0.0D), ring, h, TWO_PI, 1, 0.0D),
                    0.3D, 6, false));
        }
        ElementVfx.blast(c.sink, c.el, g.add(0.0D, 0.8D, 0.0D), rr * 0.7D, 22);
        AbilityFxClient.later(4, () -> {
            ElementVfx.blast(c.sink, c.el, top, rr * 0.5D, 16);
            ElementVfx.sparks(c.sink, c.el, top, 10, rr * 0.5D);
        });
        ElementVfx.groundRing(c.sink, c.el, g, rr);
    }

    /** Multi-Door Ambush: a shoji door opens in the air and a blade slashes out through the foe. */
    private static void ambush(Ctx c, Vec3 a, Vec3 b, Vec3 dir, List<Vec3> path, double r) {
        boolean last = c.tier >= 2;
        Vec3 facing = b.subtract(a).normalize();
        Vec3 doorFace = flat(facing, dir);
        double w = last ? 2.4D : 1.8D;
        double h = last ? 3.0D : 2.4D;
        door(c, a.subtract(0.0D, h * 0.5D, 0.0D), doorFace, w, h);
        ElementVfx.blast(c.sink, c.el, a, 0.8D, 10);
        AbilityFxClient.later(2, () -> {
            List<Vec3> cut = BreathGeometry.curve(a, b.add(facing.scale(1.2D)), 0.8D * c.step.side, 14);
            c.stroke(cut, last ? 0.9D : 0.6D, 9, true);
            c.stroke(shift(cut, UP.scale(0.35D)), 0.2D, 7, false);
            c.stroke(cut, (last ? 1.8D : 1.2D) * 0.35D, 9, false, M.AIR);
            ElementVfx.shards(c.sink, c.el, b, last ? 10 : 6, 0.5D);
            if (last) {
                Vec3 right = BreathGeometry.right(dir);
                c.stroke(FlameVfx.line(b.add(right.scale(-1.6D)).add(0.0D, 1.4D, 0.0D),
                        b.add(right.scale(1.6D)).add(0.0D, -0.6D, 0.0D), 8), 0.6D, 8, false);
                ElementVfx.blast(c.sink, c.el, b, 1.6D, 20);
            }
        });
    }

    /** Chamber Crush: two wooden walls rise either side of the foe, slide in and slam. */
    private static void walls(Ctx c, Vec3 g, double r) {
        Vec3 right = BreathGeometry.right(c.look);
        double rr = clamp(r, 1.6D, 4.0D);
        if (c.tier < 2) {
            for (int k = 0; k <= 7; k++) {
                double off = rr * (1.0D - 0.82D * k / 7.0D);
                AbilityFxClient.later(Math.max(1, k), () -> {
                    for (int sd = -1; sd <= 1; sd += 2) {
                        wall(c, g.add(right.scale(sd * off)), right.scale(-sd), 3.2D, 3.2D, 2);
                    }
                });
            }
            ElementVfx.bits(c.sink, c.el, g.add(right.scale(rr)), 4, 0.5D);
            ElementVfx.bits(c.sink, c.el, g.add(right.scale(-rr)), 4, 0.5D);
            return;
        }
        for (int sd = -1; sd <= 1; sd += 2) {
            wall(c, g.add(right.scale(sd * 0.35D)), right.scale(-sd), 3.4D, 3.4D, 8);
        }
        Vec3 mid = g.add(0.0D, 1.4D, 0.0D);
        ElementVfx.blast(c.sink, c.el, mid, 2.0D, 28);
        for (int k = 0; k < 6; k++) {
            Vec3 d = k < 3 ? c.look : c.look.scale(-1.0D);
            Vec3 from = mid.add(0.0D, (k % 3 - 1) * 1.0D, 0.0D);
            c.stroke(FlameVfx.line(from, from.add(d.scale(2.4D + (k % 3) * 0.4D)), 4), 0.3D, 7, false);
        }
        ElementVfx.shards(c.sink, c.el, mid, 18, 1.4D);
        ElementVfx.groundRing(c.sink, c.el, g, rr);
    }

    /** A wooden wall panel facing {@code face}: frame, posts and rails (Infinity Castle shoji). */
    private static void wall(Ctx c, Vec3 g, Vec3 face, double w, double h, int life) {
        Vec3 along = BreathGeometry.right(flat(face, c.look)).scale(w * 0.5D);
        Vec3 bl = g.subtract(along);
        Vec3 br = g.add(along);
        Vec3 tl = bl.add(0.0D, h, 0.0D);
        Vec3 tr = br.add(0.0D, h, 0.0D);
        List<Vec3> frame = new ArrayList<>();
        frame.addAll(FlameVfx.line(bl, tl, 4));
        frame.addAll(FlameVfx.line(tl, tr, 4));
        frame.addAll(FlameVfx.line(tr, br, 4));
        frame.addAll(FlameVfx.line(br, bl, 4));
        c.stroke(frame, 0.32D, life, false);
        for (int k = 1; k <= 2; k++) {
            Vec3 p = bl.add(br.subtract(bl).scale(k / 3.0D));
            c.stroke(FlameVfx.line(p, p.add(0.0D, h, 0.0D), 4), 0.16D, life, false);
            Vec3 q = bl.add(0.0D, h * k / 3.0D, 0.0D);
            c.stroke(FlameVfx.line(q, q.add(br.subtract(bl)), 4), 0.16D, life, false);
        }
    }

    /** Hallucinated Slash: the fake cut is a pale ghost that crumbles; the real one comes from the other side. */
    private static void phantom(Ctx c, Vec3 a, Vec3 b, Vec3 dir, List<Vec3> path, double r) {
        if (c.tier < 2) {
            c.stroke(path, 0.4D, 5, false);
            eye(c, a.add(b.subtract(a).scale(0.5D)).add(0.0D, 0.6D, 0.0D), dir, 0.6D);
            AbilityFxClient.later(3, () -> {
                for (int k = 0; k < path.size(); k += 2) {
                    ElementVfx.bits(c.sink, c.el, path.get(k), 1, 0.3D);
                }
            });
            return;
        }
        c.stroke(path, clamp(r * 1.0D, 0.8D, 1.2D), 10, true);
        c.stroke(ElementVfx.jag(shift(path, UP.scale(0.4D)), 0.3D, 3), 0.22D, 8, false);
        c.stroke(ElementVfx.jag(shift(path, UP.scale(-0.4D)), 0.3D, 5), 0.22D, 8, false);
        c.stroke(path, (1.8D) * 0.35D, 10, false, M.AIR);
        eye(c, b.add(0.0D, 1.0D, 0.0D), dir.scale(-1.0D), 1.0D);
        ElementVfx.impact(c.sink, c.el, b);
        ElementVfx.blast(c.sink, c.el, b, 1.4D, 18);
    }

    /** Dream Devourer: a thick dream beam from the hand's eye; on the last pulse a maw snaps shut on it. */
    private static void devour(Ctx c, Vec3 a, Vec3 b, Vec3 dir, double r) {
        boolean last = c.tier >= 2;
        List<Vec3> beam = FlameVfx.line(a, b, 20);
        c.stroke(beam, last ? 1.3D : 0.8D, last ? 8 : 4, true);
        c.stroke(ElementVfx.jag(beam, 0.5D, c.step.index), 0.25D, 4, false);
        double len = a.distanceTo(b);
        for (int k = 1; k * 2.5D < len; k++) {
            Vec3 at = a.add(dir.scale(k * 2.5D)).add(0.0D, b.y - a.y > 0 ? 0.0D : (b.y - a.y) * k * 2.5D / len, 0.0D);
            double ring = (last ? 1.2D : 0.8D) + 0.2D * Math.sin(k + c.step.index);
            c.stroke(faceRing(at, dir, ring, 14), 0.2D, 4, false);
        }
        eye(c, a.add(0.0D, 0.3D, 0.0D), dir, last ? 1.0D : 0.7D);
        if (!last) {
            ElementVfx.sparks(c.sink, c.el, b, 4, 0.4D);
            return;
        }
        // The maw: upper and lower jaws gape at the end of the beam, then bite shut.
        Vec3 right = BreathGeometry.right(dir);
        for (int phase = 0; phase < 2; phase++) {
            double gape = phase == 0 ? 2.2D : 0.4D;
            AbilityFxClient.later(1 + phase * 3, () -> {
                for (int sd = -1; sd <= 1; sd += 2) {
                    List<Vec3> jaw = new ArrayList<>();
                    for (int j = 0; j <= 10; j++) {
                        double u = j / 10.0D;
                        double x = (u - 0.5D) * 3.6D;
                        jaw.add(b.add(right.scale(x)).add(0.0D, sd * gape * (1.0D - 4.0D * (u - 0.5D) * (u - 0.5D)), 0.0D)
                                .add(dir.scale(-0.6D * Math.abs(u - 0.5D))));
                    }
                    c.stroke(jaw, 0.5D, 6, false);
                    for (int j = 2; j <= 8; j += 2) {
                        Vec3 p = jaw.get(j);
                        c.stroke(FlameVfx.line(p, p.add(0.0D, -sd * 0.6D, 0.0D), 2), 0.16D, 6, false);
                    }
                }
            });
        }
        AbilityFxClient.later(4, () -> ElementVfx.blast(c.sink, c.el, b, 1.8D, 26));
    }

    // ------------------------------------------------------------------ materials (2026-12-04)

    /** What a stroke of the art is made of. */
    enum M { ICE, FIRE, BLOOD, WOOD, BOLT, AIR, SASH, FLESH, BLADE }

    /** The art's material for a step (some arts change material per technique). */
    private static M matOf(Ctx c) {
        return switch (c.el.art) {
            case "compass" -> M.AIR;
            case "cryo" -> M.ICE;
            case "sickle" -> M.BLOOD;
            case "obi" -> M.SASH;
            case "emotion" -> switch (c.fx) {
                case BOLT, THUNDERBEAST -> M.BOLT;
                case GUST, SCREAM -> M.AIR;
                case FEATHER -> M.SASH;
                default -> M.WOOD;
            };
            case "spatial" -> M.WOOD;
            case "bloodfire" -> M.FIRE;
            case "vector" -> M.AIR;
            case "dream" -> switch (c.fx) {
                case EYE, SLEEP, DEVOUR -> M.AIR;
                default -> M.FLESH;
            };
            default -> M.AIR;
        };
    }

    /** Evenly spaced points along a path (at least two). */
    private static List<Vec3> samples(List<Vec3> path, double spacing) {
        double len = 0.0D;
        for (int i = 1; i < path.size(); i++) {
            len += path.get(i).distanceTo(path.get(i - 1));
        }
        int n = Math.max(1, (int) Math.ceil(len / Math.max(0.15D, spacing)));
        List<Vec3> out = new ArrayList<>(n + 1);
        int seg = 1;
        double acc = 0.0D;
        out.add(path.get(0));
        for (int k = 1; k <= n; k++) {
            double want = len * k / n;
            while (seg < path.size() - 1 && acc + path.get(seg).distanceTo(path.get(seg - 1)) < want) {
                acc += path.get(seg).distanceTo(path.get(seg - 1));
                seg++;
            }
            Vec3 a = path.get(seg - 1);
            Vec3 b = path.get(seg);
            double d = Math.max(1.0E-6D, a.distanceTo(b));
            out.add(a.add(b.subtract(a).scale(Math.min(1.0D, (want - acc) / d))));
        }
        return out;
    }

    /** Draws one stroke of the art as its material, head last, growing tail to head. */
    private static void material(Ctx c, List<Vec3> path, double width, int life, boolean head, M m) {
        if (path.size() < 2) {
            return;
        }
        BreathElement el = c.el;
        if (el == BreathElement.OBI) {
            // Daki keeps her original glowing sash ribbons (owner 2026-12-04).
            if (m == M.AIR) {
                ElementVfx.afterimage(c.sink, el, path, width / (0.35D * c.big), life);
            } else {
                ElementVfx.stroke(c.sink, el, path, width, life, head);
            }
            return;
        }
        if (el == BreathElement.SICKLE) {
            // Gyutaro mixes both looks (owner 2026-12-04): the old glowing blood ribbon,
            // with the hard blood blade and flung drops riding on it.
            if (m == M.AIR) {
                ElementVfx.afterimage(c.sink, el, path, width / (0.35D * c.big), life);
                return;
            }
            ElementVfx.stroke(c.sink, el, path, width * 0.75D, life, head);
        }
        double w = clamp(width, 0.08D, 2.4D);
        if (head && m != M.AIR) {
            // Contact flash where the strike lands, as the head finishes forming.
            Vec3 tip = path.get(path.size() - 1);
            int at = m == M.BOLT ? 1 : Math.min(4, Math.max(1, life / 3));
            double fs = clamp(w * (m == M.BOLT ? 2.2D : 1.4D), 0.7D, 2.8D);
            AbilityFxClient.later(at, () -> MatFx.flash(el, tip, fs, 3));
        }
        switch (m) {
            case BOLT -> {
                MatFx.bolt(el, path, clamp(w * 0.22D, 0.08D, 0.45D), life + 2);
                ElementVfx.sparks(c.sink, el, path.get(path.size() - 1), 3, 0.3D);
            }
            case FIRE -> {
                List<Vec3> pts = samples(path, clamp(w * 0.75D, 0.45D, 1.1D));
                int n = pts.size();
                for (int i = 0; i < n; i++) {
                    Vec3 p = pts.get(i);
                    double size = w * (0.8D + 0.9D * ((i * 7) % 5) / 4.0D) * (head && i == n - 1 ? 1.6D : 1.0D);
                    int delay = i * Math.min(3, Math.max(1, life / 4)) / Math.max(1, n - 1);
                    int fl = life + 4 + (i % 3) * 2;
                    Vec3 at = p.subtract(0.0D, size * 0.35D, 0.0D);
                    AbilityFxClient.later(Math.max(1, delay), () -> MatFx.flame(el, at, size, fl, 0.5D + size * 0.4D));
                    if (i % 3 == 1) {
                        AbilityFxClient.later(Math.max(1, delay), () -> ElementVfx.sparks(c.sink, el, p, 1, 0.2D));
                    }
                }
            }
            case ICE -> {
                List<Vec3> pts = samples(path, clamp(w * 0.7D, 0.35D, 1.2D));
                int n = pts.size();
                for (int i = 0; i + 1 < n; i++) {
                    Vec3 a = pts.get(i);
                    Vec3 b = pts.get(i + 1);
                    Vec3 d = b.subtract(a);
                    double len = d.length();
                    Vec3 dir = len < 1.0E-4D ? UP : d.scale(1.0D / len);
                    boolean tip = head && i == n - 2;
                    double r = w * (0.22D + 0.1D * ((i * 5) % 3)) * (tip ? 1.3D : 1.0D);
                    Vec3 base = a.subtract(dir.scale(len * 0.25D));
                    Vec3 end = b.add(dir.scale(len * (tip ? 0.9D : 0.35D)));
                    int delay = i * Math.min(4, Math.max(1, life / 3)) / Math.max(1, n - 2);
                    AbilityFxClient.later(Math.max(1, delay), () -> MatFx.prism(el, MatFx.Mat.ICE, base, end, r, r * 0.15D, 6,
                            life + 12, 2));
                    if (i % 2 == 0) {
                        // A side shard jutting off the rod.
                        Vec3 side = BreathGeometry.right(flat(dir, c.look)).scale(((i / 2) % 2 == 0) ? 1.0D : -1.0D);
                        Vec3 sb = a.add(b).scale(0.5D);
                        Vec3 st = sb.add(side.scale(r * 2.4D)).add(dir.scale(r * 1.6D)).add(0.0D, r * 1.2D, 0.0D);
                        AbilityFxClient.later(Math.max(1, delay + 1), () -> MatFx.prism(el, MatFx.Mat.ICE, sb, st, r * 0.55D, 0.0D,
                                4, life + 10, 2));
                    }
                }
                ElementVfx.shards(c.sink, el, path.get(path.size() - 1), 3, 0.3D);
            }
            case WOOD, FLESH -> {
                boolean flesh = m == M.FLESH;
                List<Vec3> pts = samples(path, clamp(w * 0.9D, 0.4D, 1.4D));
                int n = pts.size();
                // Nakime's wood stays slim (lattice slats, door frames) so the fight stays visible.
                boolean slim = "spatial".equals(c.el.art);
                double r = slim ? clamp(w * 0.1D, 0.05D, 0.16D) : clamp(w * 0.32D, 0.08D, 0.7D);
                for (int i = 0; i + 1 < n; i++) {
                    Vec3 a = pts.get(i);
                    Vec3 b = pts.get(i + 1);
                    Vec3 dir = b.subtract(a).normalize();
                    boolean tip = head && i == n - 2;
                    double ra = r * (flesh ? (i % 2 == 0 ? 1.0D : 0.8D) : 1.0D);
                    double rb = tip ? 0.0D : r * (flesh ? (i % 2 == 0 ? 0.8D : 1.0D) : 0.94D);
                    Vec3 end = b.add(dir.scale(tip ? r * 2.0D : r * 0.3D));
                    int delay = i * Math.min(4, Math.max(1, life / 3)) / Math.max(1, n - 2);
                    AbilityFxClient.later(Math.max(1, delay), () -> MatFx.prism(el, flesh ? MatFx.Mat.FLESH : MatFx.Mat.WOOD, a,
                            end, ra, rb, flesh ? 6 : 4, life + 8, 2));
                }
                ElementVfx.bits(c.sink, el, path.get(path.size() - 1), 3, 0.3D);
            }
            case BLOOD, BLADE -> {
                // Congealed blood: a hard blade-red rod, drops flung off it.
                List<Vec3> pts = samples(path, clamp(w * 0.8D, 0.35D, 1.2D));
                int n = pts.size();
                double r = clamp(w * 0.22D, 0.06D, 0.5D);
                for (int i = 0; i + 1 < n; i++) {
                    Vec3 a = pts.get(i);
                    Vec3 b = pts.get(i + 1);
                    Vec3 dir = b.subtract(a).normalize();
                    boolean tip = head && i == n - 2;
                    Vec3 end = b.add(dir.scale(r * 0.4D));
                    int delay = i * Math.min(3, Math.max(1, life / 3)) / Math.max(1, n - 2);
                    double ra = r * (0.7D + 0.3D * Math.sin(i * 1.3D));
                    AbilityFxClient.later(Math.max(1, delay), () -> MatFx.prism(el, MatFx.Mat.SOLID, a, end, ra,
                            tip ? 0.0D : ra * 0.9D, 4, life + 4, 1));
                    if (m == M.BLOOD && i % 2 == 0) {
                        Vec3 v = BreathGeometry.right(flat(dir, c.look)).scale((i % 4 == 0 ? 1.0D : -1.0D) * 1.4D)
                                .add(0.0D, 1.6D, 0.0D);
                        AbilityFxClient.later(Math.max(1, delay), () -> MatFx.drop(el, a, v, 0.32D, 12));
                    }
                }
            }
            case SASH -> {
                // A cloth band: flat plates edge to edge along the path, facing the side.
                List<Vec3> pts = samples(path, clamp(w * 0.6D, 0.3D, 0.9D));
                int n = pts.size();
                double half = clamp(w * 0.45D, 0.1D, 1.0D);
                for (int i = 0; i + 1 < n; i++) {
                    Vec3 a = pts.get(i);
                    Vec3 b = pts.get(i + 1);
                    Vec3 d = b.subtract(a);
                    double len = d.length();
                    if (len < 1.0E-4D) {
                        continue;
                    }
                    Vec3 dir = d.scale(1.0D / len);
                    Vec3 sideRaw = dir.cross(BreathGeometry.right(flat(dir, c.look)));
                    Vec3 side = sideRaw.lengthSqr() < 1.0E-4D ? UP : sideRaw.normalize();
                    Vec3 thick = dir.cross(side).normalize();
                    Vec3 mid = a.add(b).scale(0.5D);
                    int delay = i * Math.min(3, Math.max(1, life / 3)) / Math.max(1, n - 2);
                    double hl = len * 0.55D;
                    AbilityFxClient.later(Math.max(1, delay), () -> MatFx.box(el, MatFx.Mat.SOLID, mid, dir, side, thick, hl, half,
                            0.035D, life + 6, 2));
                }
            }
            default -> {
                // AIR: pressure. Shock rings stacked along the line, a few cubes torn off.
                List<Vec3> pts = samples(path, clamp(w * 2.6D, 1.4D, 3.4D));
                int n = pts.size();
                for (int i = 0; i < n; i++) {
                    Vec3 p = pts.get(i);
                    Vec3 dir = i + 1 < n ? pts.get(i + 1).subtract(p) : p.subtract(pts.get(Math.max(0, i - 1)));
                    if (dir.lengthSqr() < 1.0E-6D) {
                        dir = c.look;
                    }
                    Vec3 nrm = dir.normalize();
                    double r1 = clamp(w * (0.7D + 0.25D * i / Math.max(1, n - 1)), 0.25D, 2.2D);
                    int delay = i * Math.min(3, Math.max(1, life / 3)) / Math.max(1, n - 1);
                    AbilityFxClient.later(Math.max(1, delay), () -> MatFx.wave(el, p, nrm, r1 * 0.3D, r1, r1 * 0.3D, 6));
                    if (i == n - 1) {
                        AbilityFxClient.later(Math.max(1, delay), () -> ElementVfx.bits(c.sink, el, p, 1, 0.3D));
                    }
                }
            }
        }
    }
}
