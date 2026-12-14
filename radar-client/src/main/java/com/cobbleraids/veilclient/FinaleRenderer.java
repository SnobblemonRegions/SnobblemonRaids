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

/** A closing rift and architectural response at the real event anchor; never a duplicate Pokemon. */
final class FinaleRenderer {
 private static final ResourceLocation SILK=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_silk.png");
 private static final ResourceLocation MOTE=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_mote.png");
 private static final MultiBufferSource.BufferSource DRAW=MultiBufferSource.immediate(new ByteBufferBuilder(1<<18));
 private static int quads;
 private static boolean failed;
 private FinaleRenderer() {}
 static int lastQuads() {return quads;}
 static void render(WorldRenderContext context) {
  quads=0;if(failed)return;var cue=FinaleClient.frame();long age=FinaleClient.age();
  if(cue==null || cue.detail()==0 || age<0)return;var score=FinaleChoreography.at(age,cue.kind());if(score.strength()<=0)return;
  var poses=context.matrixStack();if(poses==null)return;Vec3 camera=context.camera().getPosition(),eye=camera.subtract(cue.x(),cue.y(),cue.z());
  int budget=cue.detail()==2?480:128,segments=cue.detail()==2?48:12;
  boolean actor=cue.kind()==0 && FinaleActor.playing();var performance=FinaleActorTrack.at(age,cue.kind());
  int groundSegments=actor?(cue.detail()==2?32:8):segments;
  poses.pushPose();
  try {
   poses.translate(cue.x()-camera.x,cue.y()-camera.y,cue.z()-camera.z);
   var silk=DRAW.getBuffer(RenderType.entityTranslucentEmissive(SILK));
   for(int side:new int[]{-1,1})for(int i=0;i<segments;i++) {
    double u=i/(double)segments,v=(i+1)/(double)segments;
    Vec3 a=rift(side,u,score.rift()),b=rift(side,v,score.rift());Vec3 across=new Vec3(b.y-a.y,-(b.x-a.x),0).normalize().scale(.35+.8*Math.sin(Math.PI*(u+v)/2));
    strip(poses,silk,a,b,across,0xBE9CFF,score.rift()*.92*Math.sin(Math.PI*(u+v)/2),u*3-age*.00015,v*3-age*.00015,budget);
   }
   for(int arm=0;arm<3;arm++)for(int i=0;i<groundSegments;i++) {
    double u=i/(double)groundSegments,v=(i+1)/(double)groundSegments;Vec3 a=trace(arm,u,age,cue.kind(),score.progress()),b=trace(arm,v,age,cue.kind(),score.progress());
    Vec3 side=new Vec3(-(b.z-a.z),0,b.x-a.x).normalize().scale(.45+.35*Math.sin(Math.PI*(u+v)/2));
    int color=cue.kind()==0 && score.gold()>.4?0xFFE2A0:cue.kind()==1?0xD78AC4:0xCBB0FF;
    strip(poses,silk,a,b,side,color,score.strength()*.85*Math.sin(Math.PI*(u+v)/2),u*3-age*.00022,v*3-age*.00022,budget);
   }
   if(actor) {
    int turns=cue.detail()==2?32:8;
    for(int arm=0;arm<2;arm++)for(int i=0;i<turns;i++) {
     double u=i/(double)turns,v=(i+1)/(double)turns;
     Vec3 a=binding(arm,u,age,score.gold(),performance),b=binding(arm,v,age,score.gold(),performance);
     Vec3 side=b.subtract(a).cross(eye.subtract(a.add(b).scale(.5)));
     if(side.lengthSqr()<1e-8)side=new Vec3(1,0,0);
     strip(poses,silk,a,b,side.normalize().scale((.65+.3*Math.sin(Math.PI*(u+v)/2))*performance.scale()),0xFFF0C1,
      score.gold()*.95*Math.sin(Math.PI*(u+v)/2),u*3-age*.0003,v*3-age*.0003,budget);
    }
   }
   // Six flowing links reconnect the actual architectural ribs. Escape pulls the same contour back into the gate.
   int links=cue.detail()==2?16:4;
   for(int rib=0;rib<6;rib++) {
    var socket=EntranceArchitecture.LIGHTS[rib*18+4];
    double head=Math.clamp((age-1200-rib*140)/4500.0,0,1);if(cue.kind()==1)head=1-head;
    for(int i=0;i<links;i++) {
     double u=i/(double)links,v=(i+1)/(double)links,crest=Math.exp(-Math.pow((u+v)/2-head,2)/.04);
     Vec3 a=link(socket,u,rib,age),b=link(socket,v,rib,age),side=b.subtract(a).cross(eye.subtract(a.add(b).scale(.5)));
     if(side.lengthSqr()<1e-8)side=new Vec3(-(b.z-a.z),0,b.x-a.x);
     if(side.lengthSqr()<1e-8)side=new Vec3(1,0,0);
     side=side.normalize().scale(.48+.55*crest);
     strip(poses,silk,a,b,side,cue.kind()==0?0xFFE9B4:0xC79DFF,
      (cue.kind()==0?score.gold():score.strength()*(1-score.progress()))*(.23+.65*crest)*Math.sin(Math.PI*(u+v)/2),u*3-age*.0002,v*3-age*.0002,budget);
    }
   }
   DRAW.endBatch();var mote=DRAW.getBuffer(RenderType.entityTranslucentEmissive(MOTE));
   int beads=actor?(cue.detail()==2?8:2):(cue.detail()==2?16:4);
   for(int arm=0;arm<3;arm++)for(int i=0;i<beads;i++) {
    double u=(i+.5)/beads,wave=.5+.5*Math.sin(u*23-age*.002+arm);
    dot(poses,mote,trace(arm,u,age,cue.kind(),score.progress()),eye,.5+.65*wave,cue.kind()==0?0xFFE6AD:0xD4A9FF,score.strength()*(.45+.45*wave),budget);
   }
   if(actor)for(int arm=0;arm<2;arm++)for(int i=0;i<(cue.detail()==2?6:2);i++) {
    double u=(i/(cue.detail()==2?6.0:2.0)+age*.00012)%1;
    dot(poses,mote,binding(arm,u,age,score.gold(),performance),eye,.55*performance.scale(),0xFFF5D2,score.gold()*.9*Math.sin(Math.PI*u),budget);
   }
   for(int i=0;i<EntranceArchitecture.LIGHTS.length;i++) {
    if(i%(cue.detail()==2?2:6)!=0)continue;var s=EntranceArchitecture.LIGHTS[i];
    double wave=.35+.65*Math.exp(-Math.pow((age-1200-s.rib()*180)/140.0-s.y(),2)/15.0);
    dot(poses,mote,new Vec3(s.x()+s.nx()*.72,s.y()+.5,s.z()+s.nz()*.72),eye,1.1+.7*wave,cue.kind()==0?0xFFE1A0:0xD29AFF,
     (cue.kind()==0?score.gold():score.strength()*(1-score.progress()))*wave*.8,budget);
   }
   int petals=cue.detail()==2?24:8;
   for(int i=0;i<petals;i++) {
    double angle=i*Math.PI*2/petals;
    dot(poses,mote,new Vec3(Math.cos(angle)*7.1,28.5+Math.sin(angle)*7.1,-105.9),eye,1.4,cue.kind()==0?0xFFE7B7:0xCC97FF,
     (cue.kind()==0?score.gold():score.rift()*.5)*.8,budget);
   }
  }catch(RuntimeException failure) {failed=true;FinaleClient.fault(failure);}
  finally {
   try {DRAW.endBatch();}catch(RuntimeException failure) {failed=true;FinaleClient.fault(failure);}
   finally {poses.popPose();}
  }
 }
 private static Vec3 binding(int arm,double u,long age,double gold,FinaleActorTrack.Frame actor) {
  double angle=arm*Math.PI+u*Math.PI*2.6+age*.00065,radius=(14-3*gold)*actor.scale();
  return new Vec3(Math.cos(angle)*radius,(2+22*u)*actor.scale()+actor.height(),Math.sin(angle)*radius+actor.depth());
 }
 private static Vec3 rift(int side,double u,double energy) {double wave=Math.sin(Math.PI*u);return new Vec3(side*(.5+9*energy)*wave,1+32*u,-9+2*wave);}
 private static Vec3 link(EntranceArchitecture.Socket socket,double u,int rib,long age) {
  double wave=Math.sin(Math.PI*u),sway=Math.sin(u*10-age*.0008+rib)*wave*.45;
  return new Vec3((socket.x()+socket.nx()*.8)*u+sway,.6+(socket.y()+2.4)*u+wave*(10+rib%2*3),(socket.z()+socket.nz()*.8)*u-sway);
 }
 private static Vec3 trace(int arm,double u,long age,int kind,double progress) {
  double angle=arm*Math.PI*2/3+u*3.5-age*.00012,radius=4+(kind==0?30*(1-.65*progress):16+28*progress)*u;
  return new Vec3(Math.cos(angle)*radius,.3+(kind==0?2.2:1.1)*Math.sin(Math.PI*u),Math.sin(angle)*radius);
 }
 private static void strip(PoseStack poses,VertexConsumer out,Vec3 a,Vec3 b,Vec3 side,int color,double alpha,double va,double vb,int budget) {
  if(quads>=budget || alpha<.005)return;quads++;int argb=((int)(Math.clamp(alpha,0,1)*255)<<24)|color;
  vertex(poses,out,a.subtract(side),argb,0,(float)va);vertex(poses,out,a.add(side),argb,1,(float)va);vertex(poses,out,b.add(side),argb,1,(float)vb);vertex(poses,out,b.subtract(side),argb,0,(float)vb);
 }
 private static void dot(PoseStack poses,VertexConsumer out,Vec3 at,Vec3 eye,double size,int color,double alpha,int budget) {
  if(quads>=budget || alpha<.005)return;quads++;Vec3 normal=eye.subtract(at).normalize(),right=new Vec3(0,1,0).cross(normal);
  if(right.lengthSqr()<1e-8)right=new Vec3(1,0,0);right=right.normalize().scale(size);Vec3 up=normal.cross(right).normalize().scale(size);
  int argb=((int)(Math.clamp(alpha,0,1)*255)<<24)|color;
  vertex(poses,out,at.subtract(right).subtract(up),argb,0,1);vertex(poses,out,at.add(right).subtract(up),argb,1,1);vertex(poses,out,at.add(right).add(up),argb,1,0);vertex(poses,out,at.subtract(right).add(up),argb,0,0);
 }
 private static void vertex(PoseStack poses,VertexConsumer out,Vec3 at,int color,float u,float v) {out.addVertex(poses.last(),(float)at.x,(float)at.y,(float)at.z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(poses.last(),0,1,0);}
}
