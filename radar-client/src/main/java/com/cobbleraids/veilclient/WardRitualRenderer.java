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

/** Textured flowing fractures and binding filaments. No flash, camera, block writes or extra actor. */
final class WardRitualRenderer {
 private static final ResourceLocation SILK=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_silk.png");
 private static final ResourceLocation MOTE=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_mote.png");
 private static final MultiBufferSource.BufferSource DRAW=MultiBufferSource.immediate(new ByteBufferBuilder(1<<17));
 private static int quads;
 private static boolean failed;
 private WardRitualRenderer() {}
 static int lastQuads() {return quads;}
 static void render(WorldRenderContext context) {
  quads=0;if(failed)return;
  var cue=WardPresentationClient.frame();var veil=DistortionVeilClient.frame();long age=WardPresentationClient.age();
  if(cue==null || veil==null || veil.detail()==0 || age<0)return;
  var score=WardChoreography.at(age,cue.serial(),cue.kind());if(score.strength()<=0)return;
  var poses=context.matrixStack();if(poses==null)return;
  Vec3 camera=context.camera().getPosition(),eye=camera.subtract(veil.x(),veil.y(),veil.z());
  int budget=veil.detail()==2?480:112,color=switch(cue.kind()) {case 1->0xFFE2A0;case 2->0xEC6C99;default->0xC8A0FF;};
  poses.pushPose();
  try {
   poses.translate(veil.x()-camera.x,veil.y()-camera.y,veil.z()-camera.z);
   var silk=DRAW.getBuffer(RenderType.entityTranslucentEmissive(SILK));
   int arms=cue.serial()==2?4:3,segments=veil.detail()==2?48:12;
   // Low sweeping fractures open toward the objective; success curls inward around the real boss.
   for(int arm=0;arm<arms;arm++)for(int step=0;step<segments;step++) {
    double u=step/(double)segments,v=(step+1)/(double)segments;
    Vec3 a=trace(arm,u,age,cue.kind(),cue.serial(),score.radius()),b=trace(arm,v,age,cue.kind(),cue.serial(),score.radius());
    Vec3 side=new Vec3(-(b.z-a.z),0,b.x-a.x).normalize().scale((cue.kind()==1?.8:.65)*(.4+Math.sin(Math.PI*(u+v)/2)));
    double alpha=score.strength()*.95*Math.sin(Math.PI*(u+v)/2);
    strip(poses,silk,a,b,side,color,alpha,u*3-age*.00025,v*3-age*.00025,budget);
   }
   // Three strands converge on the real pylon, raised gently above the floor rather than obscuring the battlefield.
   int links=veil.detail()==2?32:8;
   for(int strand=0;strand<3;strand++)for(int step=0;step<links;step++) {
    double u=step/(double)links,v=(step+1)/(double)links;
    Vec3 a=link(u,strand,age,cue.pylonX(),cue.pylonY(),cue.pylonZ()),b=link(v,strand,age,cue.pylonX(),cue.pylonY(),cue.pylonZ());
    Vec3 side=new Vec3(-(b.z-a.z),0,b.x-a.x).normalize().scale(.19);
    double alpha=score.strength()*.8*Math.sin(Math.PI*(u+v)/2);
    strip(poses,silk,a,b,side,color,alpha,u*4-age*.00045,v*4-age*.00045,budget);
   }
   DRAW.endBatch();var mote=DRAW.getBuffer(RenderType.entityTranslucentEmissive(MOTE));
   int beads=veil.detail()==2?10:3;
   for(int arm=0;arm<arms;arm++)for(int i=0;i<beads;i++) {
    double u=(i+.5)/beads,wave=.5+.5*Math.sin(u*17-age*.003+arm);
    Vec3 at=trace(arm,u,age,cue.kind(),cue.serial(),score.radius());
    dot(poses,mote,at,eye,.5+.55*wave,cue.kind()==1?0xFFF0C3:cue.kind()==2?0xFF9AB3:0xE6D5FF,score.strength()*(.5+.4*wave)*Math.sin(Math.PI*u),budget);
   }
   // The architectural wave is staggered, with a different direction for each result.
   for(int i=0;i<EntranceArchitecture.LIGHTS.length;i++) {
    if(i%(veil.detail()==2?2:9)!=0)continue;
    var socket=EntranceArchitecture.LIGHTS[i];double order=cue.kind()==1?5-socket.rib():socket.rib();
    double crest=Math.exp(-Math.pow((age-250-order*120)/32.0-socket.y(),2)/35.0);
    dot(poses,mote,new Vec3(socket.x()+socket.nx()*.7,socket.y()+.5,socket.z()+socket.nz()*.7),eye,
     .6+crest*1.25,color,score.strength()*(.16+.70*crest),budget);
   }
   // Gold answers from the cathedral only after an actual success (or a clearly labelled rehearsal).
   if(cue.kind()==1)for(int i=0;i<(veil.detail()==2?24:8);i++) {
    double angle=i*Math.PI*2/(veil.detail()==2?24:8);
    dot(poses,mote,new Vec3(Math.cos(angle)*7.1,28.5+Math.sin(angle)*7.1,-105.9),eye,1.2,color,score.strength()*.8,budget);
   }
  }catch(RuntimeException failure) {failed=true;WardPresentationClient.fault(failure);}
  finally {
   try {DRAW.endBatch();}catch(RuntimeException failure) {failed=true;WardPresentationClient.fault(failure);}
   finally {poses.popPose();}
  }
 }
 private static Vec3 trace(int arm,double u,long age,int kind,int serial,double radius) {
  double angle=arm*Math.PI*2/(serial==2?4:3)+u*(kind==1?4.4:1.7)+(serial-1)*.6+Math.sin(u*9-age*.001)*.10;
  double r=4+radius*u,y=kind==1?1+Math.sin(Math.PI*u)*(12+8*u):.32+.12*Math.sin(u*14-age*.002);
  return new Vec3(Math.cos(angle)*r,y,Math.sin(angle)*r);
 }
 private static Vec3 link(double u,int strand,long age,double px,double py,double pz) {
  double wave=Math.sin(Math.PI*u),angle=u*9-age*.0013+strand*2.094;
  return new Vec3(px*u+Math.cos(angle)*wave*.9,.35+(py+1.4)*u+wave*(1.1+Math.sin(angle)*.4),pz*u+Math.sin(angle)*wave*.9);
 }
 private static void strip(PoseStack poses,VertexConsumer out,Vec3 a,Vec3 b,Vec3 side,int color,double alpha,double va,double vb,int budget) {
  if(quads>=budget || alpha<.005)return;quads++;int argb=((int)(Math.clamp(alpha,0,1)*255)<<24)|color;
  vertex(poses,out,a.subtract(side),argb,0,(float)va);vertex(poses,out,a.add(side),argb,1,(float)va);
  vertex(poses,out,b.add(side),argb,1,(float)vb);vertex(poses,out,b.subtract(side),argb,0,(float)vb);
 }
 private static void dot(PoseStack poses,VertexConsumer out,Vec3 at,Vec3 eye,double size,int color,double alpha,int budget) {
  if(quads>=budget || alpha<.005)return;quads++;Vec3 normal=eye.subtract(at).normalize(),right=new Vec3(0,1,0).cross(normal);
  if(right.lengthSqr()<1e-8)right=new Vec3(1,0,0);right=right.normalize().scale(size);Vec3 up=normal.cross(right).normalize().scale(size);
  int argb=((int)(Math.clamp(alpha,0,1)*255)<<24)|color;
  vertex(poses,out,at.subtract(right).subtract(up),argb,0,1);vertex(poses,out,at.add(right).subtract(up),argb,1,1);
  vertex(poses,out,at.add(right).add(up),argb,1,0);vertex(poses,out,at.subtract(right).add(up),argb,0,0);
 }
 private static void vertex(PoseStack poses,VertexConsumer out,Vec3 p,int color,float u,float v) {
  out.addVertex(poses.last(),(float)p.x,(float)p.y,(float)p.z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(poses.last(),0,1,0);
 }
}
