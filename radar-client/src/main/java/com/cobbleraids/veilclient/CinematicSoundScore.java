package com.cobbleraids.veilclient;

import java.util.List;
import java.util.stream.LongStream;

/** Immutable beat positions; sound design and native playback remain separate. */
final class CinematicSoundScore {
    enum Kind { ENTRANCE, WARD_OPEN, WARD_SECURED, WARD_BROKEN, VICTORY, ESCAPE }
    record Moment(long atMillis) {}
    static List<Moment> moments(Kind kind) {
        long[] beats = switch (kind) {
            case ENTRANCE -> new long[]{0, 900, 2600, 4200, 6800, 10500, 13000};
            case WARD_OPEN -> new long[]{0, 850, 1800};
            case WARD_SECURED -> new long[]{0, 900, 2100};
            case WARD_BROKEN -> new long[]{0, 800, 1900};
            case VICTORY -> new long[]{0, 1250, 3800, 8600, 10200};
            case ESCAPE -> new long[]{0, 1100, 2600, 5600, 7300};
        };
        return LongStream.of(beats).mapToObj(Moment::new).toList();
    }
    static long duration(Kind kind) {
        return switch (kind) {
            case ENTRANCE -> 14000;
            case VICTORY -> 11000;
            case ESCAPE -> 8000;
            default -> 3000;
        };
    }
    private CinematicSoundScore() {}
}
