package com.cobbleraids.veilclient;

import com.cobbleraids.visual.protocol.EntranceStoryPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

/** Frame-scoped camera override: vanilla/Cobblemon setup restores its own frame every render. */
public final class EntrancePreviewClient {
 private static final EntrancePlayback PLAYBACK=new EntrancePlayback();
 private static final EntranceHudTimeline HUD=new EntranceHudTimeline();
 private static EntranceStoryPayload frame;
 private static Object world,connection,player;
 private static double playerX,playerY,playerZ;
 private static boolean failed,overriding,lastSubtitle;
 private static long overrides;
 private static String reason="idle";
 private static Method getBattle;
 private static Object cobblemon;
 private static CameraClearance.Point previousShot,clearanceFrom,clearanceTo;
 private static CameraClearance.Box clearanceCollision;
 private static long clearanceChecks;
 private static double clearanceRadius,clearanceTravel;
 private static String clearanceReason="idle";
 private EntrancePreviewClient() {}
 static void register() {
  VisualProtocol.once("entrance-preview-v3",()->PayloadTypeRegistry.playS2C().register(EntranceStoryPayload.TYPE,EntranceStoryPayload.CODEC));
  ClientPlayNetworking.registerGlobalReceiver(EntranceStoryPayload.TYPE,(p,c)-> {
   var owner=c.client().getConnection();
   c.client().execute(()-> {
    try {
     if(c.client().getConnection()!=owner || failed)return;
     if(connection!=owner) {clear();connection=owner;}
     var veil=DistortionVeilClient.frame();
     boolean cameraEnabled=Boolean.getBoolean("cobbleraids.worldboss.entranceCameraPrototype") && veil!=null && veil.scene().equals(p.event());
     if(PLAYBACK.accept(p.sequence(),p.scene(),p.event(),p.dimension(),p.elapsedMillis(),p.active(),DistortionVeilClient.millis(),cameraEnabled)) {
      PLAYBACK.perspective(p.scene(),c.client().options.getCameraType());
      if(frame==null || !frame.scene().equals(p.scene())) {
       HUD.clear();
       resetClearance();
       world=c.client().level;player=c.client().player;
       if(c.client().player==null) {skip("missing-player");return;}
       playerX=c.client().player.getX();playerY=c.client().player.getY();playerZ=c.client().player.getZ();
      }
      frame=p;reason="playing";
     } else if(!p.active() && frame!=null && frame.scene().equals(p.scene())) {overriding=false;reason="server-stop";}
    } catch(RuntimeException failure) {fault(failure);}
   });
  });
  ClientPlayConnectionEvents.DISCONNECT.register((handler,client)-> {clear();client.execute(EntranceHudLayer::clear);});
  net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
   try {if(frame!=null)age();}catch(RuntimeException failure) {fault(failure);}
  });
 }
 public static void skip(String why) {PLAYBACK.skip();previousShot=null;overriding=false;reason=why;}
 private static void releaseCamera(String why) {PLAYBACK.releaseCamera();previousShot=null;overriding=false;reason=why;}
 private static void clear() {PLAYBACK.clear();HUD.clear();resetClearance();frame=null;world=null;player=null;connection=null;overriding=false;lastSubtitle=false;failed=false;reason="disconnected";}
 private static void resetClearance() {previousShot=null;clearanceFrom=null;clearanceTo=null;clearanceCollision=null;clearanceReason="idle";clearanceChecks=0;clearanceRadius=0;clearanceTravel=0;}
 private static boolean battle() {
  try {
   if(getBattle==null) {
    var type=Class.forName("com.cobblemon.mod.common.client.CobblemonClient");
    cobblemon=type.getField("INSTANCE").get(null);getBattle=type.getMethod("getBattle");
   }
   return getBattle.invoke(cobblemon)!=null;
  } catch(ReflectiveOperationException | LinkageError failure) {releaseCamera("battle-adapter-unavailable");return true;}
 }
 private static long presentationAge() {
  var mc=Minecraft.getInstance();
  if(failed || frame==null)return -1;
  if(mc.level!=world || mc.player!=player || mc.getConnection()!=connection || mc.level==null || mc.player==null || !mc.player.isAlive()) {skip("presentation-ended");return -1;}
  long elapsed=PLAYBACK.presentationAge(mc.level.dimension().location().toString(),frame.event(),DistortionVeilClient.millis());
  if(mc.getOverlay()!=null) {releaseCamera("resource-reload");return -1;}
  var veil=DistortionVeilClient.frame();
  // A late viewer may receive the cue before its Veil metadata. Wait without showing another event.
  if(elapsed<0 || veil==null || !veil.scene().equals(frame.event()))return -1;
  return elapsed;
 }
 private static long age() {
  var mc=Minecraft.getInstance();
  if(presentationAge()<0) {overriding=false;return -1;}
  if(!PLAYBACK.perspective(frame.scene(),mc.options.getCameraType())) {releaseCamera("perspective-changed");return -1;}
  if(mc.player.isSpectator() || mc.player.isPassenger() || mc.getCameraEntity()!=mc.player || mc.screen!=null || mc.isPaused() || battle()) {releaseCamera("camera-handoff");return -1;}
  var o=mc.options;
  if(o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown()
   || o.keyShift.isDown() || o.keySprint.isDown() || o.keyUse.isDown() || o.keyAttack.isDown()
   || Math.abs(mc.player.getX()-playerX)+Math.abs(mc.player.getY()-playerY)+Math.abs(mc.player.getZ()-playerZ)>.08) {releaseCamera("movement");return -1;}
  long elapsed=PLAYBACK.cameraAge(mc.level.dimension().location().toString(),frame.event(),DistortionVeilClient.millis());
  if(elapsed<0)overriding=false;
  return elapsed;
 }
 public static EntranceCameraTrack.Pose pose(Camera camera) {
  overriding=false;lastSubtitle=false;long elapsed=age();if(elapsed<0) {previousShot=null;return null;}
  var nativePosition=camera.getPosition();
  var pose=EntranceCameraTrack.sample(elapsed,frame.x(),frame.y(),frame.z(),new EntranceCameraTrack.Pose(nativePosition.x,nativePosition.y,nativePosition.z,camera.getYRot(),camera.getXRot()));
  var mc=Minecraft.getInstance();
  clearanceTo=new CameraClearance.Point(pose.x(),pose.y(),pose.z());
  clearanceFrom=previousShot==null?new CameraClearance.Point(nativePosition.x,nativePosition.y,nativePosition.z):previousShot;
  var near=camera.getNearPlane();
  clearanceRadius=Math.max(.25,Math.max(Math.max(near.getTopLeft().length(),near.getTopRight().length()),Math.max(near.getBottomLeft().length(),near.getBottomRight().length()))+.03);
  double dx=clearanceTo.x()-clearanceFrom.x(),dy=clearanceTo.y()-clearanceFrom.y(),dz=clearanceTo.z()-clearanceFrom.z();
  clearanceTravel=Math.sqrt(dx*dx+dy*dy+dz*dz);clearanceChecks++;
  // Bound work and fail back to the native camera for discontinuous or unsupported projections.
  if(!Double.isFinite(clearanceRadius) || clearanceRadius>1 || clearanceTravel>8) {clearanceReason="step-or-projection";releaseCamera("obstructed-shot");return null;}
  var sweep=CameraClearance.bounds(clearanceFrom,clearanceTo,clearanceRadius);
  if(!mc.level.hasChunksAt(BlockPos.containing(sweep.minX()-1,sweep.minY()-1,sweep.minZ()-1),BlockPos.containing(sweep.maxX()+1,sweep.maxY()+1,sweep.maxZ()+1))) {clearanceReason="unloaded";releaseCamera("obstructed-shot");return null;}
  var query=new net.minecraft.world.phys.AABB(sweep.minX()-.00001,sweep.minY()-.00001,sweep.minZ()-.00001,sweep.maxX()+.00001,sweep.maxY()+.00001,sweep.maxZ()+.00001);
  for(var shape:mc.level.getBlockCollisions(mc.player,query))for(var box:shape.toAabbs()) {
   var collision=new CameraClearance.Box(box.minX,box.minY,box.minZ,box.maxX,box.maxY,box.maxZ);
   if(CameraClearance.intersects(clearanceFrom,clearanceTo,clearanceRadius,collision)) {clearanceCollision=collision;clearanceReason="collision";releaseCamera("obstructed-shot");return null;}
  }
  clearanceReason="clear";previousShot=clearanceTo;overriding=true;overrides++;return pose;
 }
 static long choreographyAge() {return presentationAge();}
 static java.util.UUID choreographyCue() {return frame==null?null:frame.scene();}
 public static java.util.Map<String,Object> clearanceDiagnostics() {
  return java.util.Map.of("checks",clearanceChecks,"reason",clearanceReason,"radius",clearanceRadius,"travel",clearanceTravel,
   "from",clearanceFrom==null?"":clearanceFrom,"to",clearanceTo==null?"":clearanceTo,"collision",clearanceCollision==null?"":clearanceCollision);
 }
 public static boolean hidesHands() {return overriding && age()>=0;}
 public static double hudOpacity() {
  var mc=Minecraft.getInstance();
  if(frame==null || failed || mc.getOverlay()!=null || mc.level!=world || mc.player!=player || mc.getConnection()!=connection || mc.player==null || !mc.player.isAlive()) {HUD.clear();return 1;}
  long elapsed=age();return 1-HUD.opacity(overriding && elapsed>=0,elapsed,DistortionVeilClient.millis());
 }
 public static void draw(GuiGraphics gui) {
  draw(gui,1);
 }
 public static void draw(GuiGraphics gui,double opacity) {
  if(opacity<=.001 || frame==null)return;
  long elapsed=age();
  var mc=Minecraft.getInstance();int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();
  String line=frame.line();
  // Text is frozen by the server occurrence or an explicitly labelled staff rehearsal.
  gui.fill(0,0,width,22,fade(0xFF08060D,opacity));gui.fill(0,height-22,width,height,fade(0xFF08060D,opacity));
  if(opacity<4/255.0)return; // Font treats almost-zero alpha as opaque.
  gui.drawCenteredString(mc.font,CinematicText.fit(mc.font,"REHEARSAL  /  "+frame.name()+"  /  THE SANCTUARY REMEMBERS",width-24),width/2,7,fade(0xFFD6B46A,opacity));
  if(elapsed<0)return; // Chrome may finish fading after camera control has already returned.
  int reserve=50+(int)Math.round(30*(1-opacity));
  if(frame.subtitles())lastSubtitle=CinematicCaptions.draw(gui,line,reserve,elapsed,opacity);
  gui.drawCenteredString(mc.font,"Move or Esc for free view",width/2,height-reserve+8,fade(0xFFB8A6C9,opacity));
 }
 private static int fade(int argb,double opacity) {return (argb&0xFFFFFF)|((int)Math.round((argb>>>24)*opacity)<<24);}
 public static void drawAmbient(GuiGraphics gui) {
  long elapsed=presentationAge();var mc=Minecraft.getInstance();
  if(EntranceHudLayer.capturing() || elapsed<0 || overriding || !frame.subtitles() || mc.screen!=null || battle())return;
  lastSubtitle=CinematicCaptions.draw(gui,frame.line(),80,elapsed,1);
 }
 public static java.util.Map<String,Object> diagnostics() {
  long cameraAge=age(),sharedAge=presentationAge();
  return java.util.Map.of("overriding",overriding,"overrides",overrides,"reason",reason,"elapsed",cameraAge,"presentationElapsed",sharedAge,"subtitles",frame!=null && frame.subtitles(),"subtitlesDrawn",lastSubtitle,"name",frame==null?"":frame.name(),"line",frame==null?"":frame.line());
 }
 public static void fault(RuntimeException failure) {skip("fault");failed=true;DistortionVeilClient.reportFault("entrance-camera",failure);}
 static boolean voiceMatches(java.util.UUID cue,java.util.UUID event) {
  var current=frame;long elapsed=presentationAge();
  return elapsed>=0 && current!=null && frame==current && current.scene().equals(cue) && current.event().equals(event);
 }
}
