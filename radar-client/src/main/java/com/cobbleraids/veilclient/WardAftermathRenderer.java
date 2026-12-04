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

/** Earned gold tracery or crimson scars remain in the architecture. Held scenes are quiet and still. */
final class WardAftermathRenderer {
 private static final ResourceLocation SILK=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_silk.png");
 private static final ResourceLocation MOTE=ResourceLocation.fromNamespaceAndPath("cobbleraids_radar","textures/worldboss/veil_mote.png");
 private static final MultiBufferSource.BufferSource DRAW=MultiBufferSource.immediate(new ByteBufferBuilder(1<<16));
 private static int quads;
 private static boolean failed;
 private WardAftermathRenderer() {}
 static int lastQuads() {return quads;}
 static void render(WorldRenderContext context) {
  quads=0;if(failed)return;
  var state=WardAftermathClient.frame();var veil=DistortionVeilClient.frame();
  if(state==null || veil==null || veil.detail()==0 || state.first()==0 && state.second()==0 || EntrancePreviewClient.choreographyAge()>=0)return;
  var poses=context.matrixStack();if(poses==null)return;
  Vec3 camera=context.camera().getPosition(),eye=camera.subtract(veil.x(),veil.y(),veil.z());
  double age=state.held()?0:DistortionVeilClient.seconds(),opacity=state.opacity()*(state.held()?.28:1);
  int budget=veil.detail()==2?224:72;poses.pushPose();
  try {
   poses.translate(veil.x()-camera.x,veil.y()-camera.y,veil.z()-camera.z);
   var silk=DRAW.getBuffer(RenderType.entityTranslucentEmissive(SILK));int segments=veil.detail()==2?32:8;
   for(int ward=0;ward<2;ward++) {
    int result=ward==0?state.first():state.second();if(result==0)continue;
    for(int arm=0;arm<2;arm++)for(int i=0;i<segments;i++) {
     double u=i/(double)segments,v=(i+1)/(double)segments;
     Vec3 a=trace(ward,arm,u,result,age),b=trace(ward,arm,v,result,age),side=new Vec3(-(b.z-a.z),0,b.x-a.x).normalize().scale(.22+.2*Math.sin(Math.PI*(u+v)/2));
     double alpha=opacity*.64*Math.sin(Math.PI*(u+v)/2);if(alpha<.005 || quads>=budget)continue;quads++;
     int color=((int)(alpha*255)<<24)|color(result);float va=(float)(u*2-age*.018),vb=(float)(v*2-age*.018);
     vertex(poses,silk,a.subtract(side),color,0,va);vertex(poses,silk,a.add(side),color,1,va);vertex(poses,silk,b.add(side),color,1,vb);vertex(poses,silk,b.subtract(side),color,0,vb);
    }
   }
   DRAW.endBatch();var mote=DRAW.getBuffer(RenderType.entityTranslucentEmissive(MOTE));
   for(int i=0;i<EntranceArchitecture.LIGHTS.length;i++) {
    if(i%(veil.detail()==2?2:6)!=0)continue;
    var socket=EntranceArchitecture.LIGHTS[i];int result=state.ribResult(socket.rib());if(result==0)continue;
    double breath=state.held()?1:.87+.13*Math.sin(age*.45+socket.rib());
    dot(poses,mote,new Vec3(socket.x()+socket.nx()*.72,socket.y()+.5,socket.z()+socket.nz()*.72),eye,1.15,color(result),opacity*.55*breath,budget);
   }
   int petals=veil.detail()==2?24:8;
   for(int i=0;i<petals;i++) {
    int result=i%2==0?state.first():state.second();if(result==0)continue;
    double angle=i*Math.PI*2/petals;
    dot(poses,mote,new Vec3(Math.cos(angle)*7.1,28.5+Math.sin(angle)*7.1,-105.9),eye,.85,color(result),opacity*.5,budget);
   }
  }catch(RuntimeException failure) {failed=true;WardAftermathClient.fault(failure);}
  finally {
   try {DRAW.endBatch();}catch(RuntimeException failure) {failed=true;WardAftermathClient.fault(failure);}
   finally {poses.popPose();}
  }
 }
 private static int color(int result) {return result==1?0xFFE0A0:0xDC6B91;}
 private static Vec3 trace(int ward,int arm,double u,int result,double age) {
  double angle=ward*.78+arm*Math.PI+u*(result==1?2.3:1.2)+Math.sin(u*12-age*.20)*.025;
  double radius=(result==1?19:28)+(result==1?9:14)*u;
  return new Vec3(Math.cos(angle)*radius,.26+(result==1?1.7*Math.sin(Math.PI*u):.08*Math.sin(u*18)),Math.sin(angle)*radius);
 }
 private static void dot(PoseStack poses,VertexConsumer out,Vec3 at,Vec3 eye,double size,int color,double alpha,int budget) {
  if(quads>=budget || alpha<.005)return;quads++;Vec3 normal=eye.subtract(at).normalize(),right=new Vec3(0,1,0).cross(normal);
  if(right.lengthSqr()<1e-8)right=new Vec3(1,0,0);right=right.normalize().scale(size);Vec3 up=normal.cross(right).normalize().scale(size);
  int argb=((int)(Math.clamp(alpha,0,1)*255)<<24)|color;
  vertex(poses,out,at.subtract(right).subtract(up),argb,0,1);vertex(poses,out,at.add(right).subtract(up),argb,1,1);vertex(poses,out,at.add(right).add(up),argb,1,0);vertex(poses,out,at.subtract(right).add(up),argb,0,0);
 }
 private static void vertex(PoseStack poses,VertexConsumer out,Vec3 at,int color,float u,float v) {
  out.addVertex(poses.last(),(float)at.x,(float)at.y,(float)at.z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(poses.last(),0,1,0);
 }
}
