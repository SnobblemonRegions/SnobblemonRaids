package com.cobbleraids.worldboss;

/** The dedicated realm is opt-in by dimension and its unique configured spawn marker. */
final class WorldBossVoidRules {
    static final String DIMENSION="cobbleraids:world_boss_realm";
    static boolean fallen(String dimension,double y,int floor,boolean alive,boolean spectator) {
        return DIMENSION.equals(dimension) && alive && !spectator && Double.isFinite(y) && y<floor-12;
    }
    private WorldBossVoidRules() {}
}
