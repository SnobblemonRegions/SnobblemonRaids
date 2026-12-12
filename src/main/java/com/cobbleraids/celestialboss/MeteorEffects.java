package com.cobbleraids.celestialboss;

import com.cobbleraids.worldboss.WorldBossBorder;
import com.cobbleraids.worldboss.WorldBossConfig;
import com.cobbleraids.worldboss.WorldBossRules;
import com.cobbleraids.worldboss.WorldBossState;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Draws {@link MeteorSky} for the players near a meteor. The shaped things are full-bright item displays of the meteor's own pictures
 * (registered by {@link DailyArenaPack}) that are never added to the world: the server builds them and sends their packets, so they cost the
 * world nothing, and the client glides them between frames. Trails, sparks and dust are vanilla particles on top. Each viewer gets one
 * bundle per frame. Server thread only.
 */
public final class MeteorEffects {

    /** How far from the crater the fall and the burst are seen, and how far the standing constellation is. */
    private static final double FAR_VIEW = 256.0;
    private static final double VIEW = 112.0;
    private static final double EDGE_SPACING = 3.0;

    private static final Map<MeteorSky.Look, Model> MODELS = new EnumMap<>(MeteorSky.Look.class);

    private record Model(Item item, int number) {}

    /** A display and the frame it was last dressed for. */
    private static final class Drawn {
        final Entity entity;
        MeteorSky.Sprite sprite;

        Drawn(Entity entity) {
            this.entity = entity;
        }
    }

    private static final Map<Integer, Drawn> DRAWN = new HashMap<>();
    private static final Set<UUID> VIEWERS = new HashSet<>();
    private static ServerLevel drawnIn;

    private static UUID boss;
    private static long age;
    /** The burst after a defeat: its age in ticks (-1 when there is none) and where it is. */
    private static long novaAge = -1;
    private static WorldBossState novaAt;

    private MeteorEffects() {}

    static void reset() {
        boss = null;
        age = 0L;
        novaAge = -1;
        novaAt = null;
        DRAWN.clear();
        VIEWERS.clear();
        drawnIn = null;
    }

    /** The meteor's sprites (drawn by tools/meteor_art.py). */
    public static List<String> files() {
        List<String> files = new java.util.ArrayList<>();
        for (MeteorSky.Look look : MeteorSky.Look.values()) {
            files.add("assets/cobbleraids/models/item/" + modelName(look) + ".json");
            files.add("assets/cobbleraids/textures/item/" + modelName(look) + ".png");
        }
        files.add("assets/cobbleraids/textures/item/" + modelName(MeteorSky.Look.ROCK) + ".png.mcmeta");
        return files;
    }

