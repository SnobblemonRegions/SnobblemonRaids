package com.cobbleraids.story;

/**
 * One player's own story fight, as a state machine with no Minecraft in it: a Cleffa lands, stands, is fought, and the fight is won, lost or left.
 *
 * <p>The one rule that matters is that a fight which {@link Rules#cannotBeLost cannot be lost} always ends in a win. The damage a player did is
 * kept from try to try, and every lost try also takes a fixed part off, so the last allowed loss is a win. Every ending is one-way: whatever
 * arrives after it (the battle's own late report, a second fault) changes nothing.
 */
public final class StoryFight {

    public enum Phase { LANDING, WAITING, BATTLE, OVER }

    /** What the caller is told; {@link #id} is the word that crosses the mod border. */
    public enum Result {
        WIN("win"), LOSS("loss"), LEFT("left");

        private final String id;

        Result(String id) { this.id = id; }

        public String id() { return id; }
    }

    /** What the service has to do after a tick. */
    public enum Step { NONE, LANDED, OPEN_BATTLE, CANNOT_OPEN, FINISHED }

    /** How a battle ended, as far as the story cares. */
    public enum BattleEnd { WON, TEAM_FAINTED, STOPPED }

    /**
     * @param health       the health of the whole fight, over every try
     * @param cannotBeLost keep the damage between tries and make sure the last one wins
     * @param lossesToWin  with {@code cannotBeLost}: this loss is reported as a win
     * @param autoTicks    ticks a player stands close before the first battle opens by itself; 0 waits for the click, and so does every later try
     * @param besidePlayer the opponent has no place of its own and stands where the player was: it waits for them there and no further
     */
    public record Rules(float health, boolean cannotBeLost, int lossesToWin, int autoTicks, boolean besidePlayer) {
        public Rules(float health, boolean cannotBeLost, int lossesToWin, int autoTicks) {
            this(health, cannotBeLost, lossesToWin, autoTicks, false);
        }

        /** How far away the player may be while the opponent waits. */
        public double waitingLeash() { return besidePlayer ? BESIDE_LEASH : STANDING_LEASH; }

        public Rules {
            if (!(health >= 1f) || Float.isInfinite(health)) throw new IllegalArgumentException("health must be at least 1, got " + health);
            if (lossesToWin < 1) throw new IllegalArgumentException("lossesToWin must be at least 1, got " + lossesToWin);
            if (autoTicks < 0) throw new IllegalArgumentException("autoTicks must not be negative, got " + autoTicks);
        }
    }

    /** What is kept of a fight that was lost or left, for the next try; {@code fought} is whether a battle was opened at all. */
    public record Saved(float remaining, int losses, boolean fought) {
        public Saved(float remaining, int losses) { this(remaining, losses, true); }
    }

    /**
     * What the service sees of the player this tick. {@code distance} is to the place of the fight, in blocks; {@code inSight} is whether no wall
     * stands between the player and the opponent, wherever the player looks.
     */
    public record Look(boolean online, boolean alive, boolean sameWorld, double distance, boolean hasPokemon, boolean busy, boolean inSight) {
        public Look(boolean online, boolean alive, boolean sameWorld, double distance, boolean hasPokemon, boolean busy) {
            this(online, alive, sameWorld, distance, hasPokemon, busy, true);
        }

        public static final Look OFFLINE = new Look(false, false, false, 0, false, false);
    }

    public static final int LANDING_TICKS = 30;
    /** Before the battle a player may stay this far away: the rock is seen landing from the house. */
    public static final double STANDING_LEASH = 96.0;
    /** An opponent that stands in the middle of somewhere is left behind sooner: the player has walked off, or out of the house. */
    public static final double BESIDE_LEASH = 20.0;
    /** And so it is when a wall has been between the two for this long. */
    public static final int UNSEEN_TICKS = 200;
    /** The same leash a raid has. */
    public static final double BATTLE_LEASH = 48.0;
    /** A battle opens only for a player who is really there. */
    public static final double OPEN_RANGE = 16.0;
    public static final double CLOSE_RANGE = 5.0;

    private final Rules rules;
    private Phase phase;
    private Result result;
    private float remaining;
    private int losses;
    private int phaseTicks;
    private int closeTicks;
    private int unseenTicks;
    private boolean asked;
    private boolean fought;
    private boolean autoOff;

