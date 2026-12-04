package com.cobbleraids.veilclient;
import com.cobbleraids.visual.protocol.WardAftermathPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;

/** Snapshot-driven environment, independent of the skippable three-second ward beat. */
public final class WardAftermathClient {
 private static final WardAftermathState STATE=new WardAftermathState();
 private static Object connection,world;
 private static String dimension;
 private static boolean failed;
 private WardAftermathClient() {}
 static void register() {
  VisualProtocol.once("ward-aftermath-v1",()->PayloadTypeRegistry.playS2C().register(WardAftermathPayload.TYPE,WardAftermathPayload.CODEC));
  ClientPlayNetworking.registerGlobalReceiver(WardAftermathPayload.TYPE,(p,c)-> {
   var owner=c.client().getConnection();
   c.client().execute(()-> {
    try {
     if(c.client().getConnection()!=owner || failed)return;
     if(connection!=owner) {clear();connection=owner;}
     if(c.client().level==null || !c.client().level.dimension().location().toString().equals(p.dimension())) {STATE.clear();world=null;return;}
     if(STATE.accept(p.sequence(),p.event(),p.active(),p.first(),p.second(),p.held(),DistortionVeilClient.millis())) {world=c.client().level;dimension=p.dimension();}
    }catch(RuntimeException failure) {fault(failure);}
   });
  });
  ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->clear());
 }
 private static void clear() {STATE.clear();connection=null;world=null;dimension=null;failed=false;}
 static WardAftermathState.Frame frame() {
  var mc=Minecraft.getInstance();
  if(failed || mc.level==null || mc.level!=world || mc.getConnection()!=connection || mc.player==null || !mc.player.isAlive())return null;
  var frame=STATE.frame(DistortionVeilClient.millis());var veil=DistortionVeilClient.frame();
  return frame!=null && veil!=null && veil.scene().equals(frame.event()) && mc.level.dimension().location().toString().equals(dimension) && mc.getOverlay()==null?frame:null;
 }
 public static java.util.Map<String,Object> diagnostics() {
  var frame=frame();return java.util.Map.of("first",frame==null?0:frame.first(),"second",frame==null?0:frame.second(),"held",frame!=null && frame.held(),"opacity",frame==null?0:frame.opacity(),"quads",WardAftermathRenderer.lastQuads());
 }
 static void fault(RuntimeException failure) {STATE.clear();failed=true;DistortionVeilClient.reportFault("ward-aftermath",failure);}
}
