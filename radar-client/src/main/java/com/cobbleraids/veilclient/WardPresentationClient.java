package com.cobbleraids.veilclient;

import com.cobbleraids.visual.protocol.WardPresentationPayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** No camera hook, control capture or GUI replacement. Rendering is matched to the current Veil event. */
public final class WardPresentationClient {
 private static final WardBeatClock CLOCK=new WardBeatClock();
 private static WardPresentationPayload frame;
 private static Object world,player,connection;
 private static boolean failed;
 private WardPresentationClient() {}
 static void register() {
  VisualProtocol.once("ward-presentation-v1",()->PayloadTypeRegistry.playS2C().register(WardPresentationPayload.TYPE,WardPresentationPayload.CODEC));
  ClientPlayNetworking.registerGlobalReceiver(WardPresentationPayload.TYPE,(p,c)-> {
   var owner=c.client().getConnection();
   c.client().execute(()-> {
    try {
     if(c.client().getConnection()!=owner || failed)return;
     if(connection!=owner) {clear();connection=owner;}
     if(CLOCK.accept(p.sequence(),p.cue(),p.event(),p.dimension(),p.elapsed(),p.active(),DistortionVeilClient.millis())) {
      if(frame==null || !frame.cue().equals(p.cue())) {world=c.client().level;player=c.client().player;}
      frame=p;
     }
    }catch(RuntimeException failure) {fault(failure);}
   });
  });
  ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->clear());
 }
 private static void clear() {CLOCK.clear();frame=null;world=null;player=null;connection=null;failed=false;}
 static WardPresentationPayload frame() {return age()<0?null:frame;}
 static long age() {
  var mc=Minecraft.getInstance();
  if(failed || frame==null)return -1;
  if(mc.level!=world || mc.player!=player || mc.getConnection()!=connection || mc.level==null || mc.player==null || !mc.player.isAlive()) {CLOCK.dismiss();return -1;}
  long age=CLOCK.age(mc.level.dimension().location().toString(),frame.event(),DistortionVeilClient.millis());
  var veil=DistortionVeilClient.frame();
  if(age<0 || mc.getOverlay()!=null || veil==null || !veil.scene().equals(frame.event()) || EntrancePreviewClient.choreographyAge()>=0)return -1;
  return age;
 }
 public static void draw(GuiGraphics gui) {
  long age=age();if(age<0)return;
  if(WardGuidanceClient.replacesBadge(frame.event()))return;
  var mc=Minecraft.getInstance();
  if(mc.screen!=null && !mc.screen.getClass().getName().equals("com.cobblemon.mod.common.client.gui.battle.BattleGUI"))return;
  int width=mc.getWindow().getGuiScaledWidth();
  String title=(frame.rehearsal()?"REHEARSAL  /  ":"")+"WARD "+(frame.serial()==1?"I":"II")+"  /  "+switch(frame.kind()) {
   case 0->frame.rehearsal()?"OPEN":"CONTAINMENT OPEN";case 1->frame.rehearsal()?"SECURED":"BINDING SECURED";default->frame.rehearsal()?"BROKEN":"CONTAINMENT BROKEN";};
  int color=switch(frame.kind()) {case 1->0xFFE4AE;case 2->0xFFABB7;default->0xDDC6FF;};
  int half=Math.min(width/2-6,mc.font.width(title)/2+12),y=RiftCrownLayout.wardTitleY(width,WorldBossHud.owned()!=null);
  int center=RiftCrownLayout.wardTitleCenter(width,half),left=center-half,right=center+half;
  gui.fill(left+3,y-6,right-3,y+12,0xFF110B1B);gui.fill(left,y-3,right,y+9,0xFF110B1B);
  gui.fill(left+4,y-5,right-4,y-4,0xFFE6C58B);gui.fill(left+4,y+10,right-4,y+11,0xFF73502A);
  gui.fill(left+2,y-3,left+3,y+9,0xFFB08A4E);gui.fill(right-3,y-3,right-2,y+9,0xFFB08A4E);
  gui.fill(left+5,y-3,right-5,y-2,0xFF49305F);gui.fill(left+5,y+8,right-5,y+9,0xFF49305F);
  for(int edge:new int[]{left,right-6}) {gui.fill(edge,y+1,edge+6,y+5,0xFF8B6637);gui.fill(edge+2,y-1,edge+4,y+7,0xFFE5C081);}
  gui.drawCenteredString(mc.font,title,center,y-1,color);
 }
 public static java.util.Map<String,Object> diagnostics() {
  long age=age();return java.util.Map.of("elapsed",age,"serial",frame==null?0:frame.serial(),"kind",frame==null?-1:frame.kind(),"rehearsal",frame!=null && frame.rehearsal(),"quads",WardRitualRenderer.lastQuads());
 }
 static void fault(RuntimeException failure) {CLOCK.dismiss();failed=true;DistortionVeilClient.reportFault("ward-presentation",failure);}
}
