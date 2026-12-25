package com.cobbleraids.finale;

/**
 * Turns the answers of AscensionLib into what the battles have to do. It keeps no clock of the show: a round is over at the first answer that
 * says so. Only no answer at all is given {@link #PATIENCE_MILLIS}, so that one failed read does not end forty battles. Pure.
 */
final class RoundWatch {

    static final long PATIENCE_MILLIS = 2_000L;

    /** @param roundEnded comes before {@code roundBegan} when both are true */
    record Change(boolean showBegan, boolean roundEnded, boolean roundBegan, boolean showEnded) {}

    private FinaleShow show = FinaleShow.NONE;
    private long missingSince = -1L;

    FinaleShow show() { return show; }

    Change see(FinaleShow next, long now) {
        if (next.beat().isEmpty() && show.running()) {
            if (missingSince < 0L || now < missingSince) missingSince = now;
            if (now - missingSince < PATIENCE_MILLIS) return new Change(false, false, false, false);
        } else {
            missingSince = -1L;
        }
        FinaleShow before = show;
        show = next;
        boolean otherRound = before.inRound() != next.inRound() || before.round() != next.round();
        return new Change(!before.running() && next.running(), before.inRound() && otherRound, next.inRound() && otherRound,
                before.running() && !next.running());
    }

    void clear() {
        show = FinaleShow.NONE;
        missingSince = -1L;
    }
}
