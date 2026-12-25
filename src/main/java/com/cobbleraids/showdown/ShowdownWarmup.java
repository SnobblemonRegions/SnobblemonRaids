package com.cobbleraids.showdown;

import com.cobbleraids.RaidLog;
import com.cobbleraids.battle.RaidBattleType;
import com.cobbleraids.raid.SeasonLink;
import com.cobblemon.mod.common.battles.BattleFormat;
import com.cobblemon.mod.common.battles.runner.ShowdownService;
import java.util.Collections;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;

/**
 * Opens and throws away a raid battle inside the simulator. The very first battle after a server start takes a second or more, because the
 * simulator reads its data and compiles its code only then; the next ones take 25 to 50 ms. Before many battles open at once somebody has to be the
 * first, and here it is nobody. No player, Pokemon or Cobblemon battle has a part in it: the answers go to an empty receiver. Server thread, like
 * every battle.
 *
 * <p>The simulator's context is reached by reflection, because its library is not on this mod's compile path.
 */
public final class ShowdownWarmup {

    private static final String ID = "cobbleraids-warmup";

    /** The first battle is the dear one; the next few let the simulator compile what it runs again and again. */
    static final int TIMES = 5;
    private static final int SECOND = 20;

    private static int done;
    private static int ticks;
    private static long millis;

    private ShowdownWarmup() {}

    /**
     * Warms the simulator up once for each server run, for the season's story fights: they open one by one, in the middle of an ordinary evening,
     * and the first would hold the server for half a second. A warm-up holds it just as long and cannot be cut in pieces, so it only runs while
     * nobody is online, which is the first tick after a start.
     */
    public static void tick(MinecraftServer server) {
        if (done >= TIMES) return;
        if (!due(done, ticks++, server.getPlayerCount(), ShowdownIntegrationInstaller::isReady, SeasonLink::on)) return;
        done++;
        long started = System.nanoTime();
        once();
        millis += (System.nanoTime() - started) / 1_000_000L;
        if (done == TIMES) RaidLog.info("The simulator is warm for the season's battles: {} ms, while nobody was online", millis);
    }

    /** One battle a tick once it has begun; before that the season is asked once a second, as AscensionLib may open its store later than this. */
    static boolean due(int done, int tick, int players, BooleanSupplier ready, BooleanSupplier season) {
        return done < TIMES && players == 0 && (done > 0 || tick % SECOND == 0) && ready.getAsBoolean() && season.getAsBoolean();
    }

    /** One throwaway battle. Never throws; a failure is told in the log and costs nothing but the warmth. */
    public static void once() {
        if (!ShowdownIntegrationInstaller.isReady()) return;
        try {
            String format = new BattleFormat("cobblemon", RaidBattleType.INSTANCE, Collections.emptySet(), 9, 0).toFormatJSON();
            Object service = ShowdownService.Companion.getService();
            Object context = service.getClass().getMethod("getContext").invoke(service);
            Object answer = context.getClass().getMethod("eval", String.class, CharSequence.class).invoke(context, "js", script(format));
            String problem = String.valueOf(answer);
            if (!problem.isEmpty()) RaidLog.warn("The simulator's warm-up battle had a problem: {}", problem);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            RaidLog.warn("The simulator could not be warmed up; the first battle opens slowly", ex);
        }
    }

    /** JavaScript that opens a battle and ends it, and says what went wrong, or nothing. The functions are those of Cobblemon's own index.js. */
    static String script(String format) {
        return "(function () { var said = ''; var nobody = {sendFromShowdown: function () {}, log: function (text) { said += text; }};"
                + " try { startBattle(nobody, '" + ID + "', ["
                + quoted(">start { \"format\": " + format + " }") + ", "
                + quoted(">player p1 {\"name\":\"warm\",\"team\":\"" + team("snorlax", "thickfat", "tackle,bodyslam", 1) + "\"}") + ", "
                + quoted(">player p2 {\"name\":\"up\",\"team\":\"" + team("miniormeteor", "illuminate", "swift,rockthrow", 2) + "\"}") + ", "
                + quoted(">p1 team 1") + ", " + quoted(">p2 team 1") + "]);"
                + " } catch (problem) { said += problem; }"
                + " try { endBattle('" + ID + "'); } catch (problem) { said += problem; } return said; })()";
    }

    /** One Pokemon as Cobblemon packs it (BattleRegistry.packTeam). */
    private static String team(String species, String ability, String moves, int number) {
        return species + "||00000000-0000-0000-0000-00000000000" + number + "|60||-1||" + ability + "|" + moves
                + "|20/20,15/15|hardy|0,0,0,0,0,0|N|31,31,31,31,31,31||25|50,pokeball,,,10,rock,";
    }

    private static String quoted(String text) { return "'" + text.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ") + "'"; }
}
