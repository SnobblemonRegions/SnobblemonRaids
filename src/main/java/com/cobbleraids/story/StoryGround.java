package com.cobbleraids.story;

import com.cobbleraids.config.RaidDefinition;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Species;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The world round one player, as {@link StorySpot} asks for it. */
final class StoryGround implements StorySpot.Ground {
    private final ServerPlayer player;
    private final ServerLevel level;
    private final double width, height;
    private final List<AABB> standing;

    private StoryGround(ServerPlayer player, double width, double height, Entity ignored) {
        this.player = player;
        this.level = player.serverLevel();
        this.width = width;
        this.height = height;
        this.standing = standing(player, ignored);
    }

    /** Null when the opponent can stand nowhere in sight. {@code ignored} is the player's own opponent that the new one replaces, or null. */
    static Vec3 spot(ServerPlayer player, RaidDefinition definition, Entity ignored) {
        double width = 1, height = 1.6;
        Species species = PokemonSpecies.getByIdentifier(definition.species());
        if (species != null) {
            var form = species.getStandardForm();
            width = form.getHitbox().width() * form.getBaseScale();
            height = form.getHitbox().height() * form.getBaseScale();
        }
        Vec3 look = player.getLookAngle();
        double[] at = StorySpot.find(player.getX(), player.getY(), player.getZ(), look.x, look.z, width, height,
                new StoryGround(player, width, height, ignored));
        return at == null ? null : new Vec3(at[0], at[1], at[2]);
    }

    /** Whether nothing solid is between the player's eyes and this point, wherever they look. */
    static boolean inSight(ServerPlayer player, Vec3 point) {
        return player.serverLevel().clip(new ClipContext(player.getEyePosition(), point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    @Override
    public boolean free(int x, int y, int z) {
        BlockPos at = new BlockPos(x, y, z);
        if (!level.hasChunkAt(at) || !level.getFluidState(at).isEmpty()) return false;
        var shape = level.getBlockState(at).getCollisionShape(level, at);
        return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.25;
    }

    @Override
    public boolean floor(int x, int y, int z) {
        BlockPos at = new BlockPos(x, y, z);
        if (!level.hasChunkAt(at)) return false;
        var shape = level.getBlockState(at).getCollisionShape(level, at);
        double top = shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
        return top > 0.9 && top <= 1.0;   // no fence, and no slab it would float above
    }

    @Override
    public boolean seen(double x, double y, double z) {
        Vec3 eyes = player.getEyePosition(), point = new Vec3(x, y, z);
        // Straight behind Tamsin is not in plain sight either.
        for (AABB body : standing) if (body.clip(eyes, point).isPresent()) return false;
        return inSight(player, point);
    }

    @Override
    public boolean taken(double x, double y, double z) {
        AABB body = new AABB(x - width / 2, y, z - width / 2, x + width / 2, y + height, z + width / 2).inflate(0.4, 0, 0.4);
        for (AABB other : standing) if (other.intersects(body)) return true;
        return false;
    }

    /** Whoever stands there for good, such as Tamsin. Players and their Pokemon walk on, and what this player cannot see is not in the way. */
    private static List<AABB> standing(ServerPlayer player, Entity ignored) {
        List<AABB> bodies = new ArrayList<>(player.serverLevel().getEntities(player, player.getBoundingBox().inflate(10, 4, 10), entity -> entity != ignored && !entity.isSpectator()
                && (entity instanceof LivingEntity || entity instanceof Interaction) && !(entity instanceof ServerPlayer)
                && !(entity instanceof ArmorStand stand && stand.isMarker())
                && !(entity instanceof PokemonEntity pokemon && (pokemon.getOwnerUUID() != null || StoryEntities.hiddenFrom(pokemon, player))))
                .stream().map(Entity::getBoundingBox).toList());
        StoryConfig.Place tamsin = HubPlace.tamsin();
        if (tamsin != null && tamsin.dimension().equals(player.level().dimension().location().toString())) {
            bodies.add(AABB.ofSize(new Vec3(tamsin.x(), tamsin.y() + 1, tamsin.z()), 0.9, 2, 0.9));
        }
        return bodies;
    }
}
