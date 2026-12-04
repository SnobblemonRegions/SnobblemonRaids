package com.cobbleraids.veilclient;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** A camera-centred sky for the sanctuary alone; ordinary dimensions keep their native sky. */
final class WorldBossVoidSky {
    private static final ResourceLocation WHITE=ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");
    private static final ResourceLocation WISP=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/umbra_wisp.png");
    private static final MultiBufferSource.BufferSource DRAW=MultiBufferSource.immediate(new ByteBufferBuilder(1<<17));
    private static boolean failed;
    private WorldBossVoidSky() {}
    static void register() {
        DimensionRenderingRegistry.registerSkyRenderer(ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.fromNamespaceAndPath("cobbleraids","world_boss_realm")),WorldBossVoidSky::render);
    }
    private static void render(WorldRenderContext context) {
        if(failed) return;
        var poses=new PoseStack();
        poses.last().pose().set(context.positionMatrix());
        try {
            var sky=DRAW.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
            // Opaque gradient closes all six faces, including below a floating arena.
            for(int side=0;side<4;side++) {
                poses.pushPose();
                poses.mulPose(Axis.YP.rotationDegrees(side*90));
                vertex(poses,sky,-16,-16,16,0xFF30203F,0,1);
                vertex(poses,sky,16,-16,16,0xFF30203F,1,1);
                vertex(poses,sky,16,16,16,0xFF171025,1,0);
                vertex(poses,sky,-16,16,16,0xFF171025,0,0);
                poses.popPose();
            }
            flat(poses,sky,-16,0xFF30203F);flat(poses,sky,16,0xFF171025);
            DRAW.endBatch();
            var scene=DistortionVeilClient.frame();
            if(scene!=null && scene.detail()==0) return;
            double t=DistortionVeilClient.millis()/1000.0;
            var mist=DRAW.getBuffer(RenderType.entityTranslucentEmissive(WISP));
            // Two broad, soft currents, deliberately quieter than Giratina's local veil.
            int bands=scene!=null && scene.detail()==1?2:4;
            for(int band=0;band<bands;band++) for(int step=0;step<64;step++) {
                double a=step*Math.PI/32, b=(step+1)*Math.PI/32;
                double h=-1+band*1.5+.8*Math.sin(a*2+t*.018+band);
                double k=-1+band*1.5+.8*Math.sin(b*2+t*.018+band);
                int color=band%2==0?0x507D58B8:0x40583989;
                vertex(poses,mist,(float)(12*Math.cos(a)),(float)(h-1.2),(float)(12*Math.sin(a)),color,step/8f,1);
                vertex(poses,mist,(float)(12*Math.cos(b)),(float)(k-1.2),(float)(12*Math.sin(b)),color,(step+1)/8f,1);
                vertex(poses,mist,(float)(12*Math.cos(b)),(float)(k+1.2),(float)(12*Math.sin(b)),color,(step+1)/8f,0);
                vertex(poses,mist,(float)(12*Math.cos(a)),(float)(h+1.2),(float)(12*Math.sin(a)),color,step/8f,0);
            }
            DRAW.endBatch();
        } catch(RuntimeException failure) {
            failed=true;DistortionVeilClient.reportFault("world-boss-void-sky",failure);
        } finally {
            try {DRAW.endBatch();} catch(RuntimeException failure) {
                failed=true;DistortionVeilClient.reportFault("world-boss-void-sky-flush",failure);
            }
        }
    }
    private static void flat(PoseStack p,VertexConsumer out,float y,int color) {
        vertex(p,out,-16,y,-16,color,0,0);vertex(p,out,16,y,-16,color,1,0);
        vertex(p,out,16,y,16,color,1,1);vertex(p,out,-16,y,16,color,0,1);
    }
    private static void vertex(PoseStack p,VertexConsumer out,float x,float y,float z,int color,float u,float v) {
        out.addVertex(p.last(),x,y,z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(p.last(),0,1,0);
    }
}
