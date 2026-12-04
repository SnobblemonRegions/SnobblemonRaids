package com.cobbleraids.veilclient;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** One personal, depth-tested destination beacon. No entities, server particles, or through-wall outlines. */
final class WardGuidanceRenderer {
 private static final ResourceLocation SILK=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_silk.png");
 private static final ResourceLocation MOTE=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_mote.png");
 private static final MultiBufferSource.BufferSource DRAW=MultiBufferSource.immediate(new ByteBufferBuilder(1<<16));
 private static int quads;
 private static boolean failed;
 private WardGuidanceRenderer() {}
 static int lastQuads() {return quads;}
 static void render(WorldRenderContext context) {
  quads=0;var p=WardGuidanceClient.frame();if(p==null) {failed=false;return;}
  if(failed || !p.role().destination() || p.detail()==0)return;
  var poses=context.matrixStack();if(poses==null)return;
  Vec3 camera=context.camera().getPosition(),eye=camera.subtract(p.targetX(),p.targetY(),p.targetZ());
  double time=DistortionVeilClient.millis()/1000.0,pulse=.5+.5*Math.sin(time*2);
  boolean channel=WardGuidanceVisual.channeling(p.role());double progress=channel?WardGuidanceVisual.channel(WardGuidanceClient.channelRemaining()):0;
  int segments=p.detail()==2?32:12,color=channel?0xFFE2A0:p.role()==com.cobbleraids.visual.protocol.WardGuidanceRole.PYLON || p.role()==com.cobbleraids.visual.protocol.WardGuidanceRole.FOCUS?0xD6AEFF:0x9DEBC3;
  poses.pushPose();
  try {
   poses.translate(p.targetX()-camera.x,p.targetY()-camera.y,p.targetZ()-camera.z);
   var silk=DRAW.getBuffer(RenderType.entityTranslucentEmissive(SILK));
   for(int i=0;i<segments;i++) {
    double a=i*Math.PI*2/segments,b=(i+1)*Math.PI*2/segments;
    int tint=channel && i/(double)segments<progress?0xFFF0BD:color;
    quad(poses,silk,new Vec3(Math.cos(a)*1.12,.08,Math.sin(a)*1.12),new Vec3(Math.cos(a)*1.36,.08,Math.sin(a)*1.36),
     new Vec3(Math.cos(b)*1.36,.08,Math.sin(b)*1.36),new Vec3(Math.cos(b)*1.12,.08,Math.sin(b)*1.12),tint,channel?.85:.65,0,1);
   }
   Vec3 side=new Vec3(eye.z,0,-eye.x);side=side.lengthSqr()<1e-8?new Vec3(.4,0,0):side.normalize().scale(.4);
   quad(poses,silk,new Vec3(0,.2,0).subtract(side),new Vec3(0,.2,0).add(side),new Vec3(0,6,0).add(side.scale(.5)),new Vec3(0,6,0).subtract(side.scale(.5)),color,.6+pulse*.2,time*.12,time*.12+2);
   DRAW.endBatch();var mote=DRAW.getBuffer(RenderType.entityTranslucentEmissive(MOTE));
   Vec3 at=new Vec3(0,5.6+Math.sin(time)*.16,0);
   dot(poses,mote,at,eye,1.4,color,.25);dot(poses,mote,at,eye,.55,color,.95);
   if(p.detail()==2)dot(poses,mote,at,eye,.16,0xFFF4D4,1);
  }catch(RuntimeException failure) {failed=true;DistortionVeilClient.reportFault("ward-destination",failure);}
  finally {
   try {DRAW.endBatch();}catch(RuntimeException failure) {failed=true;DistortionVeilClient.reportFault("ward-destination-flush",failure);}
   finally {poses.popPose();}
  }
 }
 private static void dot(PoseStack poses,VertexConsumer out,Vec3 at,Vec3 eye,double size,int color,double alpha) {
  Vec3 normal=eye.subtract(at);normal=normal.lengthSqr()<1e-8?new Vec3(0,0,1):normal.normalize();
  Vec3 right=new Vec3(0,1,0).cross(normal);right=right.lengthSqr()<1e-8?new Vec3(1,0,0):right.normalize();Vec3 up=normal.cross(right).normalize().scale(size);right=right.scale(size);
  quad(poses,out,at.subtract(right).subtract(up),at.add(right).subtract(up),at.add(right).add(up),at.subtract(right).add(up),color,alpha,0,1);
 }
 private static void quad(PoseStack poses,VertexConsumer out,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double alpha,double va,double vb) {
  quads++;int argb=((int)(Math.clamp(alpha,0,1)*255)<<24)|color;
  vertex(poses,out,a,argb,0,(float)va);vertex(poses,out,b,argb,1,(float)va);vertex(poses,out,c,argb,1,(float)vb);vertex(poses,out,d,argb,0,(float)vb);
 }
 private static void vertex(PoseStack poses,VertexConsumer out,Vec3 p,int color,float u,float v) {
  out.addVertex(poses.last(),(float)p.x,(float)p.y,(float)p.z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(poses.last(),0,1,0);
 }
}
