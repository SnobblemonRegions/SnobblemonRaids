package com.cobbleraids.celestialboss;

import com.cobbleraids.worldboss.WorldBossBorder;
import java.util.ArrayList;
import java.util.List;

/**
 * The shapes of a meteor's celestial effects, free of Minecraft so they can be tested: the falling meteor and its impact, the
 * constellation crown over the crater, the comets circling it, the stardust rising from it, the stars on the zone's edge and the burst
 * when it is beaten. Every frame is worked out from the boss's place and the time alone, so nothing has to be stored.
 *
 * <p>A frame is two lists. {@link Sprite}s are the things that have a shape (the rock, the stars, the shockwave): each keeps its id from
 * frame to frame so it can glide. {@link Mote}s are loose particles (trails, sparks, dust), one packet each. All places are relative to
 * the boss's feet.
 */
public final class MeteorSky {

    /** What a mote is drawn with; the Minecraft layer picks the particle. */
    public enum Kind { GOLD, WHITE, PALE, STARDUST, FIRE, SMOKE, FLASH, SPARK }

    /** Which of the meteor's own pictures a sprite shows ({@code tools/meteor_art.py}); {@code RING} lies flat on the ground. */
    public enum Look { ROCK, STAR_GOLD, STAR_BLUE, MOTE, RING }

    /** One picture in the sky or on the ground, {@code size} blocks across. The same {@code id} is the same object in the next frame. */
    public record Sprite(int id, Look look, double x, double y, double z, double size) {}

