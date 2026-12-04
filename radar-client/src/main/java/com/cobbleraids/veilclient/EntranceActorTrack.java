package com.cobbleraids.veilclient;
/** Additive joint angles in radians. Absolute scene time; no per-frame integration or random motion. */
public final class EntranceActorTrack {
 public record Pose(double headPitch,double headYaw,double neckPitch,double chestPitch,double wingYaw,double wingPitch,double shoulderRoll,double tipYaw,double mouthPitch) {}
 public static final Pose NATIVE=new Pose(0,0,0,0,0,0,0,0,0);
 private EntranceActorTrack() {}
 public static Pose at(long elapsed) {
  if(elapsed<=0 || elapsed>=14000)return NATIVE;
  double t=elapsed,weight=ramp(t,0,900)*(1-ramp(t,11500,14000)),unit=Math.PI/180*weight;
  double unfold=ramp(t,3000,7400),resolve=ramp(t,9000,11500);
  return new Pose((16*(1-ramp(t,3500,6500))-10*ramp(t,4200,7400)+4*resolve)*unit,
   2*Math.sin(t*.00065)*ramp(t,5000,7500)*unit,(6*(1-ramp(t,3200,6200))-3*unfold)*unit,
   (2*unfold+.35*Math.sin(t*.001))*unit,(-18+44*unfold-6*resolve)*unit,
   (7-12*unfold)*unit,4*ramp(t,2400,5600)*unit,2*Math.sin(t*.0008)*unfold*unit,
   9*ramp(t,9600,10800)*(1-ramp(t,11200,12300))*unit);
 }
 private static double ramp(double t,double a,double b) {double v=Math.clamp((t-a)/(b-a),0,1);return v*v*v*(v*(v*6-15)+10);}
}
