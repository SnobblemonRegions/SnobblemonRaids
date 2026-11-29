package com.cobbleraids.worldboss;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** TEST-only, fourteen 3x3 material-light windows. No geometry, floor, reward or admission changes. */
final class SanctuaryLightingPrototype {
    private static final SanctuaryLightingLease.EventGuard EDITS=new SanctuaryLightingLease.EventGuard();
    private static SanctuaryLightingLease lease;
    private static UUID event;
    private static ServerLevel owner;
    private static BlockPos origin;
    private static int completed;
    private static long lastTick,pulseUntil;
    private static WorldBossWards.Status pulse;
    private SanctuaryLightingPrototype() {}
    static void tick(MinecraftServer server,WorldBossState state,WorldBossConfig config) {
        if(!state.testMode() || !state.arena() || !Boolean.getBoolean("cobbleraids.worldboss.distortionPrototype")
                || Math.abs(WorldBossRules.zoneRadius(state,config)-74)>.001) {clear();return;}
        if(!EDITS.allows(state.bossId())) {clear();return;}
        var id=ResourceLocation.tryParse(state.dimension());
        var level=id==null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION,id));
        if(level==null) {clear();return;}
        var anchor=BlockPos.containing(state.x(),state.y(),state.z());
        if(owner!=level || !anchor.equals(origin) || !state.bossId().equals(event)) {
            clear();if(lease!=null) return;
            owner=level;origin=anchor;event=state.bossId();
            completed=state.wards()==null ? 0 : state.wards().snapshot().completed().size();
            lease=new SanctuaryLightingLease(SanctuaryLightingPlan.sockets(),new SanctuaryLightingLease.Backend() {
                public boolean loaded(SanctuaryLightingPlan.Socket s) {
                    var p=anchor.offset(s.x(),s.y(),s.z());
                    var back=anchor.offset(s.backingX(),s.y(),s.backingZ());
                    return level.getChunkSource().getChunkNow(Math.floorDiv(p.getX(),16),Math.floorDiv(p.getZ(),16))!=null
                            && level.getChunkSource().getChunkNow(Math.floorDiv(back.getX(),16),Math.floorDiv(back.getZ(),16))!=null;
                }
                public boolean fixture(SanctuaryLightingPlan.Socket s) {return level.getBlockState(anchor.offset(s.backingX(),s.y(),s.backingZ())).is(Blocks.OCHRE_FROGLIGHT);}
                public SanctuaryLightingPlan.Tone read(SanctuaryLightingPlan.Socket s) {
                    var block=level.getBlockState(anchor.offset(s.x(),s.y(),s.z())).getBlock();
                    for(var tone:SanctuaryLightingPlan.Tone.values()) if(block==block(tone)) return tone;
                    return null;
                }
                public boolean write(SanctuaryLightingPlan.Socket s,SanctuaryLightingPlan.Tone tone) {
                    return level.setBlock(anchor.offset(s.x(),s.y(),s.z()),block(tone).defaultBlockState(),Block.UPDATE_CLIENTS);
                }
            });
        }
        long now=level.getGameTime();
        if(now<lastTick) {pulse=null;pulseUntil=0;}
        lastTick=now;
        var wards=state.wards()==null ? null : state.wards().snapshot();
        if(wards!=null && wards.completed().size()>completed) {
            completed=wards.completed().size();pulse=wards.completed().getLast().status();pulseUntil=now+120;
        }
        if(now>=pulseUntil) pulse=null;
        boolean held=state.isQuarantined() || state.clock()!=null && (state.clock().phase()==WorldBossClock.Phase.HELD || state.clock().phase()==WorldBossClock.Phase.REGROUP);
        boolean preparing=state.clock()!=null && state.clock().phase()==WorldBossClock.Phase.PREPARING;
        double hp=state.pool()==null ? 100 : Math.clamp(100.0*state.pool().current()/state.pool().max(),0,100);
        // Inactive recovery also reconciles known palette panes to their authored baseline.
        var tone=!state.active() ? SanctuaryLightingPlan.Tone.GOLD : SanctuaryLightingPlan.tone(held,preparing,hp,wards!=null && wards.active()!=null,pulse);
        lease.apply(tone);
        EDITS.remember(event,lease);
    }
    static void clear() {
        if(lease!=null) {lease.restore();EDITS.remember(event,lease);if(!lease.restored()) return;}
        lease=null;owner=null;origin=null;event=null;completed=0;lastTick=0;pulseUntil=0;pulse=null;
    }
    private static Block block(SanctuaryLightingPlan.Tone tone) {
        return switch(tone) {
            case GOLD -> Blocks.YELLOW_STAINED_GLASS;
            case VIOLET -> Blocks.PURPLE_STAINED_GLASS;
            case CRIMSON -> Blocks.RED_STAINED_GLASS;
            case DIM -> Blocks.BLACK_STAINED_GLASS;
        };
    }
}
