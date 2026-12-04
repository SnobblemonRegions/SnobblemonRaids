package com.cobbleraids.veilclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Shared entrance/finale caption treatment, including high GUI scale and long translations. */
final class CinematicCaptions {
 private CinematicCaptions() {}
 static boolean draw(GuiGraphics gui,String text,int reserveBottom,long elapsed,double opacity) {
  return draw(gui,text,reserveBottom,elapsed,opacity,false);
 }
 static boolean drawBattle(GuiGraphics gui,String text,long elapsed) {return draw(gui,text,0,elapsed,1,true);}
 private static boolean draw(GuiGraphics gui,String text,int reserveBottom,long elapsed,double opacity,boolean battle) {
  if(text.isBlank() || opacity<4/255.0)return false;
  var mc=Minecraft.getInstance();int width=mc.getWindow().getGuiScaledWidth(),height=mc.getWindow().getGuiScaledHeight();
  if(battle && (width<288 || height<200))return false;
  var lines=mc.font.split(Component.literal(text),Math.max(1,(battle?CaptionLayout.battleWidth(width):CaptionLayout.width(width))-16));
  var area=battle?CaptionLayout.battle(width,height,lines.size(),elapsed):CaptionLayout.of(width,height,lines.size(),reserveBottom,elapsed);
  gui.fill(area.left(),area.top(),area.right(),area.bottom(),fade(0xE0100B1A,opacity));
  gui.fill(area.left(),area.top(),area.right(),area.top()+1,fade(0xFF9D8050,opacity));
  for(int i=area.first();i<area.last();i++)gui.drawCenteredString(mc.font,lines.get(i),width/2,area.top()+4+(i-area.first())*11,fade(0xFFF3E5C6,opacity));
  if(area.pages()>1)gui.drawCenteredString(mc.font,(area.page()+1)+" / "+area.pages(),width/2,area.bottom()-12,fade(0xFFB8A6C9,opacity));
  return true;
 }
 private static int fade(int argb,double opacity) {return (argb&0xFFFFFF)|((int)Math.round((argb>>>24)*opacity)<<24);}
}
