package com.cobbleraids.story;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cobbleraids.story.StoryFight.BattleEnd;
import com.cobbleraids.story.StoryFight.Look;
import com.cobbleraids.story.StoryFight.Phase;
import com.cobbleraids.story.StoryFight.Result;
import com.cobbleraids.story.StoryFight.Rules;
import com.cobbleraids.story.StoryFight.Saved;
import com.cobbleraids.story.StoryFight.Step;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StoryFightTest {

    private static final Rules KIND = new Rules(48f, true, 3, 200);
    private static final Rules FAIR = new Rules(48f, false, 3, 200);
    private static final Look BESIDE = new Look(true, true, true, 3, true, false);

    private static Look at(double distance) { return new Look(true, true, true, distance, true, false); }

    private static StoryFight landed(Rules rules, Saved saved) {
        StoryFight fight = new StoryFight(rules, saved, false);
        for (int i = 1; i < StoryFight.LANDING_TICKS; i++) assertEquals(Step.NONE, fight.tick(at(40)));
        assertEquals(Step.LANDED, fight.tick(at(40)));
        assertEquals(Phase.WAITING, fight.phase());
        return fight;
    }

    private static StoryFight fighting(Rules rules, Saved saved) {
        StoryFight fight = landed(rules, saved);
        fight.ask();
        assertEquals(Step.OPEN_BATTLE, fight.tick(BESIDE));
        fight.opened();
        assertEquals(Phase.BATTLE, fight.phase());
        return fight;
    }

    @Test
    @DisplayName("lands, waits for the click, is fought and won")
    void theOrdinaryWay() {
        StoryFight fight = fighting(KIND, null);
        fight.damage(20f);
        fight.damage(28f);
        fight.battleEnded(BattleEnd.WON);
        assertEquals(Result.WIN, fight.result());
        assertEquals("win", fight.result().id());
        assertNull(fight.saved());
    }

    @Test
    @DisplayName("a click while it still falls does nothing")
    void clickInTheAir() {
        StoryFight fight = new StoryFight(KIND, null, false);
        fight.ask();
        for (int i = 0; i < StoryFight.LANDING_TICKS; i++) assertFalse(fight.tick(BESIDE) == Step.OPEN_BATTLE);
        assertEquals(Step.NONE, fight.tick(BESIDE));
    }

    @Test
    @DisplayName("standing beside it opens the battle by itself, walking away starts the count again")
    void opensByItself() {
        StoryFight fight = landed(KIND, null);
        for (int i = 0; i < 199; i++) assertEquals(Step.NONE, fight.tick(BESIDE));
        assertEquals(Step.NONE, fight.tick(at(9)));
        for (int i = 0; i < 199; i++) assertEquals(Step.NONE, fight.tick(BESIDE));
        assertEquals(Step.OPEN_BATTLE, fight.tick(BESIDE));
    }

    @Test
    @DisplayName("no Pokemon yet: it waits, a click is answered, and it opens once there is one")
    void noPokemonYet() {
        Look empty = new Look(true, true, true, 3, false, false);
        StoryFight fight = landed(KIND, null);
        for (int i = 0; i < 5000; i++) assertEquals(Step.NONE, fight.tick(empty));
        fight.ask();
        assertEquals(Step.CANNOT_OPEN, fight.tick(empty));
        assertEquals(Step.NONE, fight.tick(empty));
        fight.ask();
        assertEquals(Step.OPEN_BATTLE, fight.tick(BESIDE));
    }

    @Test
    @DisplayName("a player in another battle, dead or far away does not get one opened over it")
    void notReady() {
        StoryFight fight = landed(KIND, null);
        Look[] looks = {new Look(true, true, true, 3, true, true), new Look(true, false, true, 3, true, false), at(17)};
        for (Look look : looks) {
            for (int i = 0; i < 400; i++) assertEquals(Step.NONE, fight.tick(look));
            fight.ask();
            assertEquals(Step.CANNOT_OPEN, fight.tick(look));
        }
    }

    @Test
    @DisplayName("a battle that cannot start is tried again by a click only")
    void openFailed() {
        StoryFight fight = landed(KIND, null);
        fight.ask();
        assertEquals(Step.OPEN_BATTLE, fight.tick(BESIDE));
        fight.openFailed();
        for (int i = 0; i < 1000; i++) assertEquals(Step.NONE, fight.tick(BESIDE));
        fight.ask();
        assertEquals(Step.OPEN_BATTLE, fight.tick(BESIDE));
    }

    @Test
    @DisplayName("the team faints: the damage stays, and the next try stands there and waits for the click")
    void faintedTeamKeepsTheDamage() {
        StoryFight first = fighting(KIND, null);
        first.damage(30f);
        first.battleEnded(BattleEnd.TEAM_FAINTED);
        assertEquals(Result.LOSS, first.result());
        assertEquals(new Saved(18f, 1), first.saved());

        StoryFight second = new StoryFight(KIND, first.saved(), true);
        assertEquals(18f, second.remaining());
        assertEquals(Phase.WAITING, second.phase());
        waitsForTheClick(second);
    }

    /** Ten minutes beside it open nothing and end nothing. */
    private static void waitsForTheClick(StoryFight fight) {
        for (int i = 0; i < 12_000; i++) assertEquals(Step.NONE, fight.tick(BESIDE));
        assertEquals(Phase.WAITING, fight.phase());
        fight.ask();
        assertEquals(Step.OPEN_BATTLE, fight.tick(BESIDE));
    }

    @Test
    @DisplayName("a battle that was left also waits for the click when it lands again")
    void leftBattleWaits() {
        StoryFight first = fighting(KIND, null);
        first.leave();
        assertEquals(new Saved(48f, 0, true), first.saved());
        waitsForTheClick(landed(KIND, first.saved()));

        // and still does when that second try is left before a battle
        StoryFight second = landed(KIND, first.saved());
        second.leave();
        waitsForTheClick(landed(KIND, second.saved()));
    }

    @Test
    @DisplayName("left before any battle, the next landing is a first try again and opens by itself")
    void leftBeforeTheBattle() {
        StoryFight first = landed(KIND, null);
        first.leave();
        assertEquals(new Saved(48f, 0, false), first.saved());
        StoryFight second = landed(KIND, first.saved());
        for (int i = 0; i < 199; i++) assertEquals(Step.NONE, second.tick(BESIDE));
        assertEquals(Step.OPEN_BATTLE, second.tick(BESIDE));
    }

    @Test
    @DisplayName("a retry that waits is left behind like a first try")
    void leavingARetry() {
        StoryFight crater = new StoryFight(KIND, new Saved(18f, 1), true);
        assertEquals(Step.NONE, crater.tick(at(96)));
        assertEquals(Step.FINISHED, crater.tick(at(96.1)));
        assertEquals(Result.LEFT, crater.result());
        assertEquals(new Saved(18f, 1), crater.saved());

        StoryFight room = new StoryFight(new Rules(48f, true, 3, 0, true), new Saved(18f, 1), true);
        Look wall = new Look(true, true, true, 6, true, false, false);
        for (int i = 1; i < StoryFight.UNSEEN_TICKS; i++) assertEquals(Step.NONE, room.tick(wall));
        assertEquals(Step.FINISHED, room.tick(wall));
        assertEquals(Result.LEFT, room.result());
    }

    @Test
    @DisplayName("nobody can lose it for good, not even without a single hit")
    void cannotBeLost() {
        Saved saved = null;
        for (int loss = 1; loss <= 3; loss++) {
            StoryFight fight = fighting(KIND, saved);
            fight.battleEnded(BattleEnd.TEAM_FAINTED);
            assertEquals(loss == 3 ? Result.WIN : Result.LOSS, fight.result(), "loss " + loss);
            saved = fight.saved();
        }
        assertNull(saved);
    }

    @Test
    @DisplayName("an ordinary fight can be lost, again and again, and keeps nothing")
    void fairFight() {
        for (int i = 0; i < 5; i++) {
            StoryFight fight = fighting(FAIR, new Saved(1f, 2));
            assertEquals(48f, fight.remaining());
            fight.damage(40f);
            fight.battleEnded(BattleEnd.TEAM_FAINTED);
            assertEquals(Result.LOSS, fight.result());
            assertNull(fight.saved());
        }
    }

    @Test
    @DisplayName("logout, another world, walking off and death all leave the battle and keep the damage")
    void leavingTheBattle() {
        Look[] gone = {Look.OFFLINE, new Look(true, true, false, 3, true, true), at(48.1), at(Double.NaN),
                new Look(true, false, true, 3, true, true)};
        for (Look look : gone) {
            StoryFight fight = fighting(KIND, null);
            fight.damage(10f);
            assertEquals(Step.FINISHED, fight.tick(look), look.toString());
            assertEquals(Result.LEFT, fight.result());
            assertEquals(new Saved(38f, 0), fight.saved());
        }
    }

    @Test
    @DisplayName("before the battle the player may walk about, but not leave the place")
    void leavingBeforeTheBattle() {
        StoryFight fight = landed(KIND, null);
        assertEquals(Step.NONE, fight.tick(at(96)));
        assertEquals(Step.FINISHED, fight.tick(at(96.1)));
        assertEquals(Result.LEFT, fight.result());
        StoryFight falling = new StoryFight(KIND, null, false);
        assertEquals(Step.FINISHED, falling.tick(Look.OFFLINE));
    }

    @Test
    @DisplayName("a server stop or a skip leaves it, once")
    void stopped() {
        StoryFight fight = fighting(KIND, null);
        fight.battleEnded(BattleEnd.STOPPED);
        assertEquals(Result.LEFT, fight.result());
        assertEquals(Step.NONE, fight.leave());
    }

    @Test
    @DisplayName("the last hit counts even if the player is gone before the battle says so")
    void beatenThenGone() {
        StoryFight fight = fighting(KIND, null);
        fight.damage(500f);
        assertEquals(0f, fight.remaining());
        assertEquals(Step.FINISHED, fight.tick(Look.OFFLINE));
        assertEquals(Result.WIN, fight.result());
    }

    @Test
    @DisplayName("nothing changes a fight that is over")
    void oneEnding() {
        StoryFight fight = fighting(KIND, null);
        fight.battleEnded(BattleEnd.WON);
        fight.battleEnded(BattleEnd.TEAM_FAINTED);
        fight.damage(5f);
        fight.ask();
        fight.opened();
        assertEquals(Step.NONE, fight.tick(Look.OFFLINE));
        assertEquals(Result.WIN, fight.result());
        assertTrue(fight.isOver());
    }

    @Test
    @DisplayName("damage outside a battle, or that is no damage, is ignored")
    void strayDamage() {
        StoryFight waiting = landed(KIND, null);
        waiting.damage(10f);
        assertEquals(48f, waiting.remaining());
        StoryFight fight = fighting(KIND, null);
        fight.damage(-5f);
        fight.damage(0f);
        fight.damage(Float.NaN);
        assertEquals(48f, fight.remaining());
    }

    @Test
    @DisplayName("two players at one crater do not touch each other's fight")
    void sideBySide() {
        StoryFight mia = fighting(KIND, null);
        StoryFight dev = fighting(KIND, null);
        mia.damage(48f);
        mia.battleEnded(BattleEnd.WON);
        assertEquals(48f, dev.remaining());
        assertEquals(Phase.BATTLE, dev.phase());
        assertEquals(Step.NONE, dev.tick(BESIDE));
    }

    @Test
    @DisplayName("an opponent without a place of its own is left behind when the player walks off or a wall stays between them")
    void leavingTheRoom() {
        Rules beside = new Rules(48f, true, 3, 0, true);
        Look inRoom = new Look(true, true, true, 6, true, false, true), wall = new Look(true, true, true, 6, true, false, false);
        StoryFight fight = new StoryFight(beside, null, false);
        for (int i = 0; i < StoryFight.LANDING_TICKS; i++) fight.tick(inRoom);
        for (int round = 0; round < 3; round++) {   // behind a pillar for a while is not gone
            for (int i = 1; i < StoryFight.UNSEEN_TICKS; i++) assertEquals(Step.NONE, fight.tick(wall));
            assertEquals(Step.NONE, fight.tick(inRoom));
        }
        for (int i = 1; i < StoryFight.UNSEEN_TICKS; i++) fight.tick(wall);
        assertEquals(Step.FINISHED, fight.tick(wall));
        assertEquals(Result.LEFT, fight.result());

        StoryFight away = new StoryFight(beside, null, true);
        assertEquals(Step.NONE, away.tick(new Look(true, true, true, 20, true, true)));
        assertEquals(Step.FINISHED, away.tick(new Look(true, true, true, 20.1, true, true)));
    }

    @Test
    void rulesRefuseNonsense() {
        assertThrows(IllegalArgumentException.class, () -> new Rules(0f, true, 3, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rules(Float.NaN, true, 3, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rules(10f, true, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rules(10f, true, 1, -1));
    }
}
