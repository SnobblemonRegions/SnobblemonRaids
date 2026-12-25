package com.cobbleraids.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FinaleShowTest {

    private static FinaleShow beat(String beat, int round) { return new FinaleShow(beat, round, 1000, 500, 0L); }
    private static FinaleShow beat(String beat, int round, long since) { return new FinaleShow(beat, round, 1000, 500, since); }

    @Test
    @DisplayName("the contract's own JSON is read, with the bar in points")
    void reads() {
        FinaleShow show = FinaleShow.parse("{\"beat\":\"round\",\"round\":2,\"since\":1,\"endsAt\":2,\"bar\":0.62,\"pushed\":false,\"again\":false,"
                + "\"fast\":false,\"lit\":[1,2,4],\"ending\":\"shattered\",\"fighters\":12,\"carriers\":5,\"size\":1000.5,\"left\":620.25}");
        assertEquals(new FinaleShow("round", 2, 1000.5, 620.25, 1L), show);
        assertTrue(show.running() && show.quiet() && show.inRound() && show.mayJoin());
    }

    @Test
    @DisplayName("without size and left, the size comes from the bar's formula and the share")
    void estimates() {
        FinaleShow show = FinaleShow.parse("{\"beat\":\"round\",\"round\":3,\"bar\":0.5,\"fighters\":10,\"carriers\":2}");
        assertEquals(2.4 * (10 * 1700 + 2 * 1050), show.size(), 0.01);
        assertEquals(show.size() / 2, show.left(), 0.01);
        assertTrue(FinaleShow.parse("{\"beat\":\"round\",\"round\":1}").size() >= 1);
    }

    @Test
    @DisplayName("what cannot be read is no show")
    void unreadable() {
        for (String json : new String[] {null, "", "{}", "[]", "nonsense", "{\"beat\":null}", "{\"beat\":\"\"}", "{\"beat\":{}}",
                "{\"beat\":\"round\",\"round\":\"two\"}"}) {
            assertEquals(FinaleShow.NONE, FinaleShow.parse(json), json);
        }
        assertFalse(FinaleShow.NONE.running());
    }

    @Test
    @DisplayName("bosses are held back from the doors on, announcements from the gathering on, and nothing after the show")
    void beats() {
        assertTrue(beat("doors", 0).running());
        assertFalse(beat("doors", 0).quiet());
        assertFalse(beat("doors", 0).mayJoin());
        for (String name : new String[] {"gather", "keepers", "still", "ending", "party"}) assertTrue(beat(name, 0).quiet(), name);
        assertFalse(beat("done", 0).running());
        assertFalse(beat("done", 0).quiet());
        assertFalse(beat("still", 3).inRound());
        assertFalse(beat("still", 3).mayJoin());
    }

    @Test
    @DisplayName("a round ends at the first answer that says so, and the next begins in the same look")
    void watch() {
        RoundWatch watch = new RoundWatch();
        assertTrue(watch.see(beat("doors", 0), 0).showBegan());
        assertEquals(new RoundWatch.Change(false, false, false, false), watch.see(beat("gather", 0), 1));
        assertEquals(new RoundWatch.Change(false, false, true, false), watch.see(beat("round", 1), 2));
        assertEquals(new RoundWatch.Change(false, false, false, false), watch.see(beat("round", 1), 3));
        assertEquals(new RoundWatch.Change(false, true, true, false), watch.see(beat("round", 2), 4));
        assertEquals(new RoundWatch.Change(false, true, false, false), watch.see(beat("still", 2), 5));
        assertEquals(new RoundWatch.Change(false, false, false, true), watch.see(beat("done", 0), 6));
        assertEquals(new RoundWatch.Change(false, false, false, false), watch.see(FinaleShow.NONE, 7));
    }

    @Test
    @DisplayName("staff stop the show in a round: the battles end at once")
    void stopped() {
        RoundWatch watch = new RoundWatch();
        assertEquals(new RoundWatch.Change(true, false, true, false), watch.see(beat("round", 1), 0));
        assertEquals(new RoundWatch.Change(false, true, false, true), watch.see(beat("done", 0), 1));
    }

    @Test
    @DisplayName("one failed read ends nothing, but an AscensionLib that stays silent ends every battle")
    void silence() {
        RoundWatch watch = new RoundWatch();
        watch.see(beat("round", 1), 0);
        assertFalse(watch.see(FinaleShow.NONE, 100).roundEnded());
        assertTrue(watch.show().inRound());
        assertFalse(watch.see(beat("round", 1), 200).roundBegan(), "the same round goes on");
        assertFalse(watch.see(FinaleShow.NONE, 5_000).roundEnded(), "the patience starts again");
        assertEquals(new RoundWatch.Change(false, true, false, true), watch.see(FinaleShow.NONE, 5_000 + RoundWatch.PATIENCE_MILLIS));
    }

    @Test
    @DisplayName("staff stop a show and open the next in the same moment, so its end is never told: a new show all the same")
    void nextShowAtOnce() {
        for (FinaleShow last : new FinaleShow[] {beat("gather", 0, 5), beat("keepers", 0, 5), beat("round", 1, 5), beat("round", 3, 5),
                beat("still", 0, 5), beat("ending", 0, 5), beat("party", 0, 5)}) {
            RoundWatch watch = new RoundWatch();
            watch.see(last, 5);
            assertEquals(new RoundWatch.Change(true, last.inRound(), false, false), watch.see(beat("doors", 0, 9), 9), last.beat());
        }
        RoundWatch watch = new RoundWatch();
        watch.see(beat("round", 2, 5), 5);
        assertEquals(new RoundWatch.Change(true, true, true, false), watch.see(beat("round", 1, 9), 9), "back to an earlier round");
        assertEquals(new RoundWatch.Change(true, true, true, false), watch.see(beat("round", 1, 12), 12), "the same round, begun again");
        assertEquals(new RoundWatch.Change(false, false, false, false), watch.see(beat("round", 1, 12), 13));
    }

    @Test
    @DisplayName("one show played to its end is one show")
    void oneShow() {
        RoundWatch watch = new RoundWatch();
        String[] beats = {"doors", "gather", "keepers", "round", "round", "round", "still", "ending", "party", "done"};
        int begun = 0;
        for (int i = 0; i < beats.length; i++) {
            if (watch.see(beat(beats[i], beats[i].equals("round") ? i - 2 : 0, 10 + i), i).showBegan()) begun++;
        }
        assertEquals(1, begun);
        assertFalse(beat("somewhere", 0, 3).isAnotherShowThan(beat("party", 0, 2)), "a part that is not known says nothing");
    }

    @Test
    @DisplayName("the yes and the count of battles of the show before are gone when the next begins")
    void yesIsForOneShow() {
        RoundWatch watch = new RoundWatch();
        StarTurns turns = new StarTurns(2);
        java.util.UUID player = java.util.UUID.randomUUID();
        watch.see(beat("round", 1, 1), 1);
        turns.join(player);
        assertEquals(java.util.List.of(player), turns.next(id -> true, 1, 1));
        turns.opened(player, 1);
        if (watch.see(beat("doors", 0, 2), 2).showBegan()) turns.clear();
        if (watch.see(beat("round", 1, 3), 3).roundBegan()) turns.newRound();
        assertFalse(turns.inLine(player));
        assertEquals(0, turns.battles(player));
        assertEquals(java.util.List.of(), turns.next(id -> true, 3, 1));
    }

    @Test
    @DisplayName("the star is for one player, never spawns, has no time limit, may be left and pays nothing")
    void definition() throws Exception {
        try (var in = getClass().getResourceAsStream("/data/cobbleraids/raids/star_finale_minior.json")) {
            assertNotNull(in);
            JsonObject star = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(star.getAsJsonObject("spawn").get("enabled").getAsBoolean());
            assertEquals(1, star.getAsJsonObject("recruitment").get("max_players").getAsInt());
            assertEquals(0, star.get("time_limit_seconds").getAsInt());
            assertTrue(star.get("allow_flee").getAsBoolean());
            assertEquals(100, star.get("level").getAsInt());
            assertEquals("illuminate", star.getAsJsonObject("traits").get("ability").getAsString(), "Shields Down changes the form in battle");
            assertEquals("{\"choices\":{\"all\":{}}}", star.get("rewards").toString());
        }
    }
}