    /**
     * One particle packet. With {@code count} 0 the particle moves along (dx, dy, dz) at {@code speed}; otherwise {@code count} particles
     * are scattered by (dx, dy, dz), as in vanilla's particle packet.
     */
    public record Mote(Kind kind, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {}

    /** Game ticks the meteor takes to fall, and how long the shockwave and ejecta last after it lands. */
    public static final int FALL_TICKS = 50;
    public static final int IMPACT_TICKS = 24;
    /** The frames are drawn every this many game ticks. */
    public static final int EVERY = 2;

    static final double FALL_X = 34.0;
    static final double FALL_Y = 70.0;
    static final double FALL_Z = 22.0;
    static final double CROWN_RADIUS = 8.0;
    static final double CROWN_HEIGHT = 13.0;
    static final int CROWN_STARS = 7;
    static final int COMETS = 3;
    static final int NOVA_POINTS = 120;
    /** How long the burst's shockwave and flare last, and how long the constellation takes to open after the strike. */
    public static final int NOVA_TICKS = 30;
    static final int OPEN_TICKS = 24;

    private static final int ROCK_ID = 0;
    private static final int TAIL_ID = 1;
    private static final int RING_ID = 10;
    private static final int FLARE_ID = 11;
    private static final int STAR_ID = 20;
    private static final int LINE_ID = 30;
    private static final int COMET_ID = 60;
    private static final int COMET_TAIL_ID = 63;

    private MeteorSky() {}

    /** True while the boss is new enough that the meteor is still falling or its impact still spreading. */
    public static boolean arriving(long age) {
        return age >= 0 && age < FALL_TICKS + IMPACT_TICKS;
    }

    /** The meteor in the air, then the shockwave and ejecta where it struck. Empty once {@link #arriving} is over. */
    public static List<Mote> arrival(long age) {
        List<Mote> out = new ArrayList<>();
        if (!arriving(age)) return out;
        if (age < FALL_TICKS) {
            fall(out, age);
        } else {
            impact(out, age - FALL_TICKS);
        }
        return out;
    }

    private static void fall(List<Mote> out, long age) {
        double[] head = meteorAt(age);
        out.add(new Mote(Kind.FIRE, head[0], head[1], head[2], 14, 0.9, 0.9, 0.9, 0.02));
        out.add(new Mote(Kind.WHITE, head[0], head[1], head[2], 8, 1.6, 1.6, 1.6, 0.0));
        // the trail left behind: further back is older, thinner and cooler
        for (int i = 1; i <= 9; i++) {
            double[] at = meteorAt(Math.max(0.0, age - i * 0.9));
            Kind kind = i <= 3 ? Kind.FIRE : i <= 6 ? Kind.STARDUST : Kind.SMOKE;
            out.add(new Mote(kind, at[0], at[1], at[2], i <= 6 ? 4 : 2, 0.2 * i, 0.2 * i, 0.2 * i, 0.01));
        }
    }

    /** Where the meteor's head is {@code age} ticks into its fall: it speeds up, and lands exactly on the boss's feet. */
    static double[] meteorAt(double age) {
        double t = Math.min(1.0, Math.max(0.0, age / FALL_TICKS));
        double left = 1.0 - t * t;
        return new double[] {FALL_X * left, FALL_Y * left, FALL_Z * left};
    }

    private static void impact(List<Mote> out, long age) {
        if (age == 0) {
            out.add(new Mote(Kind.FLASH, 0, 1.5, 0, 3, 1.5, 0.5, 1.5, 0));
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI * 2 / 48;
                double up = 0.35 + 0.5 * hash(i);
                out.add(new Mote(Kind.SPARK, 0, 0.6, 0, 0, Math.cos(a) * 0.5, up, Math.sin(a) * 0.5, 0.7 + 0.5 * hash(i + 99)));
            }
        }
        double radius = 1.5 + age * 0.65;
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI * 2 / 20 + age * 0.03;
            out.add(new Mote(Kind.STARDUST, Math.cos(a) * radius, 0.25, Math.sin(a) * radius, 0, 0, 0.02, 0, 1));
        }
        out.add(new Mote(Kind.SMOKE, 0, 0.5, 0, 4, 1.6, 0.3, 1.6, 0.03));
    }

    /**
     * One frame's loose particles around the standing meteor: the comets' trails and stardust rising out of the crater. A boss that is
     * nearly beaten ({@code agitated}) sheds fire from its comets.
     *
     * @param age ticks since the boss appeared
     */
    public static List<Mote> standing(long age, boolean agitated) {
        List<Mote> out = new ArrayList<>();
        long frame = age / EVERY;
        for (int i = 0; i < COMETS; i++) {
            double[] at = cometAt(i, age, 0, agitated);
            out.add(new Mote(agitated ? Kind.FIRE : Kind.STARDUST, at[0], at[1], at[2], 1, 0.08, 0.08, 0.08, 0));
        }
        for (int i = 0; i < 3; i++) {
            long seed = frame * 31 + i;
            double a = hash(seed) * Math.PI * 2;
            double r = 1.0 + 4.5 * hash(seed + 7);
            out.add(new Mote(Kind.STARDUST, Math.cos(a) * r, 0.2 + hash(seed + 13) * 0.6, Math.sin(a) * r, 0, 0, 1, 0, 0.03 + 0.05 * hash(seed + 3)));
        }
        return out;
    }

    /** Where comet {@code i} is, {@code behind} radians back along its tilted orbit; twice as fast when the boss is nearly beaten. */
    static double[] cometAt(int i, long age, double behind, boolean agitated) {
        double angle = age * (agitated ? 0.11 : 0.055) + i * Math.PI * 2 / COMETS - behind;
        double radius = 6.5 + i * 0.8;
        double tilt = 0.45 + 0.2 * i;
        double lean = i * Math.PI / COMETS;
        return new double[] {Math.cos(angle) * radius, 4.0 + Math.sin(angle - lean) * radius * tilt * 0.5, Math.sin(angle) * radius};
    }

    /**
     * The shaped things in one frame: the rock and its glowing tail while it falls, the shockwave and flare where it strikes, then a
     * seven-pointed constellation turning slowly overhead with three comets circling under it.
     *
     * @param height how high above the boss's feet the constellation turns
     * @param spread how far the constellation and comets are pushed out, to clear a wide boss (1 is as drawn)
     */
    public static List<Sprite> sprites(long age, double height, double spread, boolean agitated) {
        List<Sprite> out = new ArrayList<>();
        if (age < 0) return out;
        if (age < FALL_TICKS) {
            double[] head = meteorAt(age);
            out.add(new Sprite(ROCK_ID, Look.ROCK, head[0], head[1], head[2], 20.0));
            for (int i = 1; i <= 6; i++) {
                double[] at = meteorAt(Math.max(0.0, age - i * 1.4));
                out.add(new Sprite(TAIL_ID + i - 1, i <= 4 ? Look.STAR_GOLD : Look.MOTE, at[0], at[1], at[2], 10.0 - i * 1.3));
            }
            return out;
        }
        long landed = age - FALL_TICKS;
        if (landed < IMPACT_TICKS) {
            double t = (double) landed / IMPACT_TICKS;
            out.add(new Sprite(RING_ID, Look.RING, 0, 0.15, 0, 4.0 + 38.0 * Math.sqrt(t)));
            out.add(new Sprite(FLARE_ID, Look.STAR_GOLD, 0, 2.5, 0, 0.5 + 20.0 * (1.0 - t)));
        }
        double open = Math.min(1.0, (double) landed / OPEN_TICKS);
        double turn = age * Math.PI * 2 / 900.0;   // once in 45 seconds
        double[][] stars = new double[CROWN_STARS][];
        for (int i = 0; i < CROWN_STARS; i++) {
            double a = turn + i * Math.PI * 2 / CROWN_STARS;
            double r = CROWN_RADIUS * spread * open;
            stars[i] = new double[] {Math.cos(a) * r, height + Math.sin(age * 0.04 + i * 1.7) * 0.35, Math.sin(a) * r};
        }
        long bright = (age / 16) % CROWN_STARS;   // one star in turn flares
        for (int i = 0; i < CROWN_STARS; i++) {
            double[] p = stars[i];
            out.add(new Sprite(STAR_ID + i, i % 3 == 0 ? Look.STAR_BLUE : Look.STAR_GOLD, p[0], p[1], p[2], open * (i == bright ? 7.0 : 4.6)));
        }
        // the constellation's lines: each star joined to the one two along, four motes to a line, which leaves the middle open
        for (int i = 0; i < CROWN_STARS; i++) {
            double[] a = stars[i];
            double[] b = stars[(i + 2) % CROWN_STARS];
            for (int k = 0; k < 4; k++) {
                double t = (k + 1) / 5.0;
                out.add(new Sprite(LINE_ID + i * 4 + k, Look.MOTE, mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t), open * 1.2));
            }
        }
        for (int i = 0; i < COMETS; i++) {
            double[] head = cometAt(i, age, 0, agitated);
            out.add(new Sprite(COMET_ID + i, agitated ? Look.STAR_GOLD : Look.STAR_BLUE, head[0] * spread, head[1], head[2] * spread, open * 3.8));
            for (int k = 0; k < 2; k++) {
                double[] tail = cometAt(i, age, 0.17 * (k + 1), agitated);
                out.add(new Sprite(COMET_TAIL_ID + i * 2 + k, Look.MOTE, tail[0] * spread, tail[1], tail[2] * spread, open * (2.2 - 0.6 * k)));
            }
        }
        return out;
    }

    /** The burst's shockwave and flare, {@code age} ticks after the meteor was beaten; empty once {@link #NOVA_TICKS} have passed. */
    public static List<Sprite> novaSprites(long age) {
        if (age < 0 || age >= NOVA_TICKS) return List.of();
        double t = (double) age / NOVA_TICKS;
        return List.of(new Sprite(RING_ID, Look.RING, 0, 0.15, 0, 4.0 + 44.0 * Math.sqrt(t)),
                new Sprite(FLARE_ID, Look.STAR_GOLD, 0, 5.0, 0, 0.5 + 28.0 * (1.0 - t) * Math.min(1.0, (age + 1) / 4.0)));
    }

    /**
     * Stars along the zone's edge: one per column, at a height that changes from frame to frame, so the edge shimmers rather than walls
     * the view off. Every third column is drawn each frame.
     *
     * @param columns the (x, z) of the edge near a viewer, relative to the boss ({@code WorldBossBorder.columns})
     */
    public static List<Mote> edge(long age, List<double[]> columns) {
        List<Mote> out = new ArrayList<>();
        long frame = age / 8;
        for (int i = (int) (frame % 3); i < columns.size(); i += 3) {
            double[] c = columns.get(i);
            long seed = frame * 977 + i;
            double y = 0.4 + hash(seed) * 7.0;
            Kind kind = hash(seed + 5) < 0.6 ? Kind.GOLD : Kind.WHITE;
            out.add(new Mote(kind, c[0] + (hash(seed + 1) - 0.5) * 2.0, y, c[1] + (hash(seed + 2) - 0.5) * 2.0, 2, 0.08, 0.25, 0.08, 0));
        }
        return out;
    }

    /** The meteor beaten: a flash and a sphere of sparks bursting outward from above the crater. */
    public static List<Mote> nova() {
        List<Mote> out = new ArrayList<>();
        double y = 3.0;
        out.add(new Mote(Kind.FLASH, 0, y, 0, 4, 1.0, 1.0, 1.0, 0));
        double golden = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < NOVA_POINTS; i++) {
            double vy = 1.0 - 2.0 * (i + 0.5) / NOVA_POINTS;
            double ring = Math.sqrt(1.0 - vy * vy);
            double a = i * golden;
            Kind kind = i % 3 == 0 ? Kind.STARDUST : Kind.SPARK;
            out.add(new Mote(kind, 0, y, 0, 0, Math.cos(a) * ring, vy, Math.sin(a) * ring, kind == Kind.SPARK ? 0.9 : 0.45));
        }
        return out;
    }

    /** A small starburst round a player who crosses the zone's edge, relative to that player's feet. */
    public static List<Mote> crossing() {
        List<Mote> out = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            out.add(new Mote(Kind.STARDUST, Math.cos(a) * 0.9, 0.2, Math.sin(a) * 0.9, 0, 0, 1, 0, 0.09));
        }
        out.add(new Mote(Kind.WHITE, 0, 1.2, 0, 14, 0.6, 0.8, 0.6, 0));
        return out;
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** A steady value in [0, 1) for a seed, so a frame is the same however often it is asked for. */
    static double hash(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }
}
