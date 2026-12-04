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

/** Depth-tested textured entrance ritual. Bounded local quads, no particles/entities/block writes. */
final class EntranceRitualRenderer {
 private static final ResourceLocation MOTE=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_mote.png");
 private static final ResourceLocation SILK=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_silk.png");
 private static final MultiBufferSource.BufferSource DRAW=MultiBufferSource.immediate(new ByteBufferBuilder(1<<18));
 private static boolean failed;
 private static int lastQuads;
 private EntranceRitualRenderer() {}
 static int lastQuads() {return lastQuads;}
 static void render(WorldRenderContext context) {
  lastQuads=0;if(failed)return;
  var scene=DistortionVeilClient.frame();long age=EntrancePreviewClient.choreographyAge();
  if(scene==null || scene.detail()==0 || age<0)return;
  var score=EntranceChoreography.at(age);if(score.strength()<=0)return;
  var poses=context.matrixStack();if(poses==null)return;
  Vec3 camera=context.camera().getPosition();Vec3 eye=camera.subtract(scene.x(),scene.y(),scene.z());
  poses.pushPose();
  try {
   poses.translate(scene.x()-camera.x,scene.y()-camera.y,scene.z()-camera.z);
   int budget=scene.detail()==2?640:160;
   var silk=DRAW.getBuffer(RenderType.entityTranslucentEmissive(SILK));
   // Broad torn sheets behind the real boss frame its silhouette; no duplicate actor or opaque screen flash.
   int riftSegments=scene.detail()==2?48:12;
   for(int side:new int[]{-1,1})for(int step=0;step<riftSegments;step++) {
    double u=step/(double)riftSegments,v=(step+1)/(double)riftSegments;
    Vec3 a=rift(side,u,age),b=rift(side,v,age),across=new Vec3(b.y-a.y,-(b.x-a.x),0).normalize();
    double width=.25+2.0*Math.pow(Math.sin(Math.PI*(u+v)/2),.8);
    across=across.scale(width);
    double alpha=score.riftEnergy()*.88*Math.pow(Math.sin(Math.PI*(u+v)/2),.7);
    if(alpha<.005 || lastQuads>=budget)continue;lastQuads++;
    int color=((int)(alpha*255)<<24)|(side<0?0xBD93FF:0xD4ABFF);
    float va=(float)(u*2.3-age*.00012),vb=(float)(v*2.3-age*.00012);
    vertex(poses,silk,a.subtract(across),color,0,va);vertex(poses,silk,a.add(across),color,1,va);
    vertex(poses,silk,b.add(across),color,1,vb);vertex(poses,silk,b.subtract(across),color,0,vb);
   }
   int segments=scene.detail()==2?48:16;
   for(int arm=0;arm<3;arm++)for(int i=0;i<segments;i++) {
    double u=i/(double)segments,v=(i+1)/(double)segments;
    Vec3 a=spiral(arm,u,age),b=spiral(arm,v,age),side=new Vec3(-(b.z-a.z),0,b.x-a.x).normalize().scale(.28+.15*Math.sin(u*18-age*.002));
    double alpha=score.sealEnergy()*.78*Math.sin(Math.PI*(u+v)/2);
    if(alpha<.005 || lastQuads>=budget)continue;lastQuads++;
    int color=((int)(alpha*255)<<24)|(arm==1?0xDBB77C:0xB79CFF);
    float va=(float)(u*3-age*.00022),vb=(float)(v*3-age*.00022);
    vertex(poses,silk,a.subtract(side),color,0,va);vertex(poses,silk,a.add(side),color,1,va);
    vertex(poses,silk,b.add(side),color,1,vb);vertex(poses,silk,b.subtract(side),color,0,vb);
   }
   DRAW.endBatch();
   var out=DRAW.getBuffer(RenderType.entityTranslucentEmissive(MOTE));
   // Three broken inward spirals, drawn in soft textured points rather than a solid rotating dial.
   int count=scene.detail()==2?18:6;
   for(int arm=0;arm<3;arm++)for(int i=0;i<count;i++) {
    double u=i/(double)count,angle=arm*Math.PI*2/3+u*4.9-age*.00012;
    double radius=(5+22*u)*(1-.18*Math.sin(Math.PI*Math.min(1,age/9000.0)));
    double wave=.5+.5*Math.sin(u*24-age*.003+arm);
    dot(poses,out,new Vec3(Math.cos(angle)*radius,.18+.12*wave,Math.sin(angle)*radius),eye,
     .30+.38*wave,i%7==0?0xFFE1A0:0xD2B5FF,score.sealEnergy()*(.36+.48*wave)*Math.sin(Math.PI*u),budget);
   }
   // A directional wave follows the actual entrance axis from the processional threshold to the boss.
   int points=scene.detail()==2?32:12,lanes=scene.detail()==2?3:1;
   for(int lane=0;lane<lanes;lane++)for(int i=0;i<points;i++) {
    double z=4+64*i/(double)(points-1),distance=z-score.processionHead();
    double wave=Math.exp(-distance*distance/85.0),x=(lane-(lanes-1)/2.0)*.7+.12*Math.sin(z*.4-age*.001);
    dot(poses,out,new Vec3(x,.22,z),eye,.38+1.05*wave,wave>.5?0xFFE2A0:0xB37AFF,
     score.sealEnergy()*(.18+.68*wave),budget);
   }
   // Exact authored pane faces: a rising wave wakes the ribs in sequence. Backing light remains safe.
   for(int i=0;i<EntranceArchitecture.LIGHTS.length;i++) {
    if(scene.detail()==1 && i%3!=0)continue;
    var socket=EntranceArchitecture.LIGHTS[i];double energy=EntranceChoreography.ribEnergy(age,socket.rib(),socket.y());
    if(energy<.005)continue;
    Vec3 at=new Vec3(socket.x()+socket.nx()*.56,socket.y()+.5,socket.z()+socket.nz()*.56);
    double crest=Math.exp(-Math.pow((age-3100-socket.rib()*260)/95.0-socket.y(),2)/18.0);
    dot(poses,out,at,eye,.95+1.35*crest,0xDAC2FF,energy*(.55+.35*crest),budget);
   }
   // A narrow moving filament connects each rib's two authored lamp banks.
   if(scene.detail()==2)for(int rib=0;rib<6;rib++) {
    var low=EntranceArchitecture.LIGHTS[rib*18+4];var high=EntranceArchitecture.LIGHTS[rib*18+13];
    double head=(age-2500-rib*260)/4000.0;
    for(int step=0;step<16;step++) {
     double u=step/15.0,pulse=Math.exp(-Math.pow(u-head,2)/.016);
     Vec3 at=new Vec3(low.x()+(high.x()-low.x())*u+low.nx()*.8,
      low.y()+.5+(high.y()-low.y())*u,low.z()+(high.z()-low.z())*u+low.nz()*.8);
     dot(poses,out,at,eye,.5+.8*pulse,0xE0C5FF,score.strength()*pulse*.78*Math.sin(Math.PI*u),budget);
    }
   }
   // Rose-window tracery resolves into a warm halo, clear of its masonry reveal and depth tested.
   int petals=scene.detail()==2?24:8;
   for(int i=0;i<petals;i++) {
    double angle=i*Math.PI*2/petals;
    dot(poses,out,new Vec3(Math.cos(angle)*7.1,28.5+Math.sin(angle)*7.1,-105.9),eye,
     1.05+.30*Math.sin(age*.0007+i),i%3==0?0xFFE1A0:0xCEB3FF,score.roseEnergy()*.78,budget);
   }
  } catch(RuntimeException failure) {failed=true;DistortionVeilClient.reportFault("entrance-ritual",failure);}
  finally {
   try {DRAW.endBatch();}catch(RuntimeException failure) {failed=true;DistortionVeilClient.reportFault("entrance-ritual-flush",failure);}
   finally {poses.popPose();}
  }
 }
 private static Vec3 rift(int side,double u,long age) {
  double edge=Math.sin(Math.PI*u);
  return new Vec3(side*(16-10*edge+.6*Math.sin(u*9-age*.0007)*edge),2+32*u,-9+4*edge+.7*Math.sin(u*11-age*.0005));
 }
 private static Vec3 spiral(int arm,double u,long age) {
  double angle=arm*Math.PI*2/3+u*4.9-age*.00012,radius=(5+22*u)*(1-.18*Math.sin(Math.PI*Math.min(1,age/9000.0)));
  return new Vec3(Math.cos(angle)*radius,.12,Math.sin(angle)*radius);
 }
 private static void dot(PoseStack poses,VertexConsumer out,Vec3 at,Vec3 eye,double size,int color,double opacity,int budget) {
  if(lastQuads>=budget || opacity<.005)return;lastQuads++;
  Vec3 normal=eye.subtract(at).normalize(),right=new Vec3(0,1,0).cross(normal);
  if(right.lengthSqr()<1e-8)right=new Vec3(1,0,0);
  right=right.normalize().scale(size);Vec3 up=normal.cross(right).normalize().scale(size);
  int argb=((int)(Math.clamp(opacity,0,1)*255)<<24)|color;
  vertex(poses,out,at.subtract(right).subtract(up),argb,0,1);vertex(poses,out,at.add(right).subtract(up),argb,1,1);
  vertex(poses,out,at.add(right).add(up),argb,1,0);vertex(poses,out,at.subtract(right).add(up),argb,0,0);
 }
 private static void vertex(PoseStack poses,VertexConsumer out,Vec3 at,int color,float u,float v) {
  out.addVertex(poses.last(),(float)at.x,(float)at.y,(float)at.z).setColor(color).setUv(u,v)
   .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(poses.last(),0,1,0);
 }
}
