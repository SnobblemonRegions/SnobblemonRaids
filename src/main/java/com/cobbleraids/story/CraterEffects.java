package com.cobbleraids.story;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The small rock that lands and the sparkle round the opponent, sent to its own player only. About ten particles a second, no flash, no shake. */
final class CraterEffects {

    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0f, 0.82f, 0.36f), 0.9f);
    private static final DustParticleOptions PALE = new DustParticleOptions(new Vector3f(0.78f, 0.86f, 1.0f), 0.7f);
    /** Where the rock comes from, seen from the crater. */
    private static final Vec3 FROM = new Vec3(9, 18, 6);
    private static final int EVERY = 4;
    private static final double RADIUS = 0.9;

    private CraterEffects() {}

    static void falling(ServerPlayer player, Vec3 at, int tick) {
        double left = Math.max(0.0, 1.0 - tick / (double) StoryFight.LANDING_TICKS);
        Vec3 here = at.add(FROM.scale(left)).add(0, 0.3, 0);
        send(player, GOLD, here, 3, 0.06, 0);
        send(player, ParticleTypes.END_ROD, here, 1, 0.02, 0.005);
    }

    static void landed(ServerPlayer player, Vec3 at) {
        send(player, ParticleTypes.POOF, at.add(0, 0.2, 0), 6, 0.35, 0.02);
        send(player, GOLD, at.add(0, 0.5, 0), 14, 0.45, 0);
        chime(player, at, 0.7f, 1.2f);
    }

    /** A slow turn of gold and pale points; {@code calm} holds them still as a ring. */
    static void sparkle(ServerPlayer player, Vec3 at, long tick, boolean calm) {
        if (tick % EVERY != 0) return;
        long beat = tick / EVERY;
        double angle = calm ? (beat % 8) * Math.PI / 4 : beat * 0.55;
        double height = calm ? 0.35 : 0.35 + 0.45 * (0.5 + 0.5 * Math.sin(beat * 0.37));
        point(player, at, angle, height, GOLD);
        point(player, at, angle + Math.PI, calm ? height : 1.1 - height, PALE);
    }

    static void beaten(ServerPlayer player, Vec3 at) {
        send(player, GOLD, at.add(0, 0.6, 0), 16, 0.4, 0);
        send(player, ParticleTypes.END_ROD, at.add(0, 0.6, 0), 5, 0.25, 0.02);
        chime(player, at, 0.7f, 1.5f);
    }

    /** The opponent goes without a win. {@code calm} leaves out the points that fly off. */
    static void leaving(ServerPlayer player, Vec3 at, boolean calm) {
        send(player, GOLD, at.add(0, 0.6, 0), 8, 0.35, 0);
        if (!calm) send(player, ParticleTypes.END_ROD, at.add(0, 0.6, 0), 3, 0.2, 0.02);
        chime(player, at, 0.5f, 1.0f);
    }

    private static void point(ServerPlayer player, Vec3 at, double angle, double height, ParticleOptions kind) {
        send(player, kind, at.add(Math.cos(angle) * RADIUS, height, Math.sin(angle) * RADIUS), 1, 0, 0);
    }

    private static void send(ServerPlayer player, ParticleOptions kind, Vec3 at, int count, double spread, double speed) {
        player.serverLevel().sendParticles(player, kind, true, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    private static void chime(ServerPlayer player, Vec3 at, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_CHIME),
                SoundSource.AMBIENT, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }
}