    /**
     * @param saved    what an earlier try left, or null
     * @param standing the opponent already stands there from a lost try: no landing. A fight that was fought before opens its next battle only
     *                 when the player asks
     */
    public StoryFight(Rules rules, Saved saved, boolean standing) {
        this.rules = rules;
        this.phase = standing ? Phase.WAITING : Phase.LANDING;
        this.fought = standing || saved != null && saved.fought();
        this.autoOff = fought;
        boolean keep = saved != null && rules.cannotBeLost();
        this.losses = keep ? Math.max(0, saved.losses()) : 0;
        this.remaining = keep && saved.remaining() > 0f ? Math.min(rules.health(), saved.remaining()) : rules.health();
    }

    public Rules rules() { return rules; }
    public Phase phase() { return phase; }
    /** Null until the fight is over. */
    public Result result() { return result; }
    public float remaining() { return remaining; }
    public int losses() { return losses; }
    public boolean isOver() { return phase == Phase.OVER; }

    /** What the next try starts from, or null when nothing is kept. */
    public Saved saved() {
        return rules.cannotBeLost() && result != Result.WIN ? new Saved(remaining, losses, fought) : null;
    }

    /** The player clicked the opponent. Answered on the next tick; ignored while it is still falling or already fighting. */
    public void ask() {
        if (phase == Phase.WAITING) asked = true;
    }

    public Step tick(Look look) {
        if (phase == Phase.OVER) return Step.NONE;
        if (!look.online()) return leave();
        double leash = phase == Phase.BATTLE ? BATTLE_LEASH : rules.waitingLeash();
        // Written so that a distance that is not a number counts as too far.
        if (!look.sameWorld() || !(look.distance() <= leash)) return leave();
        if (phase == Phase.BATTLE) return look.alive() ? Step.NONE : leave();
        unseenTicks = look.inSight() ? 0 : unseenTicks + 1;
        if (rules.besidePlayer() && unseenTicks >= UNSEEN_TICKS) return leave();
        phaseTicks++;
        if (phase == Phase.LANDING) {
            if (phaseTicks < LANDING_TICKS) return Step.NONE;
            phase = Phase.WAITING;
            phaseTicks = 0;
            return Step.LANDED;
        }
        return waiting(look);
    }

    private Step waiting(Look look) {
        boolean ready = look.alive() && look.hasPokemon() && !look.busy() && look.distance() <= OPEN_RANGE;
        if (asked) {
            asked = false;
            return ready ? Step.OPEN_BATTLE : Step.CANNOT_OPEN;
        }
        if (!ready || autoOff) {
            closeTicks = 0;
            return Step.NONE;
        }
        if (look.distance() > CLOSE_RANGE || rules.autoTicks() == 0) {
            closeTicks = 0;
            return Step.NONE;
        }
        return ++closeTicks >= rules.autoTicks() ? Step.OPEN_BATTLE : Step.NONE;
    }

    /** The battle asked for by {@link Step#OPEN_BATTLE} is running. */
    public void opened() {
        if (phase != Phase.WAITING) return;
        phase = Phase.BATTLE;
        phaseTicks = 0;
        fought = true;
    }

    /** It could not start. From here only a click tries again, so a reason that stays is told once and not every few seconds. */
    public void openFailed() {
        closeTicks = 0;
        autoOff = true;
    }

    /** A hit landed in the running battle. */
    public void damage(float applied) {
        if (phase != Phase.BATTLE || !(applied > 0f)) return;
        remaining = Math.max(0f, remaining - applied);
        if (remaining <= 0.01f) remaining = 0f;
    }

    public void battleEnded(BattleEnd end) {
        if (phase != Phase.BATTLE) return;
        switch (end) {
            case WON -> {
                remaining = 0f;
                over(Result.WIN);
            }
            case STOPPED -> leave();
            case TEAM_FAINTED -> {
                losses++;
                if (rules.cannotBeLost()) {
                    float allowed = rules.health() * Math.max(0, rules.lossesToWin() - losses) / rules.lossesToWin();
                    remaining = Math.min(remaining, allowed);
                    if (remaining <= 0.01f) remaining = 0f;
                }
                over(remaining <= 0f ? Result.WIN : Result.LOSS);
            }
        }
    }

    /** Ends the fight from outside: skip, staff, server stop, a fault. An opponent already beaten stays beaten. */
    public Step leave() {
        if (phase == Phase.OVER) return Step.NONE;
        over(remaining <= 0f ? Result.WIN : Result.LEFT);
        return Step.FINISHED;
    }

    private void over(Result how) {
        phase = Phase.OVER;
        result = how;
    }
}
