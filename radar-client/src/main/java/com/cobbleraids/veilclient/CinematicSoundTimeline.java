package com.cobbleraids.veilclient;

import java.util.List;
import java.util.LinkedHashSet;
import java.util.UUID;

/** Consumes accepted presentation time; duplicate snapshots cannot replay a beat. */
final class CinematicSoundTimeline {
    record Scene(UUID cue, UUID event, CinematicSoundScore.Kind kind, int serial) {
        Scene {
            java.util.Objects.requireNonNull(cue);
            java.util.Objects.requireNonNull(event);
            java.util.Objects.requireNonNull(kind);
            boolean ward = kind == CinematicSoundScore.Kind.WARD_OPEN
                    || kind == CinematicSoundScore.Kind.WARD_SECURED || kind == CinematicSoundScore.Kind.WARD_BROKEN;
            if (ward ? serial < 1 || serial > 2 : serial != 0) throw new IllegalArgumentException("Invalid sound cue serial");
        }
    }
    record Update(boolean stopOwned, List<CinematicSoundScore.Moment> play) {}
    private final LinkedHashSet<UUID> retired = new LinkedHashSet<>();
    private Scene current;
    private long consumed = -1;
    Update update(Scene scene, long age) {
        if (scene != null && retired.contains(scene.cue())) return new Update(false, List.of());
        if (scene == null || age < 0) {
            boolean stop = current != null;
            if (current != null) retire(current.cue());
            current = null;
            return new Update(stop, List.of());
        }
        if (current != null && current.cue().equals(scene.cue()) && !current.equals(scene)) {
            retire(scene.cue());
            current = null;
            return new Update(true, List.of());
        }
        if (age >= CinematicSoundScore.duration(scene.kind()) || (scene.equals(current) && age < consumed)) {
            retire(scene.cue());
            boolean stop = scene.equals(current);
            if (stop) current = null;
            return new Update(stop, List.of());
        }
        boolean replacement = current != null && !current.equals(scene);
        if (replacement) retire(current.cue());
        if (!scene.equals(current)) { current = scene; consumed = -1; }
        CinematicSoundScore.Moment newest = null;
        for (var moment : CinematicSoundScore.moments(scene.kind())) {
            if (moment.atMillis() > consumed && moment.atMillis() <= age) newest = moment;
        }
        consumed = Math.max(consumed, age);
        return new Update(replacement, newest != null && age - newest.atMillis() <= 200
                ? List.of(newest) : List.of());
    }
    /** Call only when the native connection owner changes, after its source clocks are cleared. */
    Update reset() {
        boolean stop = current != null;
        current = null;
        consumed = -1;
        retired.clear();
        return new Update(stop, List.of());
    }
    private void retire(UUID cue) {
        retired.add(cue);
        if (retired.size() > 64) retired.removeFirst();
    }
}