    public static String modelName(MeteorSky.Look look) {
        return "meteor_" + look.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static void registerModel(MeteorSky.Look look, Item item, int number) {
        MODELS.put(look, new Model(item, number));
    }

    /** One frame with no meteor standing: the rest of a burst, otherwise whatever is still drawn is taken back. */
    static void idle(MinecraftServer server) {
        if (novaAge >= 0 && novaAt != null) {
            novaAge += MeteorSky.EVERY;
            List<MeteorSky.Sprite> burst = MeteorSky.novaSprites(novaAge);
            ServerLevel level = level(server, novaAt);
            if (!burst.isEmpty() && level != null) {
                draw(level, novaAt, burst);
                return;
            }
            novaAge = -1;
            novaAt = null;
        }
        if (!DRAWN.isEmpty()) {
            if (drawnIn != null) draw(drawnIn, null, List.of());
            DRAWN.clear();
            VIEWERS.clear();
        }
    }

    /**
     * One frame, every {@link MeteorSky#EVERY} ticks while a meteor boss is up.
     *
     * @param showpiece the boss standing in the crater, or null before it has landed; the constellation clears its head and flanks
     */
    static void tick(MinecraftServer server, WorldBossState state, WorldBossConfig config, Entity showpiece) {
        ServerLevel level = level(server, state);
        if (level == null || state.pool() == null) return;
        if (!state.bossId().equals(boss)) {
            boss = state.bossId();
            // counted from when the boss appeared, so one rebuilt after a restart does not fall a second time
            age = Math.max(0L, (System.currentTimeMillis() - state.startedAtMillis()) / 50L);
        } else {
            age += MeteorSky.EVERY;
        }
        novaAge = -1;   // a new meteor cuts off what is left of the last one's burst
        boolean arriving = MeteorSky.arriving(age);
        boolean agitated = state.pool().current() <= state.pool().max() * 0.25f;
        double height = showpiece == null ? MeteorSky.CROWN_HEIGHT : Math.max(MeteorSky.CROWN_HEIGHT, showpiece.getBbHeight() * 1.3 + 4.0);
        double spread = showpiece == null ? 1.0 : Math.max(1.0, Math.min(2.0, showpiece.getBbWidth() / 6.0));
        List<MeteorSky.Mote> arrival = arriving ? MeteorSky.arrival(age) : List.of();
        List<MeteorSky.Mote> standing = age >= MeteorSky.FALL_TICKS ? MeteorSky.standing(age, agitated) : List.of();
        draw(level, state, MeteorSky.sprites(age, height, spread, agitated));
        for (ServerPlayer player : level.players()) {
            double distance = Math.hypot(player.getX() - state.x(), player.getZ() - state.z());
            if (arriving && distance <= FAR_VIEW) {
                if (age < MeteorSky.EVERY) sound(player, state, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BEACON_POWER_SELECT), 10f, 0.6f);
                if (age >= MeteorSky.FALL_TICKS && age < MeteorSky.FALL_TICKS + MeteorSky.EVERY) {
                    sound(player, state, SoundEvents.GENERIC_EXPLODE, 12f, 0.7f);
                    sound(player, state, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_RESONATE), 12f, 0.6f);
                }
            }
            List<Packet<? super ClientGamePacketListener>> out = new ArrayList<>();
            if (distance <= FAR_VIEW) add(out, arrival, state.x(), state.y(), state.z(), 1.0);
            if (distance <= VIEW) add(out, standing, state.x(), state.y(), state.z(), spread);
            if (config.borderParticles() && age >= MeteorSky.FALL_TICKS && age % 8 < MeteorSky.EVERY) {
                List<double[]> columns = new ArrayList<>();
                for (double[] c : WorldBossBorder.columns(state.x(), state.z(), WorldBossRules.zoneRadius(state, config),
                        player.getX(), player.getZ(), config.borderViewDistance(), EDGE_SPACING)) {
                    columns.add(new double[] {c[0] - state.x(), c[1] - state.z()});
                }
                add(out, MeteorSky.edge(age, columns), state.x(), player.getY(), state.z(), 1.0);
            }
            if (!out.isEmpty()) player.connection.send(new ClientboundBundlePacket(out));
        }
    }

    // ---- the displays ----

    /** Makes the drawn displays match {@code frame} around the boss: new ones are sent, moved ones glide, missing ones are taken away. */
    private static void draw(ServerLevel level, WorldBossState at, List<MeteorSky.Sprite> frame) {
        if (level != drawnIn) {
            DRAWN.clear();
            VIEWERS.clear();   // the client dropped them with the old dimension
            drawnIn = level;
        }
        List<Packet<? super ClientGamePacketListener>> changes = new ArrayList<>();
        Set<Integer> kept = new HashSet<>();
        for (MeteorSky.Sprite sprite : frame) {
            Model model = MODELS.get(sprite.look());
            if (model == null || at == null) continue;   // the pack never registered it: draw nothing rather than a giant dust item
            kept.add(sprite.id());
            Vec3 spot = new Vec3(at.x() + sprite.x(), at.y() + sprite.y(), at.z() + sprite.z());
            Drawn drawn = DRAWN.get(sprite.id());
            if (drawn == null) {
                drawn = new Drawn(EntityType.ITEM_DISPLAY.create(level));
                drawn.entity.setPos(spot);
                dress(level, drawn.entity, model, sprite);
                drawn.sprite = sprite;
                DRAWN.put(sprite.id(), drawn);
                addPackets(changes, drawn.entity);
                continue;
            }
            if (!drawn.entity.position().equals(spot)) {
                drawn.entity.setPos(spot);
                changes.add(new ClientboundTeleportEntityPacket(drawn.entity));
            }
            if (drawn.sprite.look() != sprite.look() || drawn.sprite.size() != sprite.size()) {
                dress(level, drawn.entity, model, sprite);
                var dirty = drawn.entity.getEntityData().packDirty();
                if (dirty != null) changes.add(new ClientboundSetEntityDataPacket(drawn.entity.getId(), dirty));
            }
            drawn.sprite = sprite;
        }
        IntList gone = new IntArrayList();
        for (Iterator<Map.Entry<Integer, Drawn>> it = DRAWN.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            if (kept.contains(entry.getKey())) continue;
            gone.add(entry.getValue().entity.getId());
            it.remove();
        }
        if (!gone.isEmpty()) changes.add(new ClientboundRemoveEntitiesPacket(gone));

        Set<UUID> near = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (at != null && Math.hypot(player.getX() - at.x(), player.getZ() - at.z()) > FAR_VIEW) {
                if (VIEWERS.contains(player.getUUID())) takeBack(player, gone);
                continue;
            }
            near.add(player.getUUID());
            if (VIEWERS.contains(player.getUUID())) {
                if (!changes.isEmpty()) player.connection.send(new ClientboundBundlePacket(changes));
            } else if (!DRAWN.isEmpty()) {
                List<Packet<? super ClientGamePacketListener>> all = new ArrayList<>();
                for (Drawn drawn : DRAWN.values()) addPackets(all, drawn.entity);
                player.connection.send(new ClientboundBundlePacket(all));
            }
        }
        VIEWERS.clear();
        VIEWERS.addAll(near);
    }

    /** Takes every display away from a viewer who has wandered off, including those removed this frame. */
    private static void takeBack(ServerPlayer player, IntList gone) {
        IntList ids = new IntArrayList(gone);
        for (Drawn drawn : DRAWN.values()) ids.add(drawn.entity.getId());
        if (!ids.isEmpty()) player.connection.send(new ClientboundRemoveEntitiesPacket(ids));
    }

    private static void addPackets(List<Packet<? super ClientGamePacketListener>> out, Entity entity) {
        Vec3 p = entity.position();
        out.add(new ClientboundAddEntityPacket(entity.getId(), entity.getUUID(), p.x, p.y, p.z, 0f, 0f, entity.getType(), 0, Vec3.ZERO, 0.0));
        var data = entity.getEntityData().getNonDefaultValues();
        if (data != null) out.add(new ClientboundSetEntityDataPacket(entity.getId(), data));
    }

    /** Sets which picture a display shows and how big; it faces the camera, except the shockwave, which lies on the ground. */
    private static void dress(ServerLevel level, Entity entity, Model model, MeteorSky.Sprite sprite) {
        boolean flat = sprite.look() == MeteorSky.Look.RING;
        float size = (float) Math.max(0.01, sprite.size());
        var stack = model.item().getDefaultInstance();
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(model.number()));
        CompoundTag tag = new CompoundTag();
        tag.put("item", stack.save(level.registryAccess()));
        tag.put("item_display", StringTag.valueOf("none"));
        tag.put("billboard", StringTag.valueOf(flat ? "fixed" : "center"));
        Quaternionf rotation = flat ? new Quaternionf().rotateX((float) (-Math.PI / 2)) : new Quaternionf();
        CompoundTag transformation = new CompoundTag();
        transformation.put("left_rotation", floats(rotation.x, rotation.y, rotation.z, rotation.w));
        transformation.put("right_rotation", floats(0f, 0f, 0f, 1f));
        transformation.put("scale", floats(size, size, size));
        transformation.put("translation", floats(0f, 0f, 0f));
        tag.put("transformation", transformation);
        tag.put("interpolation_duration", IntTag.valueOf(MeteorSky.EVERY));
        tag.put("start_interpolation", IntTag.valueOf(0));
        tag.put("teleport_duration", IntTag.valueOf(MeteorSky.EVERY + 1));
        tag.put("view_range", FloatTag.valueOf(8.0f));
        tag.put("width", FloatTag.valueOf(size));
        tag.put("height", FloatTag.valueOf(size));
        CompoundTag brightness = new CompoundTag();
        brightness.put("sky", IntTag.valueOf(15));
        brightness.put("block", IntTag.valueOf(15));
        tag.put("brightness", brightness);
        Vec3 keep = entity.position();
        entity.load(tag);          // load() also reads a (missing) position, so the display's place is put back after it
        entity.setPos(keep);
    }

    private static ListTag floats(float... values) {
        ListTag list = new ListTag();
        for (float value : values) list.add(FloatTag.valueOf(value));
        return list;
    }

    /** The burst when the meteor is beaten. */
    static void nova(MinecraftServer server, WorldBossState state) {
        ServerLevel level = level(server, state);
        if (level == null) return;
        novaAge = 0;
        novaAt = state;
        List<MeteorSky.Mote> nova = MeteorSky.nova();
        for (ServerPlayer player : level.players()) {
            if (Math.hypot(player.getX() - state.x(), player.getZ() - state.z()) > FAR_VIEW) continue;
            List<Packet<? super ClientGamePacketListener>> out = new ArrayList<>();
            add(out, nova, state.x(), state.y(), state.z(), 1.0);
            player.connection.send(new ClientboundBundlePacket(out));
            sound(player, state, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST), 10f, 0.8f);
        }
    }

    /** A starburst and a chime for a player crossing the edge of the crater, rising going in and falling going out. */
    public static void crossing(ServerPlayer player, boolean entering) {
        List<Packet<? super ClientGamePacketListener>> out = new ArrayList<>();
        add(out, MeteorSky.crossing(), player.getX(), player.getY(), player.getZ(), 1.0);
        player.connection.send(new ClientboundBundlePacket(out));
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.AMETHYST_BLOCK_CHIME),
                SoundSource.AMBIENT, player.getX(), player.getY(), player.getZ(), 1.0f, entering ? 1.3f : 0.7f, player.getRandom().nextLong()));
    }

    private static ServerLevel level(MinecraftServer server, WorldBossState state) {
        ResourceLocation id = ResourceLocation.tryParse(state.dimension());
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    private static void sound(ServerPlayer player, WorldBossState state, Holder<SoundEvent> sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(sound, SoundSource.AMBIENT, state.x(), state.y(), state.z(),
                volume, pitch, player.getRandom().nextLong()));
    }

    private static void add(List<Packet<? super ClientGamePacketListener>> out, List<MeteorSky.Mote> motes,
                            double x, double y, double z, double spread) {
        for (MeteorSky.Mote mote : motes) {
            out.add(new ClientboundLevelParticlesPacket(particle(mote.kind()), true,
                    x + mote.x() * spread, y + mote.y(), z + mote.z() * spread,
                    (float) mote.dx(), (float) mote.dy(), (float) mote.dz(), (float) mote.speed(), mote.count()));
        }
    }

    private static ParticleOptions particle(MeteorSky.Kind kind) {
        return switch (kind) {
            case GOLD -> ParticleTypes.WAX_ON;
            case WHITE -> ParticleTypes.WAX_OFF;
            case PALE -> ParticleTypes.ELECTRIC_SPARK;
            case STARDUST -> ParticleTypes.END_ROD;
            case FIRE -> ParticleTypes.FLAME;
            case SMOKE -> ParticleTypes.LARGE_SMOKE;
            case FLASH -> ParticleTypes.FLASH;
            case SPARK -> ParticleTypes.FIREWORK;
        };
    }
}
