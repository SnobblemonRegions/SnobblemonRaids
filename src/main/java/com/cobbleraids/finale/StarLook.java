package com.cobbleraids.finale;

/**
 * What the star looks like in a round: a Minior in its shell of rock in the first two, and in the last the shell is gone and the core shines. Pure.
 *
 * <p>The two looks are two forms with other stats, and the show's bar must not run faster because of a look. So the core is given what it lacks:
 * twice its defences plus {@link #coreGuardIv} plus a quarter of {@link #coreGuardEv} is exactly what the shell has. Its attacks, higher by
 * nature, are kept as low as a Pokemon's can be.
 *
 * @param properties what Cobblemon calls it: the shell and the colour are features of the species
 * @param core       whether the shell is gone
 * @param guardIv    the IV of both defences
 * @param guardEv    the EVs of both defences
 * @param strikeIv   the IV of both attacks and the speed
 */
record StarLook(String properties, boolean core, int guardIv, int guardEv, int strikeIv) {

    /** Of the species' own size, which is three quarters of a block: about two blocks and a quarter. */
    static final float SCALE = 3f;

    private static final StarLook SHELL = new StarLook("meteor_shield=meteor core_color=yellow", false, 14, 0, 14);
    private static final StarLook CORE = new StarLook("meteor_shield=core core_color=yellow", true, 31, 252, 0);

    static StarLook of(int round) { return round >= 3 ? CORE : SHELL; }
}
