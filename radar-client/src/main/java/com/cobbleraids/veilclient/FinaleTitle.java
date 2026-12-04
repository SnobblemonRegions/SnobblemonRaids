package com.cobbleraids.veilclient;

/** Presentation-only separation of the v1 title; the outcome always comes from its kind. */
public record FinaleTitle(String identity,String outcome) {
 public static FinaleTitle of(String title,int kind,boolean rehearsal) {
  if(kind<0 || kind>1)throw new IllegalArgumentException("Invalid finale kind");
  String outcome=kind==0?"CONTAINMENT RESTORED":"WITHDRAWS";
  String suffix="  /  "+outcome;
  String identity=title.endsWith(suffix)?title.substring(0,title.length()-suffix.length()):title;
  if(identity.isBlank())identity=rehearsal?"REHEARSAL":"WORLD BOSS";
  return new FinaleTitle(identity,outcome);
 }
 public static int panelWidth(int width) {return Math.max(1,Math.min(320,width-144));}
 public static int headerTop(boolean battle) {return battle?48:8;}
}
