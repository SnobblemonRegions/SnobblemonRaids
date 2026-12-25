package com.cobbleraids.story;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StoryStarTest {

    private static final String TURN = """
            update
            |
            |move|p1a: 1111|Tackle|p2a: 2222
            |-damage|p2a: 2222|300/450
            |-message|Clefable's constellation lights up!
            |-weather|RainDance
            |turn|3""";

    @Test
    void theOpponentsStarIsSeenInTheMiddleOfATurn() {
        assertTrue(StoryStar.lit(TURN, "clefable"));
        assertTrue(StoryStar.lit(TURN.replace("\n", "\r\n"), "clefable"));
    }

    @Test
    void aStarOfThePlayersOwnPokemonDoesNotCount() {
        assertFalse(StoryStar.lit(TURN.replace("Clefable's", "Greninja's"), "clefable"));
    }

    @Test
    void rainAloneOrAnotherLineDoesNotCount() {
        assertFalse(StoryStar.lit("update\n|-weather|RainDance|[from] move: Rain Dance", "clefable"));
        assertFalse(StoryStar.lit("update\n|-message|Clefable's constellation bides its time.", "clefable"));
        assertFalse(StoryStar.lit("update\n|c|Clefable's constellation lights up!", "clefable"));
    }

    @Test
    void namesAreComparedWithoutSpacesAndMarks() {
        assertTrue(StoryStar.lit("|-message|Mr. Mime's constellation lights up!", "mrmime"));
    }

    @Test
    void nothingToReadIsNotLit() {
        assertFalse(StoryStar.lit(null, "clefable"));
        assertFalse(StoryStar.lit("", "clefable"));
        assertFalse(StoryStar.lit(TURN, null));
        assertFalse(StoryStar.lit(TURN, ""));
    }
}
