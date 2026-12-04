package com.cobbleraids.veilclient;
import net.minecraft.client.gui.Font;
/** Preserve stored names while keeping long authored labels inside the player's viewport. */
final class CinematicText {
 private CinematicText() {}
 static String fit(Font font,String text,int width) {
  return font.width(text)<=width?text:font.plainSubstrByWidth(text,Math.max(0,width-font.width("...")))+"...";
 }
}
