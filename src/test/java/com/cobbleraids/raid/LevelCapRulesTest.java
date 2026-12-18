package com.cobbleraids.raid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pokemon above the player's level cap sit out raid battles, as they do every other battle. */
class LevelCapRulesTest {

    private static LevelCapRules.Member up(int level) {
        return new LevelCapRules.Member(level, false);
    }

    private static LevelCapRules.Member down(int level) {
        return new LevelCapRules.Member(level, true);
    }

    private static String refusal(int cap, LevelCapRules.Member... party) {
        return LevelCapRules.refusal(List.of(party), cap);
    }

    private static List<Integer> fielded(List<Integer> levels, int cap) {
        return LevelCapRules.fielded(levels, Integer::intValue, cap);
    }

    @Test
    @DisplayName("a Pokemon at the cap fights, one above it does not, and the order is kept so the lead stays the lead")
    void onlyPokemonWithinTheCapAreFielded() {
        assertEquals(List.of(20, 5, 19), fielded(List.of(100, 20, 5, 21, 19), 20));
    }

    @Test
    @DisplayName("a team entirely above the cap fields nobody")
    void aTeamAboveTheCapFieldsNobody() {
        assertTrue(fielded(List.of(100, 100), 70).isEmpty());
        assertEquals(LevelCapRules.allAboveMessage(70), refusal(70, up(100), up(71)));
        assertNull(refusal(70, up(100), up(70)));
    }

    @Test
    @DisplayName("a healthy Pokemon above the cap does not cover for fainted ones within it")
    void onlyFaintedPokemonWithinTheCapIsRefused() {
        assertEquals("No Pokemon at or below your level cap (20) can fight. Heal them first.",
                refusal(20, up(100), down(15)));
        // Nothing healthy above the cap either: that is an ordinary fainted team, with its own refusal.
        assertNull(refusal(20, down(100), down(15)));
        assertNull(refusal(20, down(15)));
    }

    @Test
    @DisplayName("with no level cap mod the whole team fights")
    void noCapFieldsEveryone() {
        assertEquals(List.of(100, 1), fielded(List.of(100, 1), LevelCapRules.NONE));
        assertNull(refusal(LevelCapRules.NONE, up(100)));
    }

    @Test
    @DisplayName("an empty party is not reported as above the cap: it has its own refusal")
    void anEmptyPartyIsNotAboveTheCap() {
        assertNull(refusal(20));
    }

    @Test
    @DisplayName("the player is told how many sat out, in the same words as other battles")
    void messagesNameTheCap() {
        assertEquals("2 Pokemon above your level cap (38) sit out this battle.", LevelCapRules.satOutMessage(2, 38));
        assertEquals("Every Pokemon in your party is above your level cap (38).", LevelCapRules.allAboveMessage(38));
    }
}
