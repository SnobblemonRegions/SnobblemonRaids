package com.cobbleraids.story;

import java.util.Locale;

/**
 * Whether the opponent's star has lit, read from what the simulator says about the battle. AscensionLib writes one line each time a star fires,
 * and names the Pokemon that wears it; the player's own Pokemon can wear stars too, so the name is compared.
 */
final class StoryStar {

    private static final String SAYS = "|-message|";
    private static final String LIT = "'s constellation lights up!";

    private StoryStar() {}

    /** {@code message} is one message of the simulator, many lines; {@code opponent} the species as Showdown writes it, for example clefable. */
    static boolean lit(String message, String opponent) {
        if (message == null || opponent == null || opponent.isEmpty() || !message.contains(LIT)) return false;
        for (String line : message.split("\n")) {
            String said = line.strip();
            if (!said.startsWith(SAYS) || !said.endsWith(LIT)) continue;
            if (plain(said.substring(SAYS.length(), said.length() - LIT.length())).equals(plain(opponent))) return true;
        }
        return false;
    }

    private static String plain(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
