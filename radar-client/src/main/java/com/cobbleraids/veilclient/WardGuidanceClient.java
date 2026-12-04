package com.cobbleraids.veilclient;

import com.cobbleraids.visual.protocol.WardGuidancePayload;
import com.cobbleraids.visual.protocol.VisualProtocol;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Persistent, server-selected next action. Never sends input, captures controls or closes menus. */
public final class WardGuidanceClient {
 private static final WardGuidanceClock CLOCK=new WardGuidanceClock();
 private static WardGuidancePayload frame;
 private static Object world,player,connection;
 private WardGuidanceClient() {}
 static void register() {
  VisualProtocol.once("ward-guidance-v1",()->PayloadTypeRegistry.playS2C().register(WardGuidancePayload.TYPE,WardGuidancePayload.CODEC));
  ClientPlayNetworking.registerGlobalReceiver(WardGuidancePayload.TYPE,(p,c)-> {
   var owner=c.client().getConnection();c.client().execute(()-> {
    try {
     if(c.client().getConnection()!=owner)return;
     if(connection!=owner) {clear();connection=owner;}
     if(CLOCK.accept(p.sequence(),p.active(),DistortionVeilClient.millis())) {frame=p.active()?p:null;world=c.client().level;player=c.client().player;}
    }catch(RuntimeException failure) {clear();DistortionVeilClient.reportFault("ward-guidance-packet",failure);}
   });
  });
  ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->clear());
 }
 private static void clear() {CLOCK.clear();frame=null;world=null;player=null;connection=null;}
 static WardGuidancePayload frame() {
  var mc=Minecraft.getInstance();
  if(frame==null)return null;
  if(mc.level!=world || mc.player!=player || mc.getConnection()!=connection || mc.level==null || mc.player==null || !mc.player.isAlive()
    || !mc.level.dimension().location().toString().equals(frame.dimension()) || CLOCK.age(DistortionVeilClient.millis())<0 || remaining()<=0) {frame=null;return null;}
  return frame;
 }
 static int remaining() {long age=CLOCK.age(DistortionVeilClient.millis());return frame==null || age<0?0:(int)Math.max(0,frame.remaining()-age);}
 static int channelRemaining() {long age=CLOCK.age(DistortionVeilClient.millis());return frame==null || age<0?0:(int)Math.max(0,frame.channelMillis()-age);}
 static WardGuidanceLayout panel() {
  var mc=Minecraft.getInstance();
  if(frame()==null || mc.getOverlay()!=null || mc.screen!=null && !mc.screen.getClass().getName().equals("com.cobblemon.mod.common.client.gui.battle.BattleGUI"))return null;
  return WardGuidanceLayout.of(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),WorldBossHud.owned()!=null);
 }
 static boolean replacesBadge(java.util.UUID event) {return panel()!=null && frame.event().equals(event);}
 public static void draw(GuiGraphics gui) {
  var box=panel();if(box==null)return;var p=frame;var mc=Minecraft.getInstance();var font=mc.font;
  int x=box.x(),y=box.y(),right=x+box.width(),bottom=box.bottom();
  gui.fill(x+2,y,right-2,bottom,0xFF100B19);gui.fill(x,y+2,right,bottom-2,0xFF100B19);
  gui.fillGradient(x+3,y+2,right-3,bottom-3,0xFF30203F,0xFF171020);
  for(int i=x+6;i<right-5;i+=10)gui.fill(i,y+4,i+1,bottom-4,0x222F1C44);
  gui.fill(x+3,y+1,right-3,y+2,0xFFE7C58A);gui.fill(x+3,bottom-2,right-3,bottom-1,0xFF76502E);
  gui.fill(x+1,y+3,x+2,bottom-3,0xFFBD914F);gui.fill(right-2,y+3,right-1,bottom-3,0xFF80603C);
  gui.fill(x+3,y+3,right-3,y+4,0xFF614177);
  String title="WARD "+(p.serial()==1?"I":"II")+"  "+((remaining()+999)/1000)+"s  HELPERS "+p.helpers()+"/"+p.quorum();
  if(box.compact()) {
   title=(p.serial()==1?"I":"II")+" "+((remaining()+999)/1000)+"s "+p.charge()+"/"+(p.quorum()*3)+" charge "+p.helpers()+"/"+p.quorum()+" help";
   if(font.width(title)>box.width()-12)title=(p.serial()==1?"I":"II")+" "+((remaining()+999)/1000)+"s C"+p.charge()+"/"+(p.quorum()*3)+" H"+p.helpers()+"/"+p.quorum();
  }
  gui.drawString(font,font.plainSubstrByWidth(title,box.width()-12),x+6,y+4,0xFFE4B4,true);
  int distance=(int)Math.min(9999,Math.ceil(Math.sqrt(mc.player.distanceToSqr(p.targetX(),p.targetY(),p.targetZ()))));
  String line=WardGuidanceVisual.instruction(p.role(),distance,channelRemaining(),p.feedback(),mc.options.keyUse.getTranslatedKeyMessage().getString());
  var beat=WardPresentationClient.frame();
  if(beat!=null && beat.event().equals(p.event()) && beat.serial()!=p.serial() && beat.kind()>0)line="WARD "+(beat.serial()==1?"I":"II")+(beat.kind()==1?" SECURED":" BROKEN");
  boolean travel=WardGuidanceVisual.traveling(p.role()),channel=WardGuidanceVisual.channeling(p.role());
  gui.drawString(font,font.plainSubstrByWidth(line,box.width()-(travel || channel?27:12)),x+6,y+15,0xEEE4FF,true);
  if(channel)for(int i=0;i<24;i++) {
   double a=i*Math.PI*2/24;int px=right-12+(int)Math.round(Math.sin(a)*5),py=y+18-(int)Math.round(Math.cos(a)*5);
   gui.fill(px,py,px+1,py+1,i/24.0<WardGuidanceVisual.channel(channelRemaining())?0xFFFFDCA0:0xFF725481);
  }
  if(travel) {
   double a=WardGuidanceVisual.bearing(mc.gameRenderer.getMainCamera().getYRot(),mc.player.getX(),mc.player.getZ(),p.targetX(),p.targetZ());
   double dx=WardGuidanceVisual.arrowX(a),dy=WardGuidanceVisual.arrowY(a);
   for(int i=-4;i<=4;i++) {int px=right-12+(int)Math.round(dx*i),py=y+18+(int)Math.round(dy*i);gui.fill(px,py,px+2,py+2,0xFFEAD2FF);}
   for(int side:new int[]{-1,1})for(int i=0;i<4;i++) {
    int px=right-12+(int)Math.round(dx*(4-i)-dy*i*side),py=y+18+(int)Math.round(dy*(4-i)+dx*i*side);
    gui.fill(px,py,px+2,py+2,0xFFFFDCA0);
   }
  }
  int goal=p.quorum()*3,filled=(int)Math.round((box.width()-8)*Math.clamp(p.charge()/(double)goal,0,1));
  if(!box.compact()) {
   gui.fill(x+4,y+25,right-4,bottom-3,0xFF100A19);gui.fill(x+4,y+25,x+4+filled,bottom-3,p.charge()>=goal?0xFF74552B:0xFF593575);
   gui.fill(x+4,y+25,x+4+filled,y+26,p.charge()>=goal?0xFFD5B16A:0xFFBB8ADD);
   gui.drawCenteredString(font,"Charge "+p.charge()+"/"+goal,x+box.width()/2,y+24,0xF6EBD9);
  }
 }
 public static java.util.Map<String,Object> diagnostics() {
  var p=frame();var box=panel();return java.util.Map.of("active",p!=null,"role",p==null?"NONE":p.role().name(),"serial",p==null?0:p.serial(),"remaining",remaining(),"channel",channelRemaining(),"panelBottom",box==null?-1:box.bottom(),"quads",WardGuidanceRenderer.lastQuads(),"target",p==null || !p.role().destination()?java.util.List.of():java.util.List.of(p.targetX(),p.targetY(),p.targetZ()),"charge",p==null?0:p.charge(),"helpers",p==null?0:p.helpers());
 }
}
