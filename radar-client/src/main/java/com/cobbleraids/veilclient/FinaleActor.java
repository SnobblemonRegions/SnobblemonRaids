package com.cobbleraids.veilclient;

import com.cobbleraids.visual.protocol.VeilPayload;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;

/** Render-only encore of the verified showpiece after removal. No spawn, tick, entity mutation or gameplay delay. */
public final class FinaleActor {
 private record Snapshot(Entity entity,VeilPayload scene,float yaw) {}
 private static final FinaleActorMemory<Snapshot> MEMORY=new FinaleActorMemory<>();
 private static final MultiBufferSource.BufferSource DRAW=MultiBufferSource.immediate(new ByteBufferBuilder(1<<20));
 private static boolean drawing,rendered,failed,removed;
 private static UUID played;
 private static long draws,lastAge=-1;
 private static int lastKind=-1;
 private static double scale,height,depth;
 private FinaleActor() {}
 private static FinaleActorMemory.Owner owner() {
  var mc=Minecraft.getInstance();return mc.level==null || mc.player==null || mc.getConnection()==null?null:new FinaleActorMemory.Owner(mc.level,mc.player,mc.getConnection());
 }
 static void remember(Entity entity,VeilPayload scene) {
  if(drawing || scene==null || !scene.active() || entity.isRemoved() || !Float.isFinite(entity.getYRot()))return;
  var owner=owner();if(owner==null)return;
  MEMORY.remember(scene.scene(),owner,new Snapshot(entity,scene,entity.getYRot()),DistortionVeilClient.millis());failed=false;
 }
 private static Snapshot current() {
  var owner=owner();if(owner==null) {clear();return null;}
  MEMORY.expire(owner,DistortionVeilClient.millis());var cue=FinaleClient.frame();
  if(cue==null) {if(played!=null)clear();return null;}
  if(failed || cue.detail()==0)return null;
  var source=MEMORY.read(cue.event(),owner,DistortionVeilClient.millis());
  if(source!=null)played=cue.cue();return source;
 }
 static boolean playing() {
  if(current()==null)return false;
  var cue=FinaleClient.frame();long age=FinaleClient.age();
  return cue!=null && age>=0 && FinaleActorTrack.at(age,cue.kind()).visible();
 }
 static VeilPayload sceneFor(Entity entity) {var source=drawing?current():null;return source!=null && source.entity()==entity?source.scene():null;}
 static long age(Entity entity) {var source=current();return source!=null && source.entity()==entity?FinaleClient.age():-1;}
 static void render(WorldRenderContext context) {
  rendered=false;removed=false;scale=0;height=0;depth=0;lastAge=-1;lastKind=-1;
  var source=current();if(source==null)return;
  var cue=FinaleClient.frame();long age=FinaleClient.age();if(cue==null || age<0)return;
  lastAge=age;lastKind=cue.kind();var score=FinaleActorTrack.at(lastAge,lastKind);if(!score.visible())return;
  var entity=source.entity();removed=entity.isRemoved();if(!removed)return; // Never draw a second copy while the server entity remains visible.
  var base=context.matrixStack();if(base==null)return;
  var camera=context.camera().getPosition();
  // Isolate the context's stack even if a third-party native entity layer fails mid-render.
  var poses=new PoseStack();poses.mulPose(base.last().pose());
  drawing=true;WingAttachments.openWorldPass();
  try {
   WingAttachments.begin(entity,entity.getX()-camera.x,entity.getY()-camera.y,entity.getZ()-camera.z,0,poses);
   poses.translate(cue.x()-camera.x,cue.y()-camera.y+score.height(),cue.z()-camera.z+score.depth());
   poses.scale((float)score.scale(),(float)score.scale(),(float)score.scale());
   var renderer=Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
   renderer.render(entity,source.yaw(),0,poses,DRAW,renderer.getPackedLightCoords(entity,0));
   rendered=true;draws++;scale=score.scale();height=score.height();depth=score.depth();
  }catch(RuntimeException failure) {failed=true;MEMORY.clear();DistortionVeilClient.reportFault("finale actor",failure);}
  finally {
   try {DRAW.endBatch();}catch(RuntimeException failure) {failed=true;MEMORY.clear();DistortionVeilClient.reportFault("finale actor flush",failure);}
   finally {
    try {WingAttachments.end();}
    catch(RuntimeException failure) {failed=true;MEMORY.clear();DistortionVeilClient.reportFault("finale actor restore",failure);}
    finally {WingAttachments.closeWorldPass();drawing=false;}
   }
  }
 }
 static void clear() {MEMORY.clear();played=null;failed=false;rendered=false;removed=false;lastAge=-1;lastKind=-1;scale=0;height=0;depth=0;}
 public static Map<String,Object> diagnostics() {return Map.of("rendered",rendered,"draws",draws,"removed",removed,"elapsed",lastAge,"scale",scale,"height",height,"depth",depth,"failed",failed,"kind",lastKind);}
}
