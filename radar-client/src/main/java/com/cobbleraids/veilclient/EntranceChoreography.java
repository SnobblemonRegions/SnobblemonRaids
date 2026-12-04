package com.cobbleraids.veilclient;

/** Shared elapsed-time score. Stable presentation is restored exactly at either boundary. */
public final class EntranceChoreography {
 public record Frame(double strength,double veilOpacity,double mantleOpacity,double sealEnergy,double roseEnergy,double processionHead,double riftEnergy) {}
 private EntranceChoreography() {}
 public static Frame at(long elapsed) {
  if(elapsed<=0 || elapsed>=14000)return new Frame(0,1,1,0,0,0,0);
  double strength=ramp(elapsed,0,900)*(1-ramp(elapsed,11500,14000));
  return new Frame(strength,1-.78*strength*(1-ramp(elapsed,6500,10000)),
   1-.82*strength*(1-ramp(elapsed,7500,10000)),strength*(1-ramp(elapsed,8000,12000)),
   strength*ramp(elapsed,3000,6000),68*(1-ramp(elapsed,450,3500)),strength*ramp(elapsed,3500,7500)*(1-ramp(elapsed,10500,13000)));
 }
 public static double ribEnergy(long elapsed,int rib,double height) {
  if(rib<0 || rib>=6 || !Double.isFinite(height) || height<0 || height>80)throw new IllegalArgumentException("Invalid entrance rib");
  double start=2500+rib*260+height/30*1400;
  return at(elapsed).strength()*ramp(elapsed,start,start+1600);
 }
 private static double ramp(double time,double start,double end) {double t=Math.clamp((time-start)/(end-start),0,1);return t*t*t*(t*(t*6-15)+10);}
}
