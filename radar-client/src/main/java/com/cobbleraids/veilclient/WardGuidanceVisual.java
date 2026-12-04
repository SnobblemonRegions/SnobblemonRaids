package com.cobbleraids.veilclient;

import com.cobbleraids.visual.protocol.WardGuidanceRole;

final class WardGuidanceVisual {
 private WardGuidanceVisual() {}
 static double bearing(double yaw,double x,double z,double targetX,double targetZ) {
  double a=Math.atan2(x-targetX,targetZ-z)-Math.toRadians(yaw);return Math.atan2(Math.sin(a),Math.cos(a));
 }
 static double channel(int remaining) {return 1-Math.clamp(remaining/6000.0,0,1);}
 static double arrowX(double bearing) {return Math.sin(bearing);}
 static double arrowY(double bearing) {return -Math.cos(bearing);}
 static boolean channeling(WardGuidanceRole role) {return role==WardGuidanceRole.FOCUSING || role==WardGuidanceRole.DELIVERING;}
 static boolean traveling(WardGuidanceRole role) {return role==WardGuidanceRole.PYLON || role==WardGuidanceRole.CACHE || role==WardGuidanceRole.CHECKPOINT || role==WardGuidanceRole.SPARK_PYLON;}
 static String instruction(WardGuidanceRole role,int distance,int channel,int feedback,String use) {
  if(channeling(role))return channel<=0?"Confirming contribution...":"Hold still  /  "+((channel+999)/1000)+"s";
  if(feedback==1 && (role==WardGuidanceRole.FOCUS || role==WardGuidanceRole.PYLON))return role==WardGuidanceRole.FOCUS?"Focus stopped. Use pylon again":"Return to pylon to retry";
  if(feedback==2 && role==WardGuidanceRole.CACHE)return "Spark lost. Return to cache";
  return switch(role) {
   case FOCUS->"["+use+"] Focus pylon (6s)";
   case DELIVER->"["+use+"] Deliver spark (6s)";
   case COLLECT->"["+use+"] Collect spark";
   case PYLON->"Reinforce pylon  /  "+distance+"m";
   case CACHE->"Collect at cache  /  "+distance+"m";
   case CHECKPOINT->"Carry spark: checkpoint "+distance+"m";
   case SPARK_PYLON->"Carry spark: pylon "+distance+"m";
   default->role.instruction();
  };
 }
}
