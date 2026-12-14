package com.cobbleraids.veilclient;
import com.cobbleraids.visual.protocol.FinalePayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** World-only finale. A surviving Veil, showpiece or battle is never required. */
public final class FinaleClient {
 private static final FinaleClock CLOCK=new FinaleClock();
 private static FinalePayload frame;
 private static Object world,player,connection;
 private static boolean failed,caption,battleDock;
 private FinaleClient() {}
 static void register() {
  VisualProtocol.once("finale-v1",()->PayloadTypeRegistry.playS2C().register(FinalePayload.TYPE,FinalePayload.CODEC));
  ClientPlayNetworking.registerGlobalReceiver(FinalePayload.TYPE,(p,c)-> {
   var owner=c.client().getConnection();c.client().execute(()-> {
    try {
     if(c.client().getConnection()!=owner || failed)return;
     if(connection!=owner) {clear();connection=owner;}
     CLOCK.resourceReload(c.client().getOverlay()!=null,DistortionVeilClient.millis());
     if(CLOCK.accept(p.sequence(),p.cue(),p.event(),p.dimension(),p.kind(),p.elapsed(),p.active(),DistortionVeilClient.millis())) {
      if(frame==null || !frame.cue().equals(p.cue())) {world=c.client().level;player=c.client().player;battleDock=false;}
      frame=p;
     }
    }catch(RuntimeException failure) {fault(failure);}
   });
  });
  ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->clear());
 }
 private static void clear() {CLOCK.clear();frame=null;world=null;player=null;connection=null;failed=false;caption=false;battleDock=false;}
 static FinalePayload frame() {return age()<0?null:frame;}
 static long age() {
  var mc=Minecraft.getInstance();if(failed || frame==null)return -1;
  if(mc.level==null || mc.player==null || mc.level!=world || mc.player!=player || mc.getConnection()!=connection || !mc.player.isAlive()) {CLOCK.dismiss();return -1;}
  CLOCK.resourceReload(mc.getOverlay()!=null,DistortionVeilClient.millis());
  long age=CLOCK.age(mc.level.dimension().location().toString(),frame.event(),DistortionVeilClient.millis());
  var veil=DistortionVeilClient.frame();
  if(veil!=null && !veil.scene().equals(frame.event())) {CLOCK.dismiss();return -1;}
  return mc.getOverlay()!=null?-1:age;
 }
 public static boolean defersNotifications() {
  var mc=Minecraft.getInstance();
  return age()>=0 && (mc.screen==null || mc.screen.getClass().getName().equals("com.cobblemon.mod.common.client.gui.battle.BattleGUI"));
 }
 public static void draw(GuiGraphics gui) {
  caption=false;long age=age();if(age<0)return;
  var mc=Minecraft.getInstance();if(mc.screen!=null && !mc.screen.getClass().getName().equals("com.cobblemon.mod.common.client.gui.battle.BattleGUI"))return;
  // Keep one dock for the rest of this cue if a closing battle screen was seen. No dock jump on close.
  battleDock|=mc.screen!=null;
  int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();
  var title=FinaleTitle.of(frame.title(),frame.kind(),frame.rehearsal());
  int span=FinaleTitle.panelWidth(width),left=(width-span)/2,right=left+span;
  int top=FinaleTitle.headerTop(battleDock);
  int color=frame.kind()==0?0xFFE2A0:0xDBC6FF;
  gui.fill(left+3,top,right-3,top+35,0xEE110B1B);gui.fill(left,top+3,right,top+32,0xEE110B1B);
  gui.fill(left+4,top+1,right-4,top+2,0xFFE6C58B);gui.fill(left+4,top+33,right-4,top+34,0xFF73502A);
  gui.fill(left+2,top+3,left+3,top+32,0xFFB08A4E);gui.fill(right-3,top+3,right-2,top+32,0xFFB08A4E);
  gui.drawCenteredString(mc.font,CinematicText.fit(mc.font,title.identity(),span-20),width/2,top+7,0xB8A6C9);
  gui.drawCenteredString(mc.font,CinematicText.fit(mc.font,title.outcome(),span-12),width/2,top+21,color);
  if(frame.subtitles())caption=battleDock?CinematicCaptions.drawBattle(gui,frame.line(),age):CinematicCaptions.draw(gui,frame.line(),80,age,1);
 }
 public static java.util.Map<String,Object> layoutDiagnostics() {return java.util.Map.of("battleDock",battleDock,"headerTop",FinaleTitle.headerTop(battleDock));}
 public static java.util.Map<String,Object> diagnostics() {return java.util.Map.of("elapsed",age(),"kind",frame==null?-1:frame.kind(),"rehearsal",frame!=null && frame.rehearsal(),"detail",frame==null?0:frame.detail(),"caption",caption,"quads",FinaleRenderer.lastQuads(),"cue",frame==null?"":frame.cue().toString(),"event",frame==null?"":frame.event().toString(),"title",frame==null?"":frame.title(),"line",frame==null?"":frame.line());}
 static void fault(RuntimeException failure) {CLOCK.dismiss();failed=true;DistortionVeilClient.reportFault("finale",failure);}
 static boolean voiceMatches(java.util.UUID cue,java.util.UUID event,int kind) {
  var current=frame;long elapsed=age();
  return elapsed>=0 && current!=null && frame==current && current.cue().equals(cue) && current.event().equals(event) && current.kind()==kind;
 }
}
